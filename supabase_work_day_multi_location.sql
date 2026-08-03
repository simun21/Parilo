-- Parilo: multiple locations per shift
-- Run in Supabase SQL Editor after supabase_work_day_shifts.sql

ALTER TABLE apartment_entries
  ADD COLUMN IF NOT EXISTS shift_index SMALLINT,
  ADD COLUMN IF NOT EXISTS start_time TIME,
  ADD COLUMN IF NOT EXISTS end_time TIME,
  ADD COLUMN IF NOT EXISTS sort_order INT NOT NULL DEFAULT 0;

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
        'first_shift_entries', COALESCE(
            (SELECT json_agg(json_build_object(
                'id', ae.id,
                'location', ae.apartment_name,
                'start_time', ae.start_time,
                'end_time', ae.end_time,
                'hours_spent', ae.hours_spent
            ) ORDER BY ae.sort_order, ae.created_at)
            FROM apartment_entries ae
            WHERE ae.work_day_id = wd.id AND ae.shift_index = 1),
            '[]'::json
        ),
        'second_shift_entries', COALESCE(
            (SELECT json_agg(json_build_object(
                'id', ae.id,
                'location', ae.apartment_name,
                'start_time', ae.start_time,
                'end_time', ae.end_time,
                'hours_spent', ae.hours_spent
            ) ORDER BY ae.sort_order, ae.created_at)
            FROM apartment_entries ae
            WHERE ae.work_day_id = wd.id AND ae.shift_index = 2),
            '[]'::json
        ),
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
            'first_shift_entries', '[]'::json,
            'second_shift_entries', '[]'::json,
            'entries', '[]'::json
        );
    END IF;

    RETURN result;
END;
$$;

CREATE OR REPLACE FUNCTION save_work_day(
    p_worker_id UUID,
    p_date DATE,
    p_first_shift_entries JSON DEFAULT '[]'::json,
    p_second_shift_entries JSON DEFAULT '[]'::json,
    p_is_day_off BOOLEAN DEFAULT false
)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_work_day_id UUID;
    entry JSON;
    v_hours NUMERIC;
    v_sort INT;
    v_first_start TIME;
    v_first_end TIME;
    v_first_locations TEXT;
    v_second_start TIME;
    v_second_end TIME;
    v_second_locations TEXT;
BEGIN
    IF p_is_day_off THEN
        p_first_shift_entries := '[]'::json;
        p_second_shift_entries := '[]'::json;
    END IF;

    INSERT INTO work_days (worker_id, work_date, is_day_off)
    VALUES (p_worker_id, p_date, COALESCE(p_is_day_off, false))
    ON CONFLICT (worker_id, work_date)
    DO UPDATE SET
        updated_at = now(),
        is_day_off = COALESCE(p_is_day_off, false)
    RETURNING id INTO v_work_day_id;

    DELETE FROM apartment_entries WHERE work_day_id = v_work_day_id;

    IF NOT COALESCE(p_is_day_off, false) THEN
        v_sort := 0;
        FOR entry IN SELECT * FROM json_array_elements(COALESCE(p_first_shift_entries, '[]'::json))
        LOOP
            IF NULLIF(TRIM(entry->>'location'), '') IS NULL
               OR NULLIF(entry->>'start_time', '') IS NULL
               OR NULLIF(entry->>'end_time', '') IS NULL THEN
                CONTINUE;
            END IF;

            v_hours := EXTRACT(EPOCH FROM (
                NULLIF(entry->>'end_time', '')::TIME - NULLIF(entry->>'start_time', '')::TIME
            )) / 3600.0;
            IF v_hours < 0 THEN
                v_hours := v_hours + 24;
            END IF;

            v_sort := v_sort + 1;
            INSERT INTO apartment_entries (
                work_day_id,
                apartment_name,
                hours_spent,
                shift_index,
                start_time,
                end_time,
                sort_order
            )
            VALUES (
                v_work_day_id,
                TRIM(entry->>'location'),
                ROUND(v_hours::NUMERIC, 2),
                1,
                NULLIF(entry->>'start_time', '')::TIME,
                NULLIF(entry->>'end_time', '')::TIME,
                v_sort
            );
        END LOOP;

        v_sort := 0;
        FOR entry IN SELECT * FROM json_array_elements(COALESCE(p_second_shift_entries, '[]'::json))
        LOOP
            IF NULLIF(TRIM(entry->>'location'), '') IS NULL
               OR NULLIF(entry->>'start_time', '') IS NULL
               OR NULLIF(entry->>'end_time', '') IS NULL THEN
                CONTINUE;
            END IF;

            v_hours := EXTRACT(EPOCH FROM (
                NULLIF(entry->>'end_time', '')::TIME - NULLIF(entry->>'start_time', '')::TIME
            )) / 3600.0;
            IF v_hours < 0 THEN
                v_hours := v_hours + 24;
            END IF;

            v_sort := v_sort + 1;
            INSERT INTO apartment_entries (
                work_day_id,
                apartment_name,
                hours_spent,
                shift_index,
                start_time,
                end_time,
                sort_order
            )
            VALUES (
                v_work_day_id,
                TRIM(entry->>'location'),
                ROUND(v_hours::NUMERIC, 2),
                2,
                NULLIF(entry->>'start_time', '')::TIME,
                NULLIF(entry->>'end_time', '')::TIME,
                v_sort
            );
        END LOOP;
    END IF;

    SELECT MIN(start_time), MAX(end_time), string_agg(apartment_name, ', ' ORDER BY sort_order, created_at)
    INTO v_first_start, v_first_end, v_first_locations
    FROM apartment_entries
    WHERE work_day_id = v_work_day_id AND shift_index = 1;

    SELECT MIN(start_time), MAX(end_time), string_agg(apartment_name, ', ' ORDER BY sort_order, created_at)
    INTO v_second_start, v_second_end, v_second_locations
    FROM apartment_entries
    WHERE work_day_id = v_work_day_id AND shift_index = 2;

    UPDATE work_days
    SET
        first_shift_start = v_first_start,
        first_shift_end = v_first_end,
        first_shift_location = NULLIF(v_first_locations, ''),
        second_shift_start = v_second_start,
        second_shift_end = v_second_end,
        second_shift_location = NULLIF(v_second_locations, '')
    WHERE id = v_work_day_id;

    RETURN json_build_object('work_day_id', v_work_day_id);
END;
$$;

GRANT EXECUTE ON FUNCTION get_work_day(UUID, DATE) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION save_work_day(UUID, DATE, JSON, JSON, BOOLEAN) TO anon, authenticated;
