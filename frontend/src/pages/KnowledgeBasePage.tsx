import { ChangeEvent, useCallback, useEffect, useState } from 'react';
import { knowledgeApi } from '../api/knowledgeApi';
import { StatusBadge } from '../components/StatusBadge';
import { KnowledgeDocument } from '../types/knowledge';
import { documentStatusTone, formatShortDate } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

export function KnowledgeBasePage() {
  const [documents, setDocuments] = useState<KnowledgeDocument[]>([]);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadDocuments = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await knowledgeApi.listDocuments();
      setDocuments(list);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load knowledge base documents.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDocuments();
  }, [loadDocuments]);

  const handleFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setError(null);
    if (!file.name.toLowerCase().endsWith('.pdf')) {
      setError('Only PDF files (.pdf) are supported.');
      return;
    }
    if (file.size > MAX_FILE_SIZE_BYTES) {
      setError('PDF exceeds the 10 MB size limit.');
      return;
    }

    setUploading(true);
    try {
      const created = await knowledgeApi.uploadDocument(file);
      setDocuments((prev) => [created, ...prev]);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to upload PDF document.'));
    } finally {
      setUploading(false);
    }
  };

  const handleDelete = async (id: string) => {
    setError(null);
    setDeletingId(id);
    try {
      await knowledgeApi.deleteDocument(id);
      setDocuments((prev) => prev.filter((d) => d.id !== id));
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to delete document.'));
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Knowledge Base</h1>
          <p className="text-sm text-slate-600">
            Upload company policy PDFs (max 10 MB) for grounded AI Copilot citations
          </p>
        </div>

        <label className="cursor-pointer rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800">
          {uploading ? 'Uploading...' : '+ Upload PDF'}
          <input
            type="file"
            accept=".pdf,application/pdf"
            aria-label="Upload PDF document"
            disabled={uploading}
            onChange={handleFileChange}
            className="sr-only"
          />
        </label>
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"
        >
          {error}
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Loading documents...</div>
        ) : documents.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">
            No knowledge documents uploaded yet. Upload a PDF to enable RAG citations.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3">Document</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Pages</th>
                  <th className="px-4 py-3">Uploaded</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {documents.map((doc) => (
                  <tr key={doc.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3">
                      <p className="font-medium text-slate-900">{doc.filename}</p>
                      {doc.errorMessage && (
                        <p className="mt-0.5 text-xs text-rose-600">{doc.errorMessage}</p>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge label={doc.status} tone={documentStatusTone(doc.status)} />
                    </td>
                    <td className="px-4 py-3 text-slate-600">{doc.pageCount ?? '—'}</td>
                    <td className="px-4 py-3 text-xs text-slate-500">
                      {formatShortDate(doc.createdAt)}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        disabled={deletingId === doc.id}
                        onClick={() => handleDelete(doc.id)}
                        className="rounded border border-rose-300 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-50 disabled:opacity-50"
                      >
                        {deletingId === doc.id ? 'Deleting...' : 'Delete'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default KnowledgeBasePage;
