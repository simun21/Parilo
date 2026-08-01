-- Parilo: više PDF dokumenata po radniku
-- Pokreni u Supabase SQL Editor (nakon supabase_worker_documents.sql)

CREATE TABLE IF NOT EXISTS worker_documents (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  worker_id UUID NOT NULL REFERENCES workers(id) ON DELETE CASCADE,
  document_path TEXT NOT NULL,
  document_name TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS worker_documents_worker_id_idx ON worker_documents(worker_id);

-- Prebaci postojeći jedan dokument u novu tablicu
INSERT INTO worker_documents (worker_id, document_path, document_name)
SELECT w.id, w.document_path, COALESCE(w.document_name, 'document.pdf')
FROM workers w
WHERE w.document_path IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM worker_documents wd
    WHERE wd.worker_id = w.id AND wd.document_path = w.document_path
  );

ALTER TABLE workers DROP COLUMN IF EXISTS document_path;
ALTER TABLE workers DROP COLUMN IF EXISTS document_name;

ALTER TABLE worker_documents ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "admin_worker_documents_all" ON worker_documents;
CREATE POLICY "admin_worker_documents_all" ON worker_documents
  FOR ALL TO authenticated
  USING (true) WITH CHECK (true);

DROP FUNCTION IF EXISTS get_worker_document(UUID, TEXT);

CREATE OR REPLACE FUNCTION get_worker_documents(p_worker_id UUID, p_pin TEXT)
RETURNS TABLE (document_id UUID, document_path TEXT, document_name TEXT)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT wd.id, wd.document_path, wd.document_name
  FROM worker_documents wd
  JOIN workers w ON w.id = wd.worker_id
  WHERE w.id = p_worker_id
    AND w.pin_hash = p_pin
    AND w.active = true
  ORDER BY wd.created_at;
$$;

GRANT EXECUTE ON FUNCTION get_worker_documents(UUID, TEXT) TO anon, authenticated;
