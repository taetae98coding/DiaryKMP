-- 루틴 단위를 공통 스펙의 유효 범위대로 확인한다. 앞뒤에 공백이 없고 줄바꿈이 없는 10자 이하의 글자이며, 비어 있을 수 있다.
-- 공백은 앱이 단위를 다듬는 Kotlin trim()의 공백(Char.isWhitespace)과, 줄바꿈은 앱의 isRoutineUnitLineBreak와 같은 글자로 본다.
-- 서버가 앱보다 좁게 보면 앱이 올바르다고 본 단위가 거절되어 그 루틴이 계속 올라가지 못하므로, 두 집합은 앱과 같아야 한다.
-- 모든 버전의 앱이 처음부터 같은 기준으로 단위를 확인해 올렸으므로 저장된 단위는 이 제약을 지킨다(2026-12-01 dev·real에서 위반 0건 확인).
-- 그래서 제약을 NOT VALID 없이 바로 검증하며, 어긋난 행이 있으면 적용이 실패해 배포가 멈춘다.
alter table public.routine
    drop constraint routine_unit_check;

alter table public.routine
    add constraint routine_unit_check check (
        char_length(unit) <= 10
        and unit !~ '^[\x9-\xD\x1C-\x20\xA0\x1680\x2000-\x200A\x2028\x2029\x202F\x205F\x3000]|[\x9-\xD\x1C-\x20\xA0\x1680\x2000-\x200A\x2028\x2029\x202F\x205F\x3000]$|[\xA-\xD\x85\x2028\x2029]'
    );

create or replace function public.push_routines(items jsonb)
    returns integer
    language plpgsql
    security definer
    set search_path = ''
as $$
declare
    current_account_id uuid := auth.uid();
    affected_count integer := 0;
    inserted_id uuid;
    item jsonb;
    item_detail jsonb;
    item_id uuid;
    linked_account_id uuid;
begin
    if current_account_id is null then
        raise exception 'Authentication is required.' using errcode = '42501';
    end if;

    if items is null or jsonb_typeof(items) <> 'array' then
        raise exception 'items must be an array.' using errcode = '22023';
    end if;

    -- 반영하기 전에 모든 항목을 확인해, 하나라도 어긋나면 아무것도 반영하지 않고 요청 전체를 거절한다.
    for item in
        select value
        from jsonb_array_elements(items)
    loop
        item_detail := item -> 'detail';

        if (item_detail ->> 'cycle') is null
            or (item_detail ->> 'cycle') not in ('FREQ=DAILY', 'FREQ=DAILY;BYDAY=MO,TU,WE,TH,FR', 'FREQ=DAILY;BYDAY=SA,SU', 'FREQ=WEEKLY;WKST=SU', 'FREQ=MONTHLY') then
            raise exception 'cycle must be one of FREQ=DAILY, FREQ=DAILY;BYDAY=MO,TU,WE,TH,FR, FREQ=DAILY;BYDAY=SA,SU, FREQ=WEEKLY;WKST=SU or FREQ=MONTHLY.' using errcode = '22023';
        end if;

        if (item_detail ->> 'unit') is null
            or char_length(item_detail ->> 'unit') > 10
            or (item_detail ->> 'unit') ~ '^[\x9-\xD\x1C-\x20\xA0\x1680\x2000-\x200A\x2028\x2029\x202F\x205F\x3000]|[\x9-\xD\x1C-\x20\xA0\x1680\x2000-\x200A\x2028\x2029\x202F\x205F\x3000]$|[\xA-\xD\x85\x2028\x2029]' then
            raise exception 'unit must be at most 10 characters without leading or trailing whitespace or line breaks.' using errcode = '22023';
        end if;

        -- CASE로 순서를 고정해 숫자가 아닌 값을 숫자로 바꾸지 않는다.
        if (case
            when item_detail -> 'goalAmount' is null then false
            when jsonb_typeof(item_detail -> 'goalAmount') = 'null' then false
            when jsonb_typeof(item_detail -> 'goalAmount') <> 'number' then true
            else (item_detail ->> 'goalAmount')::numeric not between 1 and 9999999
                or (item_detail ->> 'goalAmount')::numeric <> trunc((item_detail ->> 'goalAmount')::numeric)
        end) then
            raise exception 'goalAmount must be null or an integer between 1 and 9999999.' using errcode = '22023';
        end if;

        if (case
            when jsonb_typeof(item_detail -> 'amountPerRecord') is distinct from 'number' then true
            else (item_detail ->> 'amountPerRecord')::numeric not between 1 and 9999999
                or (item_detail ->> 'amountPerRecord')::numeric <> trunc((item_detail ->> 'amountPerRecord')::numeric)
        end) then
            raise exception 'amountPerRecord must be an integer between 1 and 9999999.' using errcode = '22023';
        end if;

        if jsonb_typeof(item -> 'isFinished') is distinct from 'boolean' then
            raise exception 'isFinished must be a boolean.' using errcode = '22023';
        end if;
    end loop;

    for item in
        select value
        from jsonb_array_elements(items)
    loop
        item_id := (item ->> 'id')::uuid;
        item_detail := item -> 'detail';

        if exists (
            select 1
            from public.account_routine
            where account_id = current_account_id
                and routine_id = item_id
        ) then
            update public.routine
            set
                title = item_detail ->> 'title',
                description = item_detail ->> 'description',
                color = (item_detail ->> 'color')::bigint,
                start_date = (item_detail ->> 'startDate')::date,
                cycle = item_detail ->> 'cycle',
                unit = item_detail ->> 'unit',
                goal_amount = (item_detail ->> 'goalAmount')::integer,
                amount_per_record = (item_detail ->> 'amountPerRecord')::integer,
                is_finished = (item ->> 'isFinished')::boolean,
                is_deleted = (item ->> 'isDeleted')::boolean,
                updated_at = (item ->> 'updatedAt')::timestamptz
            where id = item_id
                and (item ->> 'updatedAt')::timestamptz > updated_at;

            if found then
                for linked_account_id in
                    select account_id
                    from public.account_routine
                    where routine_id = item_id
                    order by account_id
                loop
                    update public.account_routine
                    set usn = public.next_account_usn(linked_account_id)
                    where account_id = linked_account_id
                        and routine_id = item_id;
                end loop;

                affected_count := affected_count + 1;
            end if;
        else
            inserted_id := null;

            insert into public.routine (
                id,
                title,
                description,
                color,
                start_date,
                cycle,
                unit,
                goal_amount,
                amount_per_record,
                is_finished,
                is_deleted,
                updated_at,
                created_at
            )
            values (
                item_id,
                item_detail ->> 'title',
                item_detail ->> 'description',
                (item_detail ->> 'color')::bigint,
                (item_detail ->> 'startDate')::date,
                item_detail ->> 'cycle',
                item_detail ->> 'unit',
                (item_detail ->> 'goalAmount')::integer,
                (item_detail ->> 'amountPerRecord')::integer,
                (item ->> 'isFinished')::boolean,
                (item ->> 'isDeleted')::boolean,
                (item ->> 'updatedAt')::timestamptz,
                (item ->> 'createdAt')::timestamptz
            )
            on conflict (id) do nothing
            returning id into inserted_id;

            if inserted_id is null then
                raise exception 'Routine is not linked to the authenticated account.'
                    using errcode = '42501';
            end if;

            insert into public.account_routine (account_id, routine_id, usn)
            values (
                current_account_id,
                inserted_id,
                public.next_account_usn(current_account_id)
            );

            affected_count := affected_count + 1;
        end if;
    end loop;

    return affected_count;
end;
$$;
