import { useEffect, useState } from 'react';
import { ticketApi } from '../api/ticketApi';
import { AiGeneration } from '../types/ticket';
import { formatShortDate, generationStatusTone } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';
import { StatusBadge } from './StatusBadge';

interface AiCopilotPanelProps {
  ticketId: string;
  initialGenerations: AiGeneration[];
  onUpdated: (updated: AiGeneration) => void;
  onUseApprovedDraft?: (text: string) => void;
}

export function AiCopilotPanel({
  ticketId,
  initialGenerations,
  onUpdated,
  onUseApprovedDraft,
}: AiCopilotPanelProps) {
  const latest = initialGenerations[0] ?? null;
  const [draftText, setDraftText] = useState(latest?.response ?? '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setDraftText(latest?.response ?? '');
  }, [latest?.id, latest?.response]);

  const handleGenerate = async () => {
    setError(null);
    setBusy(true);
    try {
      const created = await ticketApi.generateResponse(ticketId);
      setDraftText(created.response);
      onUpdated(created);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to generate AI draft.'));
    } finally {
      setBusy(false);
    }
  };

  const handleApprove = async () => {
    if (!latest) return;
    setError(null);
    setBusy(true);
    try {
      const updated = await ticketApi.approveGeneration(latest.id, draftText);
      onUpdated(updated);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to approve draft.'));
    } finally {
      setBusy(false);
    }
  };

  const handleReject = async () => {
    if (!latest) return;
    setError(null);
    setBusy(true);
    try {
      const updated = await ticketApi.rejectGeneration(latest.id);
      onUpdated(updated);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to reject draft.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900">AI Copilot</h2>
          <p className="text-xs text-slate-500">
            Drafts require explicit human agent review. Responses are never auto-sent.
          </p>
        </div>
        <button
          type="button"
          onClick={handleGenerate}
          disabled={busy}
          className="rounded-lg bg-slate-900 px-3 py-2 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60"
        >
          {busy ? 'Working...' : latest ? 'Regenerate Draft' : 'Generate AI Draft'}
        </button>
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700"
        >
          {error}
        </div>
      )}

      {!latest ? (
        <div className="rounded-lg border border-dashed border-slate-200 bg-slate-50 p-6 text-center text-xs text-slate-500">
          No AI response draft yet. Click &quot;Generate AI Draft&quot; to retrieve grounded knowledge base context.
        </div>
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
            <div className="flex items-center gap-2">
              <StatusBadge label={latest.status} tone={generationStatusTone(latest.status)} />
              <span>Model: {latest.modelName}</span>
            </div>
            <span>Created {formatShortDate(latest.createdAt)}</span>
          </div>

          <div>
            <label htmlFor="ai-draft-editor" className="block text-xs font-medium text-slate-700">
              Response Draft (Editable before approval)
            </label>
            <textarea
              id="ai-draft-editor"
              rows={7}
              value={draftText}
              onChange={(e) => setDraftText(e.target.value)}
              disabled={latest.status === 'APPROVED' || busy}
              className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-800 disabled:bg-slate-50"
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={handleApprove}
              disabled={busy || latest.status === 'APPROVED' || !draftText.trim()}
              className="rounded-lg bg-emerald-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              Approve Draft
            </button>
            <button
              type="button"
              onClick={handleReject}
              disabled={busy || latest.status === 'REJECTED'}
              className="rounded-lg border border-rose-300 px-3.5 py-2 text-xs font-medium text-rose-700 hover:bg-rose-50 disabled:opacity-50"
            >
              Reject Draft
            </button>
            {latest.status === 'APPROVED' && onUseApprovedDraft && (
              <button
                type="button"
                onClick={() => onUseApprovedDraft(latest.response)}
                className="rounded-lg border border-slate-300 px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Copy to Reply Box
              </button>
            )}
          </div>

          <div className="border-t border-slate-200 pt-3">
            <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Knowledge Base Citations ({latest.citations.length})
            </h3>
            {latest.citations.length === 0 ? (
              <p className="mt-1 text-xs text-slate-500">
                No matching knowledge base documents retrieved for this draft.
              </p>
            ) : (
              <ul className="mt-2 space-y-2">
                {latest.citations.map((c) => (
                  <li key={c.chunkId} className="rounded-lg bg-slate-50 border border-slate-200 p-2.5 text-xs">
                    <div className="font-medium text-slate-800">
                      {c.documentName}{' '}
                      <span className="text-slate-500">
                        ({c.pageNumber ? `Page ${c.pageNumber}` : `Chunk #${c.chunkIndex}`})
                      </span>
                    </div>
                    <p className="mt-1 text-slate-600 line-clamp-2">{c.excerpt}</p>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </section>
  );
}
