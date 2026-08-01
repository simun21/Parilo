-- Parilo: PDF dokumenti za radnike
-- Pokreni u Supabase SQL Editor

ALTER TABLE workers ADD COLUMN IF NOT EXISTS document_path TEXT;
ALTER TABLE workers ADD COLUMN IF NOT EXISTS document_name TEXT;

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

CREATE OR REPLACE FUNCTION get_worker_document(p_worker_id UUID, p_pin TEXT)
RETURNS TABLE (document_path TEXT, document_name TEXT)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT w.document_path, w.document_name
  FROM workers w
  WHERE w.id = p_worker_id
    AND w.pin_hash = p_pin
    AND w.active = true
    AND w.document_path IS NOT NULL
  LIMIT 1;
$$;

GRANT EXECUTE ON FUNCTION get_worker_document(UUID, TEXT) TO anon, authenticated;
