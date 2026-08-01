-- Parilo: RPC funkcija za PIN login (pokreni u Supabase SQL Editor)

CREATE OR REPLACE FUNCTION verify_worker_pin(input_pin TEXT)
RETURNS TABLE (worker_id UUID, worker_name TEXT)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT w.id, w.name
    FROM workers w
    WHERE w.pin_hash = input_pin
      AND w.active = true
    LIMIT 1;
$$;

GRANT EXECUTE ON FUNCTION verify_worker_pin(TEXT) TO anon, authenticated;
