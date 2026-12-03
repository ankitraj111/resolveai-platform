import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ticketApi } from '../api/ticketApi';
import { CreateTicketModal } from '../components/CreateTicketModal';
import { StatusBadge } from '../components/StatusBadge';
import { Priority, TicketCategory, TicketStatus } from '../types/common';
import { PageResponse, TicketSummary } from '../types/ticket';
import {
  analysisStatusTone,
  formatShortDate,
  priorityTone,
  ticketStatusTone,
} from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

const STATUSES: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'WAITING_FOR_CUSTOMER', 'RESOLVED', 'CLOSED'];
const PRIORITIES: Priority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];
const CATEGORIES: TicketCategory[] = [
  'Payment',
  'Order',
  'Delivery',
  'Refund',
  'Account',
  'Technical Support',
  'Other',
];

export function TicketsPage() {
  const [pageData, setPageData] = useState<PageResponse<TicketSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<TicketStatus | ''>('');
  const [priority, setPriority] = useState<Priority | ''>('');
  const [category, setCategory] = useState<TicketCategory | ''>('');
  const [search, setSearch] = useState('');
  const [modalOpen, setModalOpen] = useState(false);

  const loadTickets = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ticketApi.listTickets({
        page,
        size: 10,
        status,
        priority,
        category,
        search: search.trim(),
      });
      setPageData(data);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load tickets.'));
    } finally {
      setLoading(false);
    }
  }, [page, status, priority, category, search]);

  useEffect(() => {
    loadTickets();
  }, [loadTickets]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Support Tickets</h1>
          <p className="text-sm text-slate-600">
            Organization-scoped tickets with ML triage and human-reviewed AI drafts
          </p>
        </div>
        <button
          type="button"
          onClick={() => setModalOpen(true)}
          className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800"
        >
          + New Ticket
        </button>
      </div>

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:grid-cols-4">
        <input
          type="search"
          aria-label="Search tickets"
          value={search}
          onChange={(e) => {
            setPage(0);
            setSearch(e.target.value);
          }}
          placeholder="Search title or description..."
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
        />

        <select
          aria-label="Filter by status"
          value={status}
          onChange={(e) => {
            setPage(0);
            setStatus(e.target.value as TicketStatus | '');
          }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>

        <select
          aria-label="Filter by priority"
          value={priority}
          onChange={(e) => {
            setPage(0);
            setPriority(e.target.value as Priority | '');
          }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
        >
          <option value="">All Priorities</option>
          {PRIORITIES.map((p) => (
            <option key={p} value={p}>
              {p}
            </option>
          ))}
        </select>

        <select
          aria-label="Filter by category"
          value={category}
          onChange={(e) => {
            setPage(0);
            setCategory(e.target.value as TicketCategory | '');
          }}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
        >
          <option value="">All Categories</option>
          {CATEGORIES.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>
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
          <div className="p-8 text-center text-sm text-slate-500">Loading tickets...</div>
        ) : !pageData || pageData.content.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">
            No support tickets found matching your filters.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3">Ticket</th>
                  <th className="px-4 py-3">Customer</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Priority</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">AI Analysis</th>
                  <th className="px-4 py-3">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {pageData.content.map((ticket) => (
                  <tr key={ticket.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3">
                      <Link
                        to={`/tickets/${ticket.id}`}
                        className="font-medium text-slate-900 hover:underline"
                      >
                        {ticket.title}
                      </Link>
                      {ticket.reviewStatus === 'NEEDS_REVIEW' && (
                        <span className="ml-2">
                          <StatusBadge label="NEEDS_REVIEW" tone="warning" />
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{ticket.customerName}</td>
                    <td className="px-4 py-3 text-slate-700">{ticket.category ?? 'Pending'}</td>
                    <td className="px-4 py-3">
                      <StatusBadge label={ticket.priority} tone={priorityTone(ticket.priority)} />
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge label={ticket.status} tone={ticketStatusTone(ticket.status)} />
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge
                        label={ticket.analysisStatus}
                        tone={analysisStatusTone(ticket.analysisStatus)}
                      />
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-500">
                      {formatShortDate(ticket.createdAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {pageData && pageData.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-xs text-slate-600">
            <span>
              Page {pageData.page + 1} of {pageData.totalPages} ({pageData.totalElements} tickets)
            </span>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="rounded border border-slate-300 px-3 py-1 disabled:opacity-50"
              >
                Previous
              </button>
              <button
                type="button"
                disabled={page + 1 >= pageData.totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="rounded border border-slate-300 px-3 py-1 disabled:opacity-50"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>

      <CreateTicketModal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        onCreated={() => loadTickets()}
      />
    </div>
  );
}

export default TicketsPage;
