"""Generate and validate complete offline speech packs from local checkpoints.

Usage: python tools/generate_speech_pack.py mms --model path/to/mms-tts-udm \
   --runtime path/to/transformers-runtime --runtime path/to/torch-runtime
Silero Base requires a JSON object mapping normalized text to stress-marked input.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import sys
import unicodedata
import wave

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'app/src/main/assets'
MODELS = {
    'silero': ('v5_cis_base_nostress', 'udm_bogdan', 'MIT', 'https://models.silero.ai/models/tts/ru/v5_cis_base_nostress.pt'),
    'mms': ('facebook/mms-tts-udm', 'mms', 'CC-BY-NC-4.0', 'https://huggingface.co/facebook/mms-tts-udm'),
    'silero-base': ('v5_cis_base', 'udm_bogdan', 'MIT', 'https://models.silero.ai/models/tts/ru/v5_cis_base.pt'),
    'silero-v4': ('v4_cyrillic', 'b_udm', 'CC-BY-NC', 'https://models.silero.ai/models/tts/cyr/v4_cyrillic.pt'),
}


def key(text):
    return ' '.join(unicodedata.normalize('NFC', text).lower().split())


def sha(data):
    return hashlib.sha256(data).hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('pack', choices=MODELS)
    parser.add_argument('--model', type=Path, required=True)
    parser.add_argument('--runtime', type=Path, action='append', default=[])
    parser.add_argument('--stress-map', type=Path)
    args = parser.parse_args()
    sys.path[:0] = [str(p.resolve()) for p in args.runtime]
    sys.stdout.reconfigure(encoding='utf-8')
    os.environ.update(HF_HUB_OFFLINE='1', TRANSFORMERS_OFFLINE='1', HF_HUB_DISABLE_TELEMETRY='1')
    import numpy as np
    import torch
    torch.set_num_threads(4)
    model_name, speaker, license_name, url = MODELS[args.pack]
    original_manifest = json.loads((ASSETS / 'audio/silero/manifest.json').read_text(encoding='utf-8'))
    content_file = ASSETS / 'content/content.json'
    content = json.loads(content_file.read_text(encoding='utf-8'))
    texts = {}
    for word in content['words']:
        for field in ('udm', 'exampleUdm'):
            if word.get(field):
                texts.setdefault(key(word[field]), word[field])
    if args.pack == 'mms':
        from transformers import VitsModel, AutoTokenizer
        tokenizer = AutoTokenizer.from_pretrained(str(args.model), local_files_only=True)
        model = VitsModel.from_pretrained(str(args.model), local_files_only=True, use_safetensors=True).eval()
        sample_rate = model.config.sampling_rate
        weights = args.model / 'model.safetensors'
        vocab = tokenizer.get_vocab()
        def synthesize(text, normalized_key):
            normalized = tokenizer.normalize_text(text)
            missing = {c for c in normalized if c.isalpha() and c not in vocab}
            if missing:
                raise ValueError(f'Unsupported letters {missing} in {text!r}')
            return model(**tokenizer(text, return_tensors='pt')).waveform, normalized
    else:
        weights = args.model
        model = torch.package.PackageImporter(str(weights)).load_pickle('tts_models', 'model')
        model.to(torch.device('cpu'))
        assert speaker in model.speakers
        sample_rate = 48000
        stress = json.loads(args.stress_map.read_text(encoding='utf-8')) if args.stress_map else {}
        if args.pack == 'silero-base':
            missing = texts.keys() - stress.keys()
            if missing:
                raise ValueError(f'Stress map is missing {len(missing)} texts; supply a complete map')
            for k, s in stress.items():
                if key(s.replace('+', '')) != k:
                    raise ValueError(f'Stress annotation changes spelling: {k!r}')
        def synthesize(text, normalized_key):
            annotated = stress.get(normalized_key, text)
            return model.apply_tts(text=annotated, speaker=speaker, sample_rate=sample_rate), annotated
    weights_hash = sha(weights.read_bytes())
    reusable = {i['key']: i for i in original_manifest['items']} if args.pack == 'silero' and original_manifest['modelSha256'] == weights_hash else {}
    out = ASSETS / 'audio' / args.pack
    # Keep incomplete packs out of the APK. Only publish the manifest after all audio validates.
    stage = ROOT / 'build' / 'speech-packs' / args.pack
    stage.mkdir(parents=True, exist_ok=True)
    items = []
    with torch.inference_mode():
        for i, (k, text) in enumerate(texts.items(), 1):
            filename = sha(k.encode('utf-8')) + '.wav'
            if k in reusable:
                existing = ASSETS / 'audio/silero' / filename
                item = reusable[k]
                if existing.is_file() and sha(existing.read_bytes()) == item['sha256']:
                    import shutil
                    shutil.copyfile(existing, stage / filename)
                    items.append(item)
                    print(f'{args.pack}: {i}/{len(texts)} reused {text}', flush=True)
                    continue
            torch.manual_seed(int(filename[:8], 16))
            audio, model_text = synthesize(text, k)
            values = audio.detach().cpu().numpy().reshape(-1)
            peak = float(np.max(np.abs(values)))
            if not len(values) or not np.isfinite(values).all() or peak <= .001 or np.mean(values**2) <= 1e-6:
                raise ValueError(f'Invalid or silent audio: {text!r}')
            # Preserve timing, pitch and dynamics; only reduce gain if peaks exceed PCM range.
            pcm = np.round(values * min(1., .98 / peak) * 32767).astype('<i2')
            dest = stage / filename
            with wave.open(str(dest), 'wb') as wav:
                wav.setnchannels(1)
                wav.setsampwidth(2)
                wav.setframerate(sample_rate)
                wav.writeframes(pcm.tobytes())
            items.append(dict(text=text, key=k, file=filename, sha256=sha(dest.read_bytes()),
                              durationMs=round(len(pcm)/sample_rate*1000), modelText=model_text))
            print(f'{args.pack}: {i}/{len(texts)} {text}: {len(pcm)/sample_rate:.2f}s', flush=True)
    manifest = dict(version=1, model=model_name, speaker=speaker, modelSha256=weights_hash,
                    sampleRate=sample_rate, format='mono PCM16 WAV', sourceSha256=sha(content_file.read_bytes()),
                    torchVersion=str(torch.__version__), modelUrl=url, license=license_name,
                    pronunciationReview='Not independently reviewed by a native Udmurt speaker.', items=items)
    (stage / 'manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
    if args.pack == 'silero':
        (stage / 'LICENSE.txt').write_bytes((ASSETS / 'audio/silero/LICENSE.txt').read_bytes())
    if args.pack == 'mms':
        (stage / 'MODEL_CARD.md').write_bytes((args.model / 'README.md').read_bytes())
        (stage / 'LICENSE.txt').write_text('Meta Platforms, Inc. MMS-TTS Udmurt (facebook/mms-tts-udm)\nModel licensed CC BY-NC 4.0: https://creativecommons.org/licenses/by-nc/4.0/\nModel: https://huggingface.co/facebook/mms-tts-udm\nGenerated WAV for noncommercial evaluation.\n', encoding='utf-8')
    import shutil
    out.mkdir(parents=True, exist_ok=True)
    for source in stage.iterdir():
        if source.is_file() and (source.name in {'manifest.json','MODEL_CARD.md','LICENSE.txt'} or source.name in {i['file'] for i in items}):
            shutil.copyfile(source, out / source.name)
    print(f'DONE: {len(items)} verified recordings, {out}', flush=True)


if __name__ == '__main__':
    main()
