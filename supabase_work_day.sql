-- Parilo: RPC funkcije za učitavanje i spremanje radnih dana
-- Pokreni u Supabase SQL Editor
-- Za smjene (prva/druga smjena) pokreni i supabase_work_day_shifts.sql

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
            'entries', '[]'::json
        );
    END IF;

    RETURN result;
END;
$$;

CREATE OR REPLACE FUNCTION save_work_day(
    p_worker_id UUID,
    p_date DATE,
    p_entries JSON
)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_work_day_id UUID;
    entry JSON;
BEGIN
    INSERT INTO work_days (worker_id, work_date)
    VALUES (p_worker_id, p_date)
    ON CONFLICT (worker_id, work_date)
    DO UPDATE SET updated_at = now()
    RETURNING id INTO v_work_day_id;

    DELETE FROM apartment_entries WHERE work_day_id = v_work_day_id;

    IF p_entries IS NOT NULL AND json_array_length(p_entries) > 0 THEN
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
GRANT EXECUTE ON FUNCTION save_work_day(UUID, DATE, JSON) TO anon, authenticated;
