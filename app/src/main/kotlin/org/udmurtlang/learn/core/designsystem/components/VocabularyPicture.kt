package org.udmurtlang.learn.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.udmurtlang.learn.R
import org.udmurtlang.learn.core.designsystem.LocalBrand

/** Pictures are keyed by stable dictionary IDs, including words with identical emoji. */
object VocabularyPictures {
    fun resource(id: String): Int = when (id) {
        "animals_home_25" -> R.drawable.picture_animals_home_25
        "animals_home_26" -> R.drawable.picture_animals_home_26
        "animals_home_27" -> R.drawable.picture_animals_home_27
        "animals_home_28" -> R.drawable.picture_animals_home_28
        "animals_home_29" -> R.drawable.picture_animals_home_29
        "animals_home_30" -> R.drawable.picture_animals_home_30
        "animals_home_31" -> R.drawable.picture_animals_home_31
        "animals_home_32" -> R.drawable.picture_animals_home_32
        "animals_home_33" -> R.drawable.picture_animals_home_33
        "animals_home_34" -> R.drawable.picture_animals_home_34
        "animals_home_35" -> R.drawable.picture_animals_home_35
        "animals_wild_17" -> R.drawable.picture_animals_wild_17
        "animals_wild_18" -> R.drawable.picture_animals_wild_18
        "animals_wild_19" -> R.drawable.picture_animals_wild_19
        "animals_wild_20" -> R.drawable.picture_animals_wild_20
        "animals_wild_21" -> R.drawable.picture_animals_wild_21
        "animals_wild_22" -> R.drawable.picture_animals_wild_22
        "animals_wild_23" -> R.drawable.picture_animals_wild_23
        "animals_wild_24" -> R.drawable.picture_animals_wild_24
        "berries_85" -> R.drawable.picture_berries_85
        "berries_86" -> R.drawable.picture_berries_86
        "berries_87" -> R.drawable.picture_berries_87
        "berries_88" -> R.drawable.picture_berries_88
        "berries_89" -> R.drawable.picture_berries_89
        "berries_90" -> R.drawable.picture_berries_90
        "clothes_46" -> R.drawable.picture_clothes_46
        "clothes_47" -> R.drawable.picture_clothes_47
        "clothes_48" -> R.drawable.picture_clothes_48
        "colors_78" -> R.drawable.picture_colors_78
        "colors_79" -> R.drawable.picture_colors_79
        "colors_80" -> R.drawable.picture_colors_80
        "colors_81" -> R.drawable.picture_colors_81
        "colors_82" -> R.drawable.picture_colors_82
        "colors_83" -> R.drawable.picture_colors_83
        "colors_84" -> R.drawable.picture_colors_84
        "colors_palette" -> R.drawable.picture_colors_palette
        "family_49" -> R.drawable.picture_family_49
        "family_50" -> R.drawable.picture_family_50
        "family_51" -> R.drawable.picture_family_51
        "family_52" -> R.drawable.picture_family_52
        "family_53" -> R.drawable.picture_family_53
        "family_54" -> R.drawable.picture_family_54
        "family_55" -> R.drawable.picture_family_55
        "family_56" -> R.drawable.picture_family_56
        "family_57" -> R.drawable.picture_family_57
        "family_58" -> R.drawable.picture_family_58
        "family_59" -> R.drawable.picture_family_59
        "food_36" -> R.drawable.picture_food_36
        "food_37" -> R.drawable.picture_food_37
        "food_38" -> R.drawable.picture_food_38
        "food_39" -> R.drawable.picture_food_39
        "food_40" -> R.drawable.picture_food_40
        "food_41" -> R.drawable.picture_food_41
        "food_42" -> R.drawable.picture_food_42
        "food_43" -> R.drawable.picture_food_43
        "food_44" -> R.drawable.picture_food_44
        "food_45" -> R.drawable.picture_food_45
        "greetings_0" -> R.drawable.picture_greetings_0
        "greetings_1" -> R.drawable.picture_greetings_1
        "greetings_2" -> R.drawable.picture_greetings_2
        "greetings_3" -> R.drawable.picture_greetings_3
        "greetings_4" -> R.drawable.picture_greetings_4
        "greetings_5" -> R.drawable.picture_greetings_5
        "greetings_6" -> R.drawable.picture_greetings_6
        "phrases_91" -> R.drawable.picture_phrases_91
        "phrases_92" -> R.drawable.picture_phrases_92
        "phrases_93" -> R.drawable.picture_phrases_93
        "phrases_94" -> R.drawable.picture_phrases_94
        "phrases_95" -> R.drawable.picture_phrases_95
        "phrases_96" -> R.drawable.picture_phrases_96
        "phrases_97" -> R.drawable.picture_phrases_97
        "school_100" -> R.drawable.picture_school_100
        "school_101" -> R.drawable.picture_school_101
        "school_102" -> R.drawable.picture_school_102
        "school_103" -> R.drawable.picture_school_103
        "school_98" -> R.drawable.picture_school_98
        "school_99" -> R.drawable.picture_school_99
        "topic_animals_home" -> R.drawable.picture_topic_animals_home
        "topic_animals_wild" -> R.drawable.picture_topic_animals_wild
        "topic_berries" -> R.drawable.picture_topic_berries
        "topic_clothes" -> R.drawable.picture_topic_clothes
        "topic_family" -> R.drawable.picture_topic_family
        "topic_school" -> R.drawable.picture_topic_school
        "topic_vegetables" -> R.drawable.picture_topic_vegetables
        "udmurt_60" -> R.drawable.picture_udmurt_60
        "udmurt_61" -> R.drawable.picture_udmurt_61
        "udmurt_62" -> R.drawable.picture_udmurt_62
        "udmurt_63" -> R.drawable.picture_udmurt_63
        "udmurt_64" -> R.drawable.picture_udmurt_64
        "udmurt_65" -> R.drawable.picture_udmurt_65
        "udmurt_66" -> R.drawable.picture_udmurt_66
        "udmurt_67" -> R.drawable.picture_udmurt_67
        "udmurt_68" -> R.drawable.picture_udmurt_68
        "udmurt_69" -> R.drawable.picture_udmurt_69
        "udmurt_70" -> R.drawable.picture_udmurt_70
        "udmurt_71" -> R.drawable.picture_udmurt_71
        "udmurt_72" -> R.drawable.picture_udmurt_72
        "vegetables_73" -> R.drawable.picture_vegetables_73
        "vegetables_74" -> R.drawable.picture_vegetables_74
        "vegetables_75" -> R.drawable.picture_vegetables_75
        "vegetables_76" -> R.drawable.picture_vegetables_76
        "vegetables_77" -> R.drawable.picture_vegetables_77
        else -> 0
    }

    fun topicWordId(topicId: String): String = when (topicId) {
        "greetings" -> "greetings_0"
        "numbers" -> "numbers"
        "animals_wild" -> "topic_animals_wild"
        "animals_home" -> "topic_animals_home"
        "food" -> "food_36"
        "clothes" -> "topic_clothes"
        "family" -> "topic_family"
        "udmurt" -> "udmurt_60"
        "vegetables" -> "topic_vegetables"
        "colors" -> "colors_palette"
        "berries" -> "topic_berries"
        "phrases" -> "phrases_94"
        "school" -> "topic_school"
        else -> topicId
    }

    internal fun number(id: String): Int? = when (id) {
        "numbers_7" -> 1
        "numbers_8" -> 2
        "numbers_9" -> 3
        "numbers_10" -> 4
        "numbers_11" -> 5
        "numbers_12" -> 6
        "numbers_13" -> 7
        "numbers_14" -> 8
        "numbers_15" -> 9
        "numbers_16" -> 10
        else -> null
    }
}

@Composable
fun VocabularyPicture(
    wordId: String,
    modifier: Modifier = Modifier,
    fallback: String = "",
    contentDescription: String? = null,
) {
    val number = VocabularyPictures.number(wordId)
    val resource = VocabularyPictures.resource(wordId)
    when {
        number != null -> NumberPicture(number.toString(), number, modifier, contentDescription)
        wordId == "numbers" -> NumberPicture("1–10", null, modifier, contentDescription)
        wordId == "colors_79" && LocalBrand.current.isDark -> OutlinedBlackSwatch(modifier, contentDescription)
        resource != 0 && LocalBrand.current.isDark -> TransparentVocabularyArtwork(resource, modifier, contentDescription)
        resource != 0 -> Image(
            painter = painterResource(resource),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
        )
        else -> Box(modifier, contentAlignment = Alignment.Center) {
            Text(fallback, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun OutlinedBlackSwatch(modifier: Modifier, description: String?) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(percent = 20)
        Spacer(
            Modifier
                .fillMaxSize(0.77f)
                .background(Color(0xFF151515), shape)
                .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, shape)
                .semantics { if (description != null) contentDescription = description },
        )
    }
}

@Composable
private fun NumberPicture(label: String, number: Int?, modifier: Modifier, description: String?) {
    val colors = MaterialTheme.colorScheme
    val semantics = if (description == null) Modifier else Modifier.clearAndSetSemantics {
        contentDescription = description
    }
    BoxWithConstraints(
        modifier = modifier
            .then(semantics)
            .background(colors.secondaryContainer, RoundedCornerShape(percent = 24)),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight)
        val dots = number?.takeIf { side >= 62.dp }
        val fontSize = with(LocalDensity.current) {
            (side * if (number == null) 0.32f else 0.58f).toSp()
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = colors.onSecondaryContainer,
                style = MaterialTheme.typography.displaySmall,
                fontSize = fontSize,
                lineHeight = fontSize,
                maxLines = 1,
                softWrap = false,
            )
            if (dots != null) {
                val dotSize = side * 0.045f
                Spacer(Modifier.size(dotSize))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(dotSize * 0.6f),
                ) {
                    repeat((dots + 4) / 5) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(dotSize * 0.6f)) {
                            repeat(minOf(5, dots - row * 5)) {
                                Spacer(Modifier.size(dotSize).background(colors.onSecondaryContainer, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}
