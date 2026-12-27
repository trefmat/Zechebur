create function public.sync_game_results(p_user_id uuid, p_results jsonb)
returns uuid[]
language plpgsql
security invoker
set search_path = ''
as $$
declare
    caller uuid := auth.uid();
begin
    -- The client also names the local owner to prevent an account switch from reassigning a batch.
    if caller is null or p_user_id is distinct from caller then
        raise exception 'The batch owner must match the signed-in user' using errcode = '42501';
    end if;
    if jsonb_typeof(p_results) is distinct from 'array' then
        raise exception 'Expected an array of game results' using errcode = '22023';
    end if;
    if jsonb_array_length(p_results) not between 1 and 100 then
        raise exception 'Expected 1 to 100 game results' using errcode = '22023';
    end if;

    insert into public.game_results (id, user_id, game_type, score, correct, total, duration_sec, played_at, client_uuid)
    select r.id, caller, r.game_type, r.score, r.correct, r.total, r.duration_sec, r.played_at, r.id
    from jsonb_to_recordset(p_results) as r(
        id uuid, game_type text, score integer, correct integer,
        total integer, duration_sec integer, played_at timestamptz
    )
    where r.id is not null and r.correct between 0 and r.total
        and r.score >= 0 and r.duration_sec >= 0 and isfinite(r.played_at)
    on conflict do nothing;

    -- Replays are acknowledged too. RLS and the owner filter exclude other accounts' rows.
    return array(
        select result.id
        from public.game_results as result
        where result.user_id = caller and result.id in (
            select r.id from jsonb_to_recordset(p_results) as r(id uuid)
        )
        order by result.id
    );
end;
$$;

grant select, insert on public.game_results to authenticated;
revoke all on function public.sync_game_results(uuid, jsonb) from public, anon;
grant execute on function public.sync_game_results(uuid, jsonb) to authenticated;
