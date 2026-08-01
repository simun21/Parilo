import { useEffect, useState } from 'react';
import { api } from '../api';

const emptyForm = { name: '', pin: '', active: true };

export default function Workers() {
  const [workers, setWorkers] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [pdfFile, setPdfFile] = useState(null);
  const [existingDocument, setExistingDocument] = useState(null);
  const [removeDocument, setRemoveDocument] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  async function loadWorkers() {
    setLoading(true);
    try {
      setWorkers(await api.getWorkers());
      setError('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadWorkers();
  }, []);

  function resetForm() {
    setForm(emptyForm);
    setEditingId(null);
    setPdfFile(null);
    setExistingDocument(null);
    setRemoveDocument(false);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    try {
      let workerId = editingId;
      if (editingId) {
        await api.updateWorker(editingId, form);
      } else {
        const created = await api.createWorker(form);
        workerId = created.id;
      }

      if (removeDocument && editingId) {
        await api.removeWorkerDocument(workerId);
      } else if (pdfFile) {
        await api.uploadWorkerDocument(workerId, pdfFile);
      }

      resetForm();
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  function startEdit(worker) {
    setEditingId(worker.id);
    setForm({ name: worker.name, pin: worker.pin_hash, active: worker.active });
    setPdfFile(null);
    setRemoveDocument(false);
    setExistingDocument(
      worker.document_path
        ? { name: worker.document_name || 'document.pdf', path: worker.document_path }
        : null
    );
  }

  async function toggleActive(worker) {
    try {
      await api.updateWorker(worker.id, { active: !worker.active });
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDelete(worker) {
    if (!confirm(`Delete worker "${worker.name}"?`)) return;
    try {
      await api.deleteWorker(worker.id);
      if (editingId === worker.id) resetForm();
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    }
  }

  function handleFileChange(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.type !== 'application/pdf') {
      setError('Only PDF files are allowed.');
      e.target.value = '';
      return;
    }
    setPdfFile(file);
    setRemoveDocument(false);
    setError('');
  }

  const showDocument = existingDocument && !removeDocument;
  const pendingDocument = pdfFile || showDocument;

  return (
    <div>
      <header className="page-header">
        <h1>Workers</h1>
        <p className="muted">Add employees, manage PIN codes, and attach required PDF documents.</p>
      </header>

      {error && <p className="error">{error}</p>}

      <div className="two-col">
        <form className="card form-card" onSubmit={handleSubmit}>
          <h2>{editingId ? 'Edit worker' : 'Add worker'}</h2>
          <label>
            Full name
            <input
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="Ana Horvat"
              required
            />
          </label>
          <label>
            PIN (4 digits)
            <input
              value={form.pin}
              onChange={(e) => setForm({ ...form, pin: e.target.value })}
              placeholder="1234"
              maxLength={6}
              required
            />
          </label>
          <label className="checkbox-row">
            <input
              type="checkbox"
              checked={form.active}
              onChange={(e) => setForm({ ...form, active: e.target.checked })}
            />
            Active (can sign in to app)
          </label>

          <div className="file-upload-section">
            <span className="file-upload-label">PDF document</span>
            {pendingDocument ? (
              <div className="file-current">
                <span className="file-name">
                  {pdfFile ? pdfFile.name : existingDocument.name}
                </span>
                <button
                  type="button"
                  className="btn-text danger"
                  onClick={() => {
                    setPdfFile(null);
                    if (existingDocument) setRemoveDocument(true);
                  }}
                >
                  Remove
                </button>
              </div>
            ) : (
              <p className="muted file-hint">No document attached.</p>
            )}
            <label className="file-input-label">
              <input
                type="file"
                accept="application/pdf,.pdf"
                onChange={handleFileChange}
              />
              {pendingDocument ? 'Replace PDF' : 'Choose PDF'}
            </label>
          </div>

          <div className="form-actions">
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Saving…' : editingId ? 'Save changes' : 'Add worker'}
            </button>
            {editingId && (
              <button type="button" className="btn-secondary" onClick={resetForm}>
                Cancel
              </button>
            )}
          </div>
        </form>

        <div className="card table-card">
          <h2>All workers</h2>
          {loading ? (
            <p className="muted">Loading…</p>
          ) : workers.length === 0 ? (
            <p className="muted">No workers yet.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>PIN</th>
                  <th>Document</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {workers.map((worker) => (
                  <tr key={worker.id}>
                    <td>{worker.name}</td>
                    <td><code>{worker.pin_hash}</code></td>
                    <td>
                      {worker.document_path ? (
                        <span className="badge badge-active">{worker.document_name || 'PDF'}</span>
                      ) : (
                        <span className="muted">—</span>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${worker.active ? 'badge-active' : 'badge-inactive'}`}>
                        {worker.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td className="actions">
                      <button type="button" className="btn-text" onClick={() => startEdit(worker)}>
                        Edit
                      </button>
                      <button type="button" className="btn-text" onClick={() => toggleActive(worker)}>
                        {worker.active ? 'Deactivate' : 'Activate'}
                      </button>
                      <button type="button" className="btn-text danger" onClick={() => handleDelete(worker)}>
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
