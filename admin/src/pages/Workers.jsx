import { useEffect, useState } from 'react';
import { api } from '../api';

const emptyForm = { name: '', pin: '', active: true };

export default function Workers() {
  const [workers, setWorkers] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [pdfFiles, setPdfFiles] = useState([]);
  const [existingDocuments, setExistingDocuments] = useState([]);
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
    setPdfFiles([]);
    setExistingDocuments([]);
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

      if (pdfFiles.length > 0) {
        await api.uploadWorkerDocuments(workerId, pdfFiles);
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
    setPdfFiles([]);
    setExistingDocuments(worker.worker_documents || []);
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

  async function handleRemoveDocument(documentId) {
    if (!confirm('Remove this document?')) return;
    try {
      await api.removeWorkerDocument(documentId);
      setExistingDocuments((docs) => docs.filter((doc) => doc.id !== documentId));
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    }
  }

  function handleFileChange(e) {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;

    const invalid = files.find((file) => file.type !== 'application/pdf');
    if (invalid) {
      setError('Only PDF files are allowed.');
      e.target.value = '';
      return;
    }

    setPdfFiles((current) => [...current, ...files]);
    setError('');
    e.target.value = '';
  }

  function removePendingFile(index) {
    setPdfFiles((current) => current.filter((_, i) => i !== index));
  }

  const totalDocuments = existingDocuments.length + pdfFiles.length;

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
            <span className="file-upload-label">PDF documents</span>

            {existingDocuments.length > 0 && (
              <div className="file-list">
                {existingDocuments.map((doc) => (
                  <div key={doc.id} className="file-current">
                    <span className="file-name">{doc.document_name}</span>
                    <button
                      type="button"
                      className="btn-text danger"
                      onClick={() => handleRemoveDocument(doc.id)}
                    >
                      Remove
                    </button>
                  </div>
                ))}
              </div>
            )}

            {pdfFiles.length > 0 && (
              <div className="file-list">
                {pdfFiles.map((file, index) => (
                  <div key={`${file.name}-${index}`} className="file-current file-pending">
                    <span className="file-name">{file.name}</span>
                    <span className="muted file-pending-label">New</span>
                    <button
                      type="button"
                      className="btn-text danger"
                      onClick={() => removePendingFile(index)}
                    >
                      Remove
                    </button>
                  </div>
                ))}
              </div>
            )}

            {totalDocuments === 0 && (
              <p className="muted file-hint">No documents attached.</p>
            )}

            <label className="file-input-label">
              <input
                type="file"
                accept="application/pdf,.pdf"
                multiple
                onChange={handleFileChange}
              />
              Add PDF{totalDocuments > 0 ? 's' : ''}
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
                  <th>Documents</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {workers.map((worker) => {
                  const docCount = worker.worker_documents?.length || 0;
                  return (
                    <tr key={worker.id}>
                      <td>{worker.name}</td>
                      <td><code>{worker.pin_hash}</code></td>
                      <td>
                        {docCount > 0 ? (
                          <span className="badge badge-active">{docCount} PDF{docCount === 1 ? '' : 's'}</span>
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
                  );
                })}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
