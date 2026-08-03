-- Parilo: shift columns on work_days + updated RPC functions
-- Run in Supabase SQL Editor after supabase_work_day.sql

ALTER TABLE work_days
  ADD COLUMN IF NOT EXISTS first_shift_start TIME,
  ADD COLUMN IF NOT EXISTS first_shift_end TIME,
  ADD COLUMN IF NOT EXISTS first_shift_location TEXT,
  ADD COLUMN IF NOT EXISTS second_shift_start TIME,
  ADD COLUMN IF NOT EXISTS second_shift_end TIME,
  ADD COLUMN IF NOT EXISTS second_shift_location TEXT,
  ADD COLUMN IF NOT EXISTS is_day_off BOOLEAN NOT NULL DEFAULT false;

CREATE OR REPLACE FUNCTION get_work_day(p_worker_id UUID, p_date DATE)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    result JSON;
BEGIN
    SELECT json_build_object(
        'work_day_id', wd.id,
        'work_date', wd.work_date,
        'is_day_off', COALESCE(wd.is_day_off, false),
        'first_shift_start', wd.first_shift_start,
        'first_shift_end', wd.first_shift_end,
        'first_shift_location', wd.first_shift_location,
        'second_shift_start', wd.second_shift_start,
        'second_shift_end', wd.second_shift_end,
        'second_shift_location', wd.second_shift_location,
        'entries', COALESCE(
            (SELECT json_agg(json_build_object(
                'id', ae.id,
                'apartment_name', ae.apartment_name,
                'hours_spent', ae.hours_spent
            ) ORDER BY ae.created_at)
            FROM apartment_entries ae
            WHERE ae.work_day_id = wd.id),
            '[]'::json
        )
    )
    INTO result
    FROM work_days wd
    WHERE wd.worker_id = p_worker_id
      AND wd.work_date = p_date;

    IF result IS NULL THEN
        result := json_build_object(
            'work_day_id', null,
            'work_date', p_date,
            'is_day_off', false,
            'first_shift_start', null,
            'first_shift_end', null,
            'first_shift_location', null,
            'second_shift_start', null,
            'second_shift_end', null,
            'second_shift_location', null,
            'entries', '[]'::json
        );
    END IF;

    RETURN result;
END;
$$;

CREATE OR REPLACE FUNCTION save_work_day(
    p_worker_id UUID,
    p_date DATE,
    p_first_shift_start TEXT DEFAULT NULL,
    p_first_shift_end TEXT DEFAULT NULL,
    p_first_shift_location TEXT DEFAULT NULL,
    p_second_shift_start TEXT DEFAULT NULL,
    p_second_shift_end TEXT DEFAULT NULL,
    p_second_shift_location TEXT DEFAULT NULL,
    p_is_day_off BOOLEAN DEFAULT false,
    p_entries JSON DEFAULT NULL
)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_work_day_id UUID;
    entry JSON;
    v_first_hours NUMERIC := 0;
    v_second_hours NUMERIC := 0;
BEGIN
    IF p_is_day_off THEN
        p_first_shift_start := NULL;
        p_first_shift_end := NULL;
        p_first_shift_location := NULL;
        p_second_shift_start := NULL;
        p_second_shift_end := NULL;
        p_second_shift_location := NULL;
    END IF;

    INSERT INTO work_days (
        worker_id,
        work_date,
        first_shift_start,
        first_shift_end,
        first_shift_location,
        second_shift_start,
        second_shift_end,
        second_shift_location,
        is_day_off
    )
    VALUES (
        p_worker_id,
        p_date,
        NULLIF(p_first_shift_start, '')::TIME,
        NULLIF(p_first_shift_end, '')::TIME,
        NULLIF(TRIM(p_first_shift_location), ''),
        NULLIF(p_second_shift_start, '')::TIME,
        NULLIF(p_second_shift_end, '')::TIME,
        NULLIF(TRIM(p_second_shift_location), ''),
        COALESCE(p_is_day_off, false)
    )
    ON CONFLICT (worker_id, work_date)
    DO UPDATE SET
        updated_at = now(),
        first_shift_start = EXCLUDED.first_shift_start,
        first_shift_end = EXCLUDED.first_shift_end,
        first_shift_location = EXCLUDED.first_shift_location,
        second_shift_start = EXCLUDED.second_shift_start,
        second_shift_end = EXCLUDED.second_shift_end,
        second_shift_location = EXCLUDED.second_shift_location,
        is_day_off = EXCLUDED.is_day_off
    RETURNING id INTO v_work_day_id;

    DELETE FROM apartment_entries WHERE work_day_id = v_work_day_id;

    IF NOT COALESCE(p_is_day_off, false) THEN
        IF p_first_shift_start IS NOT NULL AND p_first_shift_end IS NOT NULL
           AND NULLIF(TRIM(p_first_shift_location), '') IS NOT NULL THEN
            v_first_hours := EXTRACT(EPOCH FROM (
                NULLIF(p_first_shift_end, '')::TIME - NULLIF(p_first_shift_start, '')::TIME
            )) / 3600.0;
            IF v_first_hours < 0 THEN
                v_first_hours := v_first_hours + 24;
            END IF;
            INSERT INTO apartment_entries (work_day_id, apartment_name, hours_spent)
            VALUES (v_work_day_id, TRIM(p_first_shift_location), ROUND(v_first_hours::NUMERIC, 2));
        END IF;

        IF p_second_shift_start IS NOT NULL AND p_second_shift_end IS NOT NULL
           AND NULLIF(TRIM(p_second_shift_location), '') IS NOT NULL THEN
            v_second_hours := EXTRACT(EPOCH FROM (
                NULLIF(p_second_shift_end, '')::TIME - NULLIF(p_second_shift_start, '')::TIME
            )) / 3600.0;
            IF v_second_hours < 0 THEN
                v_second_hours := v_second_hours + 24;
            END IF;
            INSERT INTO apartment_entries (work_day_id, apartment_name, hours_spent)
            VALUES (v_work_day_id, TRIM(p_second_shift_location), ROUND(v_second_hours::NUMERIC, 2));
        END IF;
    END IF;

    -- Legacy fallback: accept p_entries when no shift times provided
    IF p_entries IS NOT NULL
       AND json_array_length(p_entries) > 0
       AND p_first_shift_start IS NULL
       AND p_second_shift_start IS NULL THEN
        FOR entry IN SELECT * FROM json_array_elements(p_entries)
        LOOP
            INSERT INTO apartment_entries (work_day_id, apartment_name, hours_spent)
            VALUES (
                v_work_day_id,
                entry->>'apartment_name',
                (entry->>'hours_spent')::NUMERIC
            );
        END LOOP;
    END IF;

    RETURN json_build_object('work_day_id', v_work_day_id);
END;
$$;

GRANT EXECUTE ON FUNCTION get_work_day(UUID, DATE) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION save_work_day(UUID, DATE, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT, BOOLEAN, JSON) TO anon, authenticated;
