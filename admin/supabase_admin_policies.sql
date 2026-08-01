-- Parilo Admin: RLS policies for authenticated admin users
-- Run in Supabase SQL Editor AFTER creating admin user in Authentication

ALTER TABLE workers ENABLE ROW LEVEL SECURITY;
ALTER TABLE work_days ENABLE ROW LEVEL SECURITY;
ALTER TABLE apartment_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE worker_documents ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "admin_workers_all" ON workers;
DROP POLICY IF EXISTS "admin_work_days_read" ON work_days;
DROP POLICY IF EXISTS "admin_entries_read" ON apartment_entries;
DROP POLICY IF EXISTS "admin_worker_documents_all" ON worker_documents;

CREATE POLICY "admin_workers_all" ON workers
  FOR ALL TO authenticated
  USING (true) WITH CHECK (true);

CREATE POLICY "admin_work_days_read" ON work_days
  FOR SELECT TO authenticated USING (true);

CREATE POLICY "admin_entries_read" ON apartment_entries
  FOR SELECT TO authenticated USING (true);

CREATE POLICY "admin_worker_documents_all" ON worker_documents
  FOR ALL TO authenticated
  USING (true) WITH CHECK (true);
