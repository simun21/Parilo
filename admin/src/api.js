import { supabase } from './supabase';

const WORKER_DOCS_BUCKET = 'worker-documents';

export const api = {
  login: async (email, password) => {
    const { error } = await supabase.auth.signInWithPassword({ email, password });
    if (error) throw new Error(error.message);
  },

  logout: async () => {
    const { error } = await supabase.auth.signOut();
    if (error) throw new Error(error.message);
  },

  getStats: async () => {
    const today = new Date().toISOString().slice(0, 10);

    const [workersRes, entriesRes, todayRes] = await Promise.all([
      supabase.from('workers').select('id', { count: 'exact', head: true }).eq('active', true),
      supabase.from('apartment_entries').select('hours_spent'),
      supabase.from('work_days').select('id, apartment_entries(hours_spent)').eq('work_date', today),
    ]);

    if (workersRes.error) throw new Error(workersRes.error.message);
    if (entriesRes.error) throw new Error(entriesRes.error.message);
    if (todayRes.error) throw new Error(todayRes.error.message);

    const totalHours = (entriesRes.data || []).reduce((sum, e) => sum + Number(e.hours_spent), 0);
    const todayHours = (todayRes.data || []).reduce((sum, day) => {
      const dayHours = (day.apartment_entries || []).reduce((s, e) => s + Number(e.hours_spent), 0);
      return sum + dayHours;
    }, 0);

    return {
      activeWorkers: workersRes.count || 0,
      totalEntries: entriesRes.data?.length || 0,
      totalHours: Math.round(totalHours * 10) / 10,
      todayHours: Math.round(todayHours * 10) / 10,
      todayWorkDays: todayRes.data?.length || 0,
    };
  },

  getWorkers: async () => {
    const { data, error } = await supabase
      .from('workers')
      .select(`
        id,
        name,
        pin_hash,
        payroll_id,
        active,
        created_at,
        worker_documents ( id, document_path, document_name, created_at )
      `)
      .order('name');
    if (error) throw new Error(error.message);
    return data;
  },

  createWorker: async ({ name, pin, payroll_id, active = true }) => {
    const payload = {
      name: name.trim(),
      pin_hash: pin.trim(),
      active,
    };
    if (payroll_id !== undefined && payroll_id !== null && String(payroll_id).trim() !== '') {
      payload.payroll_id = String(payroll_id).trim();
    }

    const { data, error } = await supabase
      .from('workers')
      .insert(payload)
      .select()
      .single();
    if (error) throw new Error(error.message);
    return data;
  },

  updateWorker: async (id, { name, pin, payroll_id, active }) => {
    const updates = {};
    if (name !== undefined) updates.name = name.trim();
    if (pin !== undefined) updates.pin_hash = pin.trim();
    if (active !== undefined) updates.active = active;
    if (payroll_id !== undefined) {
      const trimmed = String(payroll_id).trim();
      updates.payroll_id = trimmed === '' ? null : trimmed;
    }

    const { data, error } = await supabase
      .from('workers')
      .update(updates)
      .eq('id', id)
      .select()
      .single();
    if (error) throw new Error(error.message);
    return data;
  },

  getWorkerDocumentUrl: (documentPath) => {
    const { data } = supabase.storage
      .from(WORKER_DOCS_BUCKET)
      .getPublicUrl(documentPath);
    return data.publicUrl;
  },

  uploadWorkerDocument: async (workerId, file) => {
    if (file.type !== 'application/pdf') {
      throw new Error('Only PDF files are allowed.');
    }

    const docId = crypto.randomUUID();
    const path = `${workerId}/${docId}.pdf`;

    const { error: uploadError } = await supabase.storage
      .from(WORKER_DOCS_BUCKET)
      .upload(path, file, { contentType: 'application/pdf' });
    if (uploadError) throw new Error(uploadError.message);

    const { error: insertError } = await supabase
      .from('worker_documents')
      .insert({
        worker_id: workerId,
        document_path: path,
        document_name: file.name,
      });
    if (insertError) throw new Error(insertError.message);
  },

  uploadWorkerDocuments: async (workerId, files) => {
    for (const file of files) {
      await api.uploadWorkerDocument(workerId, file);
    }
  },

  removeWorkerDocument: async (documentId) => {
    const { data: doc, error: fetchError } = await supabase
      .from('worker_documents')
      .select('document_path')
      .eq('id', documentId)
      .single();
    if (fetchError) throw new Error(fetchError.message);

    if (doc?.document_path) {
      const { error: removeError } = await supabase.storage
        .from(WORKER_DOCS_BUCKET)
        .remove([doc.document_path]);
      if (removeError) throw new Error(removeError.message);
    }

    const { error } = await supabase
      .from('worker_documents')
      .delete()
      .eq('id', documentId);
    if (error) throw new Error(error.message);
  },

  removeAllWorkerDocuments: async (workerId) => {
    const { data: docs, error: fetchError } = await supabase
      .from('worker_documents')
      .select('id, document_path')
      .eq('worker_id', workerId);
    if (fetchError) throw new Error(fetchError.message);

    const paths = (docs || []).map((doc) => doc.document_path).filter(Boolean);
    if (paths.length > 0) {
      const { error: removeError } = await supabase.storage
        .from(WORKER_DOCS_BUCKET)
        .remove(paths);
      if (removeError) throw new Error(removeError.message);
    }

    const { error } = await supabase
      .from('worker_documents')
      .delete()
      .eq('worker_id', workerId);
    if (error) throw new Error(error.message);
  },

  deleteWorker: async (id) => {
    try {
      await api.removeAllWorkerDocuments(id);
    } catch {
      // Continue deleting worker even if storage cleanup fails
    }
    const { error } = await supabase.from('workers').delete().eq('id', id);
    if (error) throw new Error(error.message);
  },

  getEntries: async ({ from, to, workerId } = {}) => {
    let query = supabase
      .from('apartment_entries')
      .select(`
        id,
        apartment_name,
        hours_spent,
        created_at,
        work_days (
          work_date,
          worker_id,
          workers ( id, name, payroll_id )
        )
      `)
      .order('created_at', { ascending: false });

    if (from || to || workerId) {
      const { data: workDays, error: wdError } = await supabase
        .from('work_days')
        .select('id, worker_id')
        .gte('work_date', from || '2000-01-01')
        .lte('work_date', to || '2099-12-31');

      if (wdError) throw new Error(wdError.message);

      let filtered = workDays || [];
      if (workerId) filtered = filtered.filter((wd) => wd.worker_id === workerId);

      const ids = filtered.map((wd) => wd.id);
      if (ids.length === 0) return [];

      query = query.in('work_day_id', ids);
    }

    const { data, error } = await query;
    if (error) throw new Error(error.message);

    return (data || []).map((entry) => ({
      id: entry.id,
      worker: entry.work_days?.workers?.name || 'Unknown',
      workerId: entry.work_days?.workers?.id,
      payrollId: entry.work_days?.workers?.payroll_id || '',
      date: entry.work_days?.work_date,
      location: entry.apartment_name,
      hours: Number(entry.hours_spent),
    }));
  },

  exportCsv: async (params) => {
    const rows = await api.getEntries(params);
    const header = 'Payroll ID,Worker,Date,Location,Hours\n';
    const csv = rows.map((r) => {
      const payrollId = r.payrollId || '';
      return `"${payrollId}","${r.worker}","${r.date}","${r.location}",${r.hours}`;
    }).join('\n');
    return header + csv;
  },

  getMonthlyEvidenceData: async ({ year, month, workerId } = {}) => {
    const monthStr = String(month).padStart(2, '0');
    const from = `${year}-${monthStr}-01`;
    const lastDay = new Date(year, month, 0).getDate();
    const to = `${year}-${monthStr}-${String(lastDay).padStart(2, '0')}`;

    let workersQuery = supabase
      .from('workers')
      .select('id, name, payroll_id, active')
      .order('name');

    if (workerId) {
      workersQuery = workersQuery.eq('id', workerId);
    }

    let workDaysQuery = supabase
      .from('work_days')
      .select(`
        work_date,
        worker_id,
        is_day_off,
        first_shift_start,
        first_shift_end,
        first_shift_location,
        second_shift_start,
        second_shift_end,
        second_shift_location,
        apartment_entries ( apartment_name, hours_spent )
      `)
      .gte('work_date', from)
      .lte('work_date', to);

    if (workerId) {
      workDaysQuery = workDaysQuery.eq('worker_id', workerId);
    }

    const [workersRes, workDaysRes] = await Promise.all([
      workersQuery,
      workDaysQuery,
    ]);

    if (workersRes.error) throw new Error(workersRes.error.message);
    if (workDaysRes.error) throw new Error(workDaysRes.error.message);

    return {
      workers: workersRes.data || [],
      workDays: workDaysRes.data || [],
      year,
      month,
    };
  },
};
