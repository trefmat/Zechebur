alter table public.game_results
  drop constraint game_results_game_type_check,
  add constraint game_results_game_type_check check (
    game_type in ('choice', 'odd_one_out', 'sorting', 'memory', 'word_builder', 'true_false',
      'listening', 'udmurt_choice')
  );
