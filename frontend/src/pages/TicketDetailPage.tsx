import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { organizationApi } from '../api/analyticsApi';
import { ticketApi } from '../api/ticketApi';
import { AiCopilotPanel } from '../components/AiCopilotPanel';
import { StatusBadge } from '../components/StatusBadge';
import { OrganizationMember } from '../types/analytics';
import { TicketStatus } from '../types/common';
import { AiGeneration, SimilarTicket, TicketDetail, TicketMessage } from '../types/ticket';
import {
  analysisStatusTone,
  formatShortDate,
  priorityTone,
  sentimentTone,
  ticketStatusTone,
} from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

const STATUSES: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'WAITING_FOR_CUSTOMER', 'RESOLVED', 'CLOSED'];

export function TicketDetailPage() {
  const { ticketId } = useParams<{ ticketId: string }>();

  const [ticket, setTicket] = useState<TicketDetail | null>(null);
  const [similar, setSimilar] = useState<SimilarTicket[]>([]);
  const [generations, setGenerations] = useState<AiGeneration[]>([]);
  const [messages, setMessages] = useState<TicketMessage[]>([]);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selectedStatus, setSelectedStatus] = useState<TicketStatus>('OPEN');
  const [resolutionNote, setResolutionNote] = useState('');
  const [savingStatus, setSavingStatus] = useState(false);
  const [selectedAssigneeId, setSelectedAssigneeId] = useState('');
  const [savingAssignee, setSavingAssignee] = useState(false);
  const [retryingAnalysis, setRetryingAnalysis] = useState(false);
  const [messageDraft, setMessageDraft] = useState('');
  const [messageType, setMessageType] = useState<'AGENT' | 'INTERNAL_NOTE'>('AGENT');
  const [sendingMessage, setSendingMessage] = useState(false);

  const loadAll = useCallback(async () => {
    if (!ticketId) return;
    setLoading(true);
    setError(null);
    try {
      const [detail, similarList, genList, messageList, memberList] = await Promise.all([
        ticketApi.getTicket(ticketId),
        ticketApi.getSimilarTickets(ticketId).catch(() => []),
        ticketApi.getGenerations(ticketId).catch(() => []),
        ticketApi.getMessages(ticketId).catch(() => []),
        organizationApi.getMembers().catch(() => []),
      ]);
      setTicket(detail);
      setSelectedStatus(detail.status);
      setResolutionNote(detail.resolutionNote ?? '');
      setSelectedAssigneeId(detail.assignedUserId ?? '');
      setSimilar(similarList);
      setGenerations(genList);
      setMessages(messageList);
      setMembers(memberList);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load ticket details.'));
    } finally {
      setLoading(false);
    }
  }, [ticketId]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleStatusSave = async () => {
    if (!ticketId) return;
    setSavingStatus(true);
    setError(null);
    try {
      const updated = await ticketApi.updateStatus(ticketId, {
        status: selectedStatus,
        resolutionNote: resolutionNote.trim() || undefined,
      });
      setTicket(updated);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to update ticket status.'));
    } finally {
      setSavingStatus(false);
    }
  };

  const handleRetryAnalysis = async () => {
    if (!ticketId) return;
    setRetryingAnalysis(true);
    setError(null);
    try {
      await ticketApi.runAnalysis(ticketId);
      await loadAll();
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to re-run analysis.'));
    } finally {
      setRetryingAnalysis(false);
    }
  };

  const handleAssign = async () => {
    if (!ticketId || !selectedAssigneeId) return;
    setSavingAssignee(true);
    setError(null);
    try {
      const updated = await ticketApi.assignTicket(ticketId, selectedAssigneeId);
      setTicket(updated);
      setSelectedAssigneeId(updated.assignedUserId ?? selectedAssigneeId);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to assign ticket.'));
    } finally {
      setSavingAssignee(false);
    }
  };

  const handleSendMessage = async (e: FormEvent) => {
    e.preventDefault();
    if (!ticketId || !messageDraft.trim()) return;
    setSendingMessage(true);
    setError(null);
    try {
      const created = await ticketApi.addMessage(ticketId, {
        content: messageDraft.trim(),
        senderType: messageType,
      });
      setMessages((prev) => [...prev, created]);
      setMessageDraft('');
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to post message.'));
    } finally {
      setSendingMessage(false);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading ticket details...</div>;
  }

  if (error && !ticket) {
    return (
      <div className="space-y-4">
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          {error}
        </div>
        <Link to="/tickets" className="text-sm font-medium text-slate-900 hover:underline">
          ← Back to tickets
        </Link>
      </div>
    );
  }

  if (!ticket) {
    return null;
  }

  const pred = ticket.latestPrediction;
  const confidencePct =
    pred?.categoryConfidence != null ? `${Math.round(pred.categoryConfidence * 100)}%` : 'N/A';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <Link to="/tickets" className="text-xs font-medium text-slate-500 hover:text-slate-800">
            ← Back to tickets
          </Link>
          <h1 className="mt-1 text-2xl font-semibold text-slate-900">{ticket.title}</h1>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <StatusBadge label={ticket.status} tone={ticketStatusTone(ticket.status)} />
          <StatusBadge label={ticket.priority} tone={priorityTone(ticket.priority)} />
          {ticket.reviewStatus === 'NEEDS_REVIEW' && (
            <StatusBadge label="NEEDS_REVIEW" tone="warning" />
          )}
        </div>
      </div>

      {error && (
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {ticket.reviewStatus === 'NEEDS_REVIEW' && (
        <div
          role="status"
          className="rounded-xl border border-amber-300 bg-amber-50 px-4 py-3 text-sm text-amber-900"
        >
          <strong>Human Review Required:</strong> Model classification confidence is below 60% ({confidencePct}). Verify category and priority manually.
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <div className="flex flex-wrap justify-between gap-2 text-xs text-slate-500">
              <span>
                Customer: <strong className="text-slate-800">{ticket.customerName}</strong> ({ticket.customerEmail})
              </span>
              <span>Created {formatShortDate(ticket.createdAt)}</span>
            </div>
            <p className="whitespace-pre-wrap text-sm text-slate-800">{ticket.description}</p>

            <div className="border-t border-slate-200 pt-4 space-y-3">
              <div className="flex flex-wrap items-center gap-3">
                <select
                  aria-label="Ticket status"
                  value={selectedStatus}
                  onChange={(e) => setSelectedStatus(e.target.value as TicketStatus)}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                >
                  {STATUSES.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  onClick={handleStatusSave}
                  disabled={savingStatus}
                  className="rounded-lg bg-slate-900 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60"
                >
                  {savingStatus ? 'Updating...' : 'Update Status'}
                </button>
                <div className="flex flex-wrap items-center gap-2 sm:ml-auto">
                  <select
                    aria-label="Assigned agent"
                    value={selectedAssigneeId}
                    onChange={(e) => setSelectedAssigneeId(e.target.value)}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  >
                    <option value="">Unassigned</option>
                    {members.map((m) => (
                      <option key={m.userId} value={m.userId}>
                        {m.fullName} ({m.role})
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    onClick={handleAssign}
                    disabled={savingAssignee || !selectedAssigneeId}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                  >
                    {savingAssignee ? 'Assigning...' : 'Assign'}
                  </button>
                </div>
              </div>
              <input
                type="text"
                aria-label="Resolution summary"
                value={resolutionNote}
                onChange={(e) => setResolutionNote(e.target.value)}
                placeholder="Optional resolution summary (used for similar-ticket retrieval when resolved)..."
                className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-xs"
              />
            </div>
          </section>

          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold text-slate-900">ML Triage &amp; Signals</h2>
              <div className="flex items-center gap-2">
                <StatusBadge
                  label={ticket.analysisStatus}
                  tone={analysisStatusTone(ticket.analysisStatus)}
                />
                <button
                  type="button"
                  onClick={handleRetryAnalysis}
                  disabled={retryingAnalysis}
                  className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                >
                  {retryingAnalysis ? 'Running...' : 'Re-run Analysis'}
                </button>
              </div>
            </div>

            {ticket.analysisError && (
              <p className="text-xs text-rose-600">Analysis error: {ticket.analysisError}</p>
            )}

            <div className="grid grid-cols-2 gap-4 pt-2 sm:grid-cols-4 text-sm">
              <div>
                <p className="text-xs text-slate-500">Category</p>
                <p className="font-medium text-slate-900">{ticket.category ?? 'Unassigned'}</p>
              </div>
              <div>
                <p className="text-xs text-slate-500">Confidence</p>
                <p className="font-medium text-slate-900">{confidencePct}</p>
              </div>
              <div>
                <p className="text-xs text-slate-500">Sentiment</p>
                {pred?.sentiment ? (
                  <StatusBadge label={pred.sentiment} tone={sentimentTone(pred.sentiment)} />
                ) : (
                  <span className="text-xs text-slate-500">Pending</span>
                )}
              </div>
              <div>
                <p className="text-xs text-slate-500">Priority Signal</p>
                <p className="font-medium text-slate-900">
                  {pred?.predictedPriority ?? ticket.priority}{' '}
                  <span className="text-xs text-slate-500">
                    ({pred?.source === 'RULE_BASED' ? 'Rule-Based' : 'ML'})
                  </span>
                </p>
              </div>
            </div>
          </section>

          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h2 className="text-base font-semibold text-slate-900">
              Conversation &amp; Notes ({messages.length})
            </h2>
            {messages.length === 0 ? (
              <p className="text-xs text-slate-500">No messages recorded on this ticket yet.</p>
            ) : (
              <ul className="space-y-3">
                {messages.map((msg) => (
                  <li
                    key={msg.id}
                    className={`rounded-lg border p-3 text-sm space-y-1 ${
                      msg.senderType === 'INTERNAL_NOTE'
                        ? 'border-amber-200 bg-amber-50'
                        : 'border-slate-200 bg-slate-50'
                    }`}
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                      <div className="flex items-center gap-2">
                        <StatusBadge
                          label={msg.senderType}
                          tone={
                            msg.senderType === 'INTERNAL_NOTE'
                              ? 'warning'
                              : msg.senderType === 'AGENT'
                                ? 'info'
                                : 'neutral'
                          }
                        />
                        <span className="font-medium text-slate-800">{msg.senderName}</span>
                      </div>
                      <span className="text-slate-500">{formatShortDate(msg.createdAt)}</span>
                    </div>
                    <p className="whitespace-pre-wrap text-slate-800">{msg.content}</p>
                  </li>
                ))}
              </ul>
            )}

            <form onSubmit={handleSendMessage} className="border-t border-slate-200 pt-4 space-y-2">
              <div className="flex items-center justify-between gap-2">
                <label htmlFor="ticket-message-input" className="text-xs font-medium text-slate-700">
                  Add Reply or Internal Note
                </label>
                <select
                  aria-label="Message type"
                  value={messageType}
                  onChange={(e) => setMessageType(e.target.value as 'AGENT' | 'INTERNAL_NOTE')}
                  className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs"
                >
                  <option value="AGENT">Agent Reply</option>
                  <option value="INTERNAL_NOTE">Internal Note</option>
                </select>
              </div>
              <textarea
                id="ticket-message-input"
                aria-label="Message content"
                rows={3}
                value={messageDraft}
                onChange={(e) => setMessageDraft(e.target.value)}
                placeholder="Write a reply for the conversation log or an internal note for teammates..."
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-800"
              />
              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={sendingMessage || !messageDraft.trim()}
                  className="rounded-lg bg-slate-900 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-50"
                >
                  {sendingMessage ? 'Posting...' : 'Send Message'}
                </button>
              </div>
            </form>
          </section>

          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
            <h2 className="text-base font-semibold text-slate-900">
              Similar Resolved Tickets ({similar.length})
            </h2>
            {similar.length === 0 ? (
              <p className="text-xs text-slate-500">
                No similar resolved tickets found in this organization yet.
              </p>
            ) : (
              <ul className="space-y-2">
                {similar.map((item) => (
                  <li
                    key={item.ticketId}
                    className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs space-y-1"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <Link
                        to={`/tickets/${item.ticketId}`}
                        className="font-medium text-slate-900 hover:underline"
                      >
                        {item.title}
                      </Link>
                      <span className="text-slate-500">
                        Similarity: {Math.round(item.similarityScore * 100)}%
                      </span>
                    </div>
                    {item.resolutionNote && (
                      <p className="text-slate-600">Resolution: {item.resolutionNote}</p>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        <div className="lg:col-span-1">
          <AiCopilotPanel
            ticketId={ticket.id}
            initialGenerations={generations}
            onUpdated={(updated) =>
              setGenerations((prev) => [updated, ...prev.filter((g) => g.id !== updated.id)])
            }
            onUseApprovedDraft={(text) => {
              setMessageType('AGENT');
              setMessageDraft(text);
            }}
          />
        </div>
      </div>
    </div>
  );
}

export default TicketDetailPage;
