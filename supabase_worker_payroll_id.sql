-- Parilo: payroll / external ID za radnike (admin evidencija, izvoz u tablice)
-- Pokreni u Supabase SQL Editor

ALTER TABLE workers
  ADD COLUMN IF NOT EXISTS payroll_id TEXT;

CREATE INDEX IF NOT EXISTS workers_payroll_id_idx
  ON workers (payroll_id)
  WHERE payroll_id IS NOT NULL;

COMMENT ON COLUMN workers.payroll_id IS 'External payroll ID used for salary exports and spreadsheets';
