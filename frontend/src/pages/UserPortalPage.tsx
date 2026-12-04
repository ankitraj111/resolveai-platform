import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { analyticsApi } from '../api/analyticsApi';
import { ticketApi } from '../api/ticketApi';
import { StatusBadge } from '../components/StatusBadge';
import { AnalyticsOverview } from '../types/analytics';
import { TicketDetail, TicketMessage, TicketSummary } from '../types/ticket';
import { formatShortDate, priorityTone, ticketStatusTone } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

export function UserPortalPage() {
  const { ticketId } = useParams<{ ticketId?: string }>();

  const [overview, setOverview] = useState<AnalyticsOverview | null>(null);
  const [tickets, setTickets] = useState<TicketSummary[]>([]);
  const [selectedTicket, setSelectedTicket] = useState<TicketDetail | null>(null);
  const [messages, setMessages] = useState<TicketMessage[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadPortal = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      if (ticketId) {
        const [detail, messageList] = await Promise.all([
          ticketApi.getTicket(ticketId),
          ticketApi.getMessages(ticketId).catch(() => []),
        ]);
        setSelectedTicket(detail);
        // Hide internal agent-only notes in the normal user portal view
        setMessages(messageList.filter((m) => m.senderType !== 'INTERNAL_NOTE'));
      } else {
        const [ov, page] = await Promise.all([
          analyticsApi.getOverview(),
          ticketApi.listTickets({ page: 0, size: 20, search: search.trim() || undefined }),
        ]);
        setSelectedTicket(null);
        setOverview(ov);
        setTickets(page.content);
      }
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load support portal.'));
    } finally {
      setLoading(false);
    }
  }, [search, ticketId]);

  useEffect(() => {
    void loadPortal();
  }, [loadPortal]);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading support portal...</div>;
  }

  if (ticketId && selectedTicket) {
    return (
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <Link to="/portal" className="text-xs font-medium text-slate-500 hover:text-slate-900">
              ← Back to Support Portal
            </Link>
            <h1 className="mt-1 text-2xl font-semibold text-slate-900">{selectedTicket.title}</h1>
          </div>
          <div className="flex items-center gap-2">
            <StatusBadge label={selectedTicket.status} tone={ticketStatusTone(selectedTicket.status)} />
            <StatusBadge label={selectedTicket.priority} tone={priorityTone(selectedTicket.priority)} />
          </div>
        </div>

        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
          <div className="flex flex-wrap justify-between gap-2 text-xs text-slate-500">
            <span>
              Category: <strong className="text-slate-800">{selectedTicket.category ?? 'General'}</strong>
            </span>
            <span>Submitted {formatShortDate(selectedTicket.createdAt)}</span>
          </div>
          <p className="whitespace-pre-wrap text-sm text-slate-800">{selectedTicket.description}</p>
          {selectedTicket.resolutionNote && (
            <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-900">
              <strong>Resolution Summary:</strong> {selectedTicket.resolutionNote}
            </div>
          )}
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
          <h2 className="text-base font-semibold text-slate-900">
            Support Updates ({messages.length})
          </h2>
          {messages.length === 0 ? (
            <p className="text-xs text-slate-500">No updates yet. A support specialist will reply soon.</p>
          ) : (
            <ul className="space-y-3">
              {messages.map((msg) => (
                <li key={msg.id} className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-sm space-y-1">
                  <div className="flex items-center justify-between text-xs">
                    <div className="flex items-center gap-2">
                      <StatusBadge
                        label={msg.senderType === 'AGENT' ? 'SUPPORT REPLY' : 'CUSTOMER'}
                        tone={msg.senderType === 'AGENT' ? 'info' : 'neutral'}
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
        </section>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Support Portal</h1>
        <p className="text-sm text-slate-600">
          Track active support requests, resolution summaries, and agent updates
        </p>
      </div>

      {error && (
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {overview && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-medium text-slate-500">Total Requests</p>
            <p className="mt-1 text-2xl font-semibold text-slate-900">{overview.totalTickets}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-medium text-slate-500">In Progress / Open</p>
            <p className="mt-1 text-2xl font-semibold text-amber-700">{overview.openTickets}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-medium text-slate-500">Resolved</p>
            <p className="mt-1 text-2xl font-semibold text-emerald-700">{overview.resolvedTickets}</p>
          </div>
        </div>
      )}

      <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-semibold text-slate-900">Support Requests</h2>
          <input
            type="search"
            aria-label="Search portal tickets"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search tickets..."
            className="w-full max-w-xs rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
          />
        </div>

        {tickets.length === 0 ? (
          <p className="text-sm text-slate-500">No support requests found.</p>
        ) : (
          <ul className="divide-y divide-slate-200">
            {tickets.map((t) => (
              <li key={t.id} className="py-3 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <Link
                    to={`/portal/tickets/${t.id}`}
                    className="text-sm font-medium text-slate-900 hover:underline"
                  >
                    {t.title}
                  </Link>
                  <p className="text-xs text-slate-500">
                    {t.category ?? 'General'} · Updated {formatShortDate(t.updatedAt)}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge label={t.priority} tone={priorityTone(t.priority)} />
                  <StatusBadge label={t.status} tone={ticketStatusTone(t.status)} />
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}

export default UserPortalPage;
