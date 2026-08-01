import { supabase } from './supabase';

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
      .select('id, name, pin_hash, active, created_at')
      .order('name');
    if (error) throw new Error(error.message);
    return data;
  },

  createWorker: async ({ name, pin, active = true }) => {
    const { data, error } = await supabase
      .from('workers')
      .insert({ name: name.trim(), pin_hash: pin.trim(), active })
      .select()
      .single();
    if (error) throw new Error(error.message);
    return data;
  },

  updateWorker: async (id, { name, pin, active }) => {
    const updates = {};
    if (name !== undefined) updates.name = name.trim();
    if (pin !== undefined) updates.pin_hash = pin.trim();
    if (active !== undefined) updates.active = active;

    const { data, error } = await supabase
      .from('workers')
      .update(updates)
      .eq('id', id)
      .select()
      .single();
    if (error) throw new Error(error.message);
    return data;
  },

  deleteWorker: async (id) => {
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
          workers ( id, name )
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
      date: entry.work_days?.work_date,
      location: entry.apartment_name,
      hours: Number(entry.hours_spent),
    }));
  },

  exportCsv: async (params) => {
    const rows = await api.getEntries(params);
    const header = 'Worker,Date,Location,Hours\n';
    const csv = rows.map((r) => `"${r.worker}","${r.date}","${r.location}",${r.hours}`).join('\n');
    return header + csv;
  },
};
