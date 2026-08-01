-- Parilo: PDF dokumenti za radnike (više dokumenata po radniku)
-- Pokreni u Supabase SQL Editor

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'worker-documents',
  'worker-documents',
  true,
  10485760,
  ARRAY['application/pdf']
)
ON CONFLICT (id) DO UPDATE SET
  file_size_limit = 10485760,
  allowed_mime_types = ARRAY['application/pdf'];

DROP POLICY IF EXISTS "admin_worker_docs_insert" ON storage.objects;
DROP POLICY IF EXISTS "admin_worker_docs_update" ON storage.objects;
DROP POLICY IF EXISTS "admin_worker_docs_delete" ON storage.objects;
DROP POLICY IF EXISTS "admin_worker_docs_select" ON storage.objects;
DROP POLICY IF EXISTS "public_worker_docs_read" ON storage.objects;

CREATE POLICY "admin_worker_docs_insert" ON storage.objects
  FOR INSERT TO authenticated
  WITH CHECK (bucket_id = 'worker-documents');

CREATE POLICY "admin_worker_docs_update" ON storage.objects
  FOR UPDATE TO authenticated
  USING (bucket_id = 'worker-documents');

CREATE POLICY "admin_worker_docs_delete" ON storage.objects
  FOR DELETE TO authenticated
  USING (bucket_id = 'worker-documents');

CREATE POLICY "admin_worker_docs_select" ON storage.objects
  FOR SELECT TO authenticated
  USING (bucket_id = 'worker-documents');

CREATE POLICY "public_worker_docs_read" ON storage.objects
  FOR SELECT TO anon, authenticated
  USING (bucket_id = 'worker-documents');

CREATE TABLE IF NOT EXISTS worker_documents (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  worker_id UUID NOT NULL REFERENCES workers(id) ON DELETE CASCADE,
  document_path TEXT NOT NULL,
  document_name TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS worker_documents_worker_id_idx ON worker_documents(worker_id);

ALTER TABLE worker_documents ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "admin_worker_documents_all" ON worker_documents;
CREATE POLICY "admin_worker_documents_all" ON worker_documents
  FOR ALL TO authenticated
  USING (true) WITH CHECK (true);

DROP FUNCTION IF EXISTS get_worker_document(UUID, TEXT);
DROP FUNCTION IF EXISTS get_worker_documents(UUID, TEXT);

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
