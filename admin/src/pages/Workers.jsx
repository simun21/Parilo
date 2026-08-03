import { useEffect, useState } from 'react';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';

const emptyForm = { name: '', pin: '', payroll_id: '', active: true };

function DocumentList({ documents, pendingFiles, onRemove, onRemovePending, showView = false }) {
  if (documents.length === 0 && pendingFiles.length === 0) {
    return <p className="muted file-hint">No documents attached.</p>;
  }

  return (
    <div className="file-list">
      {documents.map((doc) => (
        <div key={doc.id} className="file-current">
          <span className="file-name" title={doc.document_name}>{doc.document_name}</span>
          <div className="file-actions">
            {showView && doc.document_path && (
              <a
                href={api.getWorkerDocumentUrl(doc.document_path)}
                target="_blank"
                rel="noopener noreferrer"
                className="btn-text"
              >
                View document
              </a>
            )}
            <button
              type="button"
              className="btn-text danger"
              onClick={() => onRemove(doc.id)}
            >
              Remove
            </button>
          </div>
        </div>
      ))}
      {pendingFiles.map((file, index) => (
        <div key={`${file.name}-${index}`} className="file-current file-pending">
          <span className="file-name">{file.name}</span>
          <div className="file-actions">
            <span className="muted file-pending-label">New</span>
            <button
              type="button"
              className="btn-text danger"
              onClick={() => onRemovePending(index)}
            >
              Remove
            </button>
          </div>
        </div>
      ))}
    </div>
  );
}

export default function Workers() {
  const { t } = useLanguage();
  const [workers, setWorkers] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [pdfFiles, setPdfFiles] = useState([]);
  const [editModal, setEditModal] = useState(null);
  const [editForm, setEditForm] = useState(emptyForm);
  const [editPdfFiles, setEditPdfFiles] = useState([]);
  const [editDocuments, setEditDocuments] = useState([]);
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

  function resetAddForm() {
    setForm(emptyForm);
    setPdfFiles([]);
  }

  function openEditModal(worker) {
    setEditModal(worker);
    setEditForm({
      name: worker.name,
      pin: worker.pin_hash,
      payroll_id: worker.payroll_id || '',
      active: worker.active,
    });
    setEditPdfFiles([]);
    setEditDocuments(worker.worker_documents || []);
    setError('');
  }

  function closeEditModal() {
    setEditModal(null);
    setEditForm(emptyForm);
    setEditPdfFiles([]);
    setEditDocuments([]);
  }

  async function handleAddSubmit(e) {
    e.preventDefault();
    setSaving(true);
    try {
      const created = await api.createWorker(form);
      if (pdfFiles.length > 0) {
        await api.uploadWorkerDocuments(created.id, pdfFiles);
      }
      resetAddForm();
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleEditSubmit(e) {
    e.preventDefault();
    if (!editModal) return;
    setSaving(true);
    try {
      await api.updateWorker(editModal.id, editForm);
      if (editPdfFiles.length > 0) {
        await api.uploadWorkerDocuments(editModal.id, editPdfFiles);
      }
      closeEditModal();
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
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
      if (editModal?.id === worker.id) closeEditModal();
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRemoveDocument(documentId, isEdit = false) {
    if (!confirm('Remove this document?')) return;
    try {
      await api.removeWorkerDocument(documentId);
      if (isEdit) {
        setEditDocuments((docs) => docs.filter((doc) => doc.id !== documentId));
      }
      await loadWorkers();
    } catch (err) {
      setError(err.message);
    }
  }

  function handleFileChange(e, isEdit = false) {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;

    const invalid = files.find((file) => file.type !== 'application/pdf');
    if (invalid) {
      setError('Only PDF files are allowed.');
      e.target.value = '';
      return;
    }

    if (isEdit) {
      setEditPdfFiles((current) => [...current, ...files]);
    } else {
      setPdfFiles((current) => [...current, ...files]);
    }
    setError('');
    e.target.value = '';
  }

  function removePendingFile(index, isEdit = false) {
    if (isEdit) {
      setEditPdfFiles((current) => current.filter((_, i) => i !== index));
    } else {
      setPdfFiles((current) => current.filter((_, i) => i !== index));
    }
  }

  return (
    <div>
      <header className="page-header">
        <h1>{t.workers.title}</h1>
        <p className="muted">{t.workers.subtitle}</p>
      </header>

      {error && <p className="error">{error}</p>}

      <div className="two-col">
        <form className="card form-card" onSubmit={handleAddSubmit}>
          <h2>{t.workers.addWorker}</h2>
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
          <label>
            Payroll ID
            <input
              value={form.payroll_id}
              onChange={(e) => setForm({ ...form, payroll_id: e.target.value })}
              placeholder="e.g. 12345"
            />
            <span className="field-hint">External ID for salary exports (optional)</span>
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
            <DocumentList
              documents={[]}
              pendingFiles={pdfFiles}
              onRemove={() => {}}
              onRemovePending={(i) => removePendingFile(i)}
            />
            <label className="file-input-label">
              <input
                type="file"
                accept="application/pdf,.pdf"
                multiple
                onChange={(e) => handleFileChange(e)}
              />
              Add PDF{pdfFiles.length > 0 ? 's' : ''}
            </label>
          </div>

          <div className="form-actions">
            <button type="submit" className="btn-primary" disabled={saving}>
              {saving ? 'Saving…' : 'Add worker'}
            </button>
          </div>
        </form>

        <div className="card table-card">
          <div className="table-card-header">
            <h2>{t.workers.allWorkers}</h2>
            <p className="muted table-hint">{t.workers.tableHint}</p>
          </div>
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
                  <th>Payroll ID</th>
                  <th>Documents</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {workers.map((worker) => {
                  const docCount = worker.worker_documents?.length || 0;
                  return (
                    <tr
                      key={worker.id}
                      className="worker-row"
                      onDoubleClick={() => openEditModal(worker)}
                      title="Double-click to edit"
                    >
                      <td>{worker.name}</td>
                      <td><code>{worker.pin_hash}</code></td>
                      <td>
                        {worker.payroll_id ? (
                          <code>{worker.payroll_id}</code>
                        ) : (
                          <span className="muted">—</span>
                        )}
                      </td>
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
                      <td className="actions" onDoubleClick={(e) => e.stopPropagation()}>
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

      {editModal && (
        <div className="modal-overlay" onClick={closeEditModal}>
          <div className="modal card" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h2>Edit worker</h2>
              <button type="button" className="modal-close" onClick={closeEditModal} aria-label="Close">
                ×
              </button>
            </div>

            <form onSubmit={handleEditSubmit}>
              <label>
                Full name
                <input
                  value={editForm.name}
                  onChange={(e) => setEditForm({ ...editForm, name: e.target.value })}
                  required
                />
              </label>
              <label>
                PIN (4 digits)
                <input
                  value={editForm.pin}
                  onChange={(e) => setEditForm({ ...editForm, pin: e.target.value })}
                  maxLength={6}
                  required
                />
              </label>
              <label>
                Payroll ID
                <input
                  value={editForm.payroll_id}
                  onChange={(e) => setEditForm({ ...editForm, payroll_id: e.target.value })}
                  placeholder="e.g. 12345"
                />
                <span className="field-hint">External ID for salary exports (optional)</span>
              </label>
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={editForm.active}
                  onChange={(e) => setEditForm({ ...editForm, active: e.target.checked })}
                />
                Active (can sign in to app)
              </label>

              <div className="file-upload-section">
                <span className="file-upload-label">PDF documents</span>
                <DocumentList
                  documents={editDocuments}
                  pendingFiles={editPdfFiles}
                  onRemove={(id) => handleRemoveDocument(id, true)}
                  onRemovePending={(i) => removePendingFile(i, true)}
                  showView
                />
                <label className="file-input-label">
                  <input
                    type="file"
                    accept="application/pdf,.pdf"
                    multiple
                    onChange={(e) => handleFileChange(e, true)}
                  />
                  Add PDF
                </label>
              </div>

              <div className="form-actions">
                <button type="submit" className="btn-primary" disabled={saving}>
                  {saving ? 'Saving…' : 'Save changes'}
                </button>
                <button type="button" className="btn-secondary" onClick={closeEditModal}>
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
