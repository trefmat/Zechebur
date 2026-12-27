begin;

insert into auth.users(id) values ('650dfe66-88aa-47ae-8c8a-5e5982841638'),
                                  ('650dfe66-88aa-47ae-8c8a-5e5982841639');

do $$
begin
    if has_function_privilege('anon', 'public.sync_game_results(uuid,jsonb)', 'execute') then
        raise exception 'An anonymous user can execute sync_game_results';
    end if;
end;
$$;

set local role authenticated;
select set_config('request.jwt.claim.sub', '650dfe66-88aa-47ae-8c8a-5e5982841638', true);

do $$
declare
    owner constant uuid := '650dfe66-88aa-47ae-8c8a-5e5982841638';
    other_user constant uuid := '650dfe66-88aa-47ae-8c8a-5e5982841639';
    result_id constant uuid := 'e8398649-3ffd-459c-a591-9366780dc2e2';
    payload constant jsonb := '[
        {"id":"e8398649-3ffd-459c-a591-9366780dc2e2","game_type":"listening",
         "score":24,"correct":2,"total":3,"duration_sec":19,"played_at":"2026-01-03T08:30:25Z"}
    ]';
begin
    if public.sync_game_results(owner, payload) is distinct from array[result_id]
        or public.sync_game_results(owner, payload) is distinct from array[result_id] then
        raise exception 'Both the initial submission and its retry must be acknowledged';
    end if;
    if (select count(*) from public.game_results where id = result_id) <> 1 then
        raise exception 'A retried game was duplicated';
    end if;
    begin
        perform public.sync_game_results(other_user, payload);
        raise exception 'An outdated local owner was accepted';
    exception when insufficient_privilege then null;
    end;

    perform set_config('request.jwt.claim.sub', other_user::text, true);
    if public.sync_game_results(other_user, payload) is distinct from array[]::uuid[] then
        raise exception 'The server acknowledged a game owned by a different account';
    end if;
    if exists (select from public.game_results where id = result_id) then
        raise exception 'A different account could read the game';
    end if;

    begin
        perform public.sync_game_results(other_user, '[]'::jsonb);
        raise exception 'An empty batch was accepted';
    exception when invalid_parameter_value then null;
    end;
end;
$$;

rollback;
