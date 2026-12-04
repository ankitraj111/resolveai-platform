import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { analyticsApi } from '../api/analyticsApi';
import { ticketApi } from '../api/ticketApi';
import { useAuth } from '../context/AuthContext';
import { AnalyticsOverview, CategoryMetric, PriorityMetric } from '../types/analytics';
import { Priority, Sentiment, TicketStatus } from '../types/common';
import { AiGeneration, SimilarTicket, TicketDetail, TicketSummary } from '../types/ticket';
import { extractApiErrorMessage } from '../utils/errorUtils';

interface DistributionItem {
  label: string;
  count: number;
  barClass?: string;
}

function getGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
}

function formatPriorityPill(priority: Priority): { label: string; classes: string } {
  if (priority === 'URGENT') return { label: 'Urgent', classes: 'bg-rose-100 text-rose-700' };
  if (priority === 'HIGH') return { label: 'High', classes: 'bg-rose-100 text-rose-700' };
  if (priority === 'MEDIUM') return { label: 'Medium', classes: 'bg-amber-100 text-amber-800' };
  return { label: 'Low', classes: 'bg-emerald-100 text-emerald-700' };
}

function formatStatusLabel(status: TicketStatus): string {
  if (status === 'IN_PROGRESS') return 'In progress';
  if (status === 'WAITING_FOR_CUSTOMER') return 'Waiting';
  if (status === 'OPEN') return 'Open';
  if (status === 'RESOLVED') return 'Resolved';
  return 'Closed';
}

function formatSentimentLabel(sentiment?: Sentiment | null): string {
  if (sentiment === 'POSITIVE') return 'Positive';
  if (sentiment === 'NEGATIVE') return 'Negative';
  if (sentiment === 'NEUTRAL') return 'Neutral';
  return 'Pending';
}

function shortTicketCode(id: string): string {
  return `TKT-${id.slice(0, 4).toUpperCase()}`;
}

function resolveBarColor(kind: 'category' | 'priority' | 'status' | 'sentiment', label: string): string {
  if (kind === 'priority') {
    if (label === 'URGENT' || label === 'HIGH') return 'bg-rose-600';
    if (label === 'MEDIUM') return 'bg-amber-500';
    return 'bg-emerald-600';
  }
  if (kind === 'sentiment') {
    if (label === 'POSITIVE') return 'bg-emerald-600';
    if (label === 'NEGATIVE') return 'bg-rose-600';
    return 'bg-slate-500';
  }
  if (kind === 'status') {
    if (label === 'RESOLVED' || label === 'CLOSED') return 'bg-emerald-600';
    if (label === 'IN_PROGRESS') return 'bg-indigo-600';
    return 'bg-slate-800';
  }
  return 'bg-indigo-600';
}

function DistributionCard({
  title,
  items,
  total,
}: {
  title: string;
  items: DistributionItem[];
  total: number;
}) {
  const maxCount = Math.max(1, ...items.map((item) => item.count));
  const denominator = Math.max(1, total);

  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
      <h2 className="text-sm font-semibold text-slate-900">{title}</h2>
      {items.length === 0 ? (
        <p className="text-xs text-slate-500">No ticket data recorded yet.</p>
      ) : (
        <div className="space-y-2.5">
          {items.map((item) => {
            const pct = Math.round((item.count / denominator) * 100);
            return (
              <div key={item.label} className="space-y-1">
                <div className="flex justify-between text-xs">
                  <span className="font-medium text-slate-700">{item.label}</span>
                  <span className="text-slate-600">
                    {item.count} ({pct}%)
                  </span>
                </div>
                <div className="h-2 w-full rounded-full bg-slate-100 overflow-hidden">
                  <div
                    className={`h-full rounded-full ${item.barClass ?? 'bg-slate-800'}`}
                    style={{ width: `${Math.round((item.count / maxCount) * 100)}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}

export function DashboardPage() {
  const { user } = useAuth();
  const [overview, setOverview] = useState<AnalyticsOverview | null>(null);
  const [categories, setCategories] = useState<CategoryMetric[]>([]);
  const [priorities, setPriorities] = useState<PriorityMetric[]>([]);
  const [queue, setQueue] = useState<TicketSummary[]>([]);

  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);
  const [selectedDetail, setSelectedDetail] = useState<TicketDetail | null>(null);
  const [selectedGenerations, setSelectedGenerations] = useState<AiGeneration[]>([]);
  const [selectedSimilar, setSelectedSimilar] = useState<SimilarTicket[]>([]);
  const [detailByTicketId, setDetailByTicketId] = useState<Record<string, TicketDetail>>({});

  const [draftText, setDraftText] = useState('');
  const [editingDraft, setEditingDraft] = useState(false);
  const [copilotBusy, setCopilotBusy] = useState(false);
  const [copilotError, setCopilotError] = useState<string | null>(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadSelectedTicketContext = useCallback(async (ticketId: string) => {
    setCopilotError(null);
    setEditingDraft(false);
    try {
      const [detail, gens, similar] = await Promise.all([
        ticketApi.getTicket(ticketId),
        ticketApi.getGenerations(ticketId).catch(() => []),
        ticketApi.getSimilarTickets(ticketId).catch(() => []),
      ]);
      setSelectedDetail(detail);
      setDetailByTicketId((prev) => ({ ...prev, [ticketId]: detail }));
      setSelectedGenerations(gens);
      setSelectedSimilar(similar);
      setDraftText(gens[0]?.response ?? '');
    } catch (err) {
      setCopilotError(extractApiErrorMessage(err, 'Failed to load AI Copilot context.'));
    }
  }, []);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [ov, cat, pri, queuePage] = await Promise.all([
        analyticsApi.getOverview(),
        analyticsApi.getByCategory(),
        analyticsApi.getByPriority(),
        ticketApi.listTickets({ page: 0, size: 6 }).catch(() => null),
      ]);
      const items = queuePage?.content ?? [];
      setOverview(ov);
      setCategories(cat);
      setPriorities(pri);
      setQueue(items);

      // Prefetch sentiments/details for queue rows cleanly in background without blocking KPIs
      if (items.length > 0) {
        const firstId = items[0].id;
        setSelectedTicketId(firstId);
        void loadSelectedTicketContext(firstId);
        void Promise.all(
          items.slice(1).map((t) => ticketApi.getTicket(t.id).catch(() => null))
        ).then((details) => {
          const map: Record<string, TicketDetail> = {};
          details.forEach((d) => {
            if (d) map[d.id] = d;
          });
          if (Object.keys(map).length > 0) {
            setDetailByTicketId((prev) => ({ ...prev, ...map }));
          }
        });
      } else {
        setSelectedTicketId(null);
        setSelectedDetail(null);
        setSelectedGenerations([]);
        setSelectedSimilar([]);
      }
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load dashboard analytics.'));
    } finally {
      setLoading(false);
    }
  }, [loadSelectedTicketContext]);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  const handleSelectRow = (ticketId: string) => {
    setSelectedTicketId(ticketId);
    void loadSelectedTicketContext(ticketId);
  };

  const latestGeneration = selectedGenerations[0] ?? null;

  const handleGenerateDraft = async () => {
    if (!selectedTicketId) return;
    setCopilotBusy(true);
    setCopilotError(null);
    try {
      const created = await ticketApi.generateResponse(selectedTicketId);
      setSelectedGenerations((prev) => [created, ...prev]);
      setDraftText(created.response);
      setEditingDraft(false);
    } catch (err) {
      setCopilotError(extractApiErrorMessage(err, 'Failed to generate AI draft.'));
    } finally {
      setCopilotBusy(false);
    }
  };

  const handleApproveDraft = async () => {
    if (!latestGeneration) return;
    setCopilotBusy(true);
    setCopilotError(null);
    try {
      const updated = await ticketApi.approveGeneration(
        latestGeneration.id,
        editingDraft ? draftText : undefined
      );
      setSelectedGenerations((prev) => [updated, ...prev.filter((g) => g.id !== updated.id)]);
      setDraftText(updated.response);
      setEditingDraft(false);
    } catch (err) {
      setCopilotError(extractApiErrorMessage(err, 'Failed to approve draft.'));
    } finally {
      setCopilotBusy(false);
    }
  };

  const handleRejectDraft = async () => {
    if (!latestGeneration) return;
    setCopilotBusy(true);
    setCopilotError(null);
    try {
      const updated = await ticketApi.rejectGeneration(latestGeneration.id);
      setSelectedGenerations((prev) => [updated, ...prev.filter((g) => g.id !== updated.id)]);
      setEditingDraft(false);
    } catch (err) {
      setCopilotError(extractApiErrorMessage(err, 'Failed to reject draft.'));
    } finally {
      setCopilotBusy(false);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading dashboard metrics...</div>;
  }

  const firstName =
    user?.fullName?.trim().split(/\s+/)[0] ||
    user?.email?.split('@')[0] ||
    'Team Member';
  const waitingCount = overview?.byStatus?.WAITING_FOR_CUSTOMER ?? 0;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">
            {getGreeting()}, {firstName}
          </h1>
          <p className="text-sm text-slate-500">
            Your queue for today · live workspace data
          </p>
        </div>
        <div className="flex items-center gap-2.5">
          <span className="inline-flex items-center rounded-full bg-emerald-100 px-3 py-1 text-xs font-medium text-emerald-800">
            Role: {user?.role ?? 'AGENT'}
          </span>
          <Link
            to="/tickets"
            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
          >
            + New Ticket
          </Link>
          <button
            type="button"
            onClick={loadDashboard}
            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
          >
            Refresh
          </button>
        </div>
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"
        >
          {error}
        </div>
      )}

      {overview && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">My open tickets</p>
              <p className="mt-1.5 text-2xl font-semibold text-slate-900">{overview.openTickets}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Waiting for customer</p>
              <p className="mt-1.5 text-2xl font-semibold text-slate-900">{waitingCount}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Resolved</p>
              <p className="mt-1.5 text-2xl font-semibold text-slate-900">
                {overview.resolvedTickets}
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Needs review</p>
              <p className="mt-1.5 text-2xl font-semibold text-slate-900">
                {overview.needsReviewTickets}
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12 items-start">
            <section className="lg:col-span-7 rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-slate-900">My queue</h2>
                <Link to="/tickets" className="text-xs font-medium text-indigo-600 hover:underline">
                  View all ({overview.totalTickets}) →
                </Link>
              </div>

              {queue.length === 0 ? (
                <p className="py-6 text-center text-xs text-slate-500">
                  No tickets in your queue yet. Create a ticket from All Tickets to start triage.
                </p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="min-w-full text-xs">
                    <thead>
                      <tr className="border-b border-slate-200 text-left font-medium text-slate-500">
                        <th className="pb-2.5 pr-3">Ticket</th>
                        <th className="pb-2.5 pr-3">Category</th>
                        <th className="pb-2.5 pr-3">Priority</th>
                        <th className="pb-2.5 pr-3">Sentiment</th>
                        <th className="pb-2.5">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {queue.map((t) => {
                        const isSelected = t.id === selectedTicketId;
                        const pri = formatPriorityPill(t.priority);
                        const detail = detailByTicketId[t.id];
                        return (
                          <tr
                            key={t.id}
                            onClick={() => handleSelectRow(t.id)}
                            className={`cursor-pointer transition-colors ${
                              isSelected ? 'bg-indigo-50/60' : 'hover:bg-slate-50'
                            }`}
                          >
                            <td className="py-3 pr-3 font-medium text-slate-900">
                              <span className="text-slate-500 mr-1.5">{shortTicketCode(t.id)}</span>
                              <Link
                                to={`/tickets/${t.id}`}
                                onClick={(e) => e.stopPropagation()}
                                className="hover:text-indigo-600 hover:underline"
                              >
                                {t.title}
                              </Link>
                            </td>
                            <td className="py-3 pr-3 text-slate-600">
                              {t.category ?? 'Unassigned'}
                            </td>
                            <td className="py-3 pr-3">
                              <span
                                className={`inline-flex items-center rounded-md px-2 py-0.5 text-[11px] font-medium ${pri.classes}`}
                              >
                                {pri.label}
                              </span>
                            </td>
                            <td className="py-3 pr-3 text-slate-600">
                              {formatSentimentLabel(detail?.latestPrediction?.sentiment)}
                            </td>
                            <td className="py-3 text-slate-700">{formatStatusLabel(t.status)}</td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="lg:col-span-5 rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-3.5">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-slate-900">
                  AI Copilot{selectedDetail ? ` · ${shortTicketCode(selectedDetail.id)}` : ''}
                </h2>
                {selectedDetail && (
                  <Link
                    to={`/tickets/${selectedDetail.id}`}
                    className="text-xs font-medium text-indigo-600 hover:underline"
                  >
                    Open ticket →
                  </Link>
                )}
              </div>

              {copilotError && (
                <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
                  {copilotError}
                </div>
              )}

              {!selectedDetail ? (
                <p className="py-6 text-center text-xs text-slate-500">
                  Select a ticket from My queue to inspect AI triage and draft responses.
                </p>
              ) : (
                <>
                  {selectedDetail.reviewStatus === 'NEEDS_REVIEW' && (
                    <div
                      role="status"
                      className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs font-medium text-amber-800"
                    >
                      Needs review: category confidence is below 0.60
                    </div>
                  )}

                  {!latestGeneration ? (
                    <div className="rounded-lg border border-dashed border-slate-200 bg-slate-50 p-4 text-center space-y-2.5">
                      <p className="text-xs text-slate-500">
                        No AI draft generated for this ticket yet.
                      </p>
                      <button
                        type="button"
                        onClick={handleGenerateDraft}
                        disabled={copilotBusy}
                        className="rounded-lg bg-indigo-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-indigo-500 disabled:opacity-60"
                      >
                        {copilotBusy ? 'Generating...' : 'Generate AI Draft'}
                      </button>
                    </div>
                  ) : (
                    <>
                      {editingDraft ? (
                        <textarea
                          aria-label="Edit AI Copilot draft"
                          rows={5}
                          value={draftText}
                          onChange={(e) => setDraftText(e.target.value)}
                          className="w-full rounded-lg border border-indigo-200 bg-slate-50 px-3 py-2.5 text-xs leading-relaxed text-slate-800 focus:border-indigo-500 focus:outline-none"
                        />
                      ) : (
                        <div className="rounded-lg bg-slate-50 border border-slate-200/80 p-3.5 text-xs leading-relaxed text-slate-700 whitespace-pre-wrap max-h-44 overflow-y-auto">
                          {latestGeneration.response}
                        </div>
                      )}

                      <div className="flex flex-wrap items-center gap-2">
                        {latestGeneration.citations.slice(0, 2).map((c) => (
                          <span
                            key={c.chunkId}
                            className="inline-flex items-center rounded-md bg-indigo-50 px-2 py-1 text-[11px] font-medium text-indigo-700"
                          >
                            {c.documentName} · p.{c.pageNumber ?? c.chunkIndex}
                          </span>
                        ))}
                        {selectedSimilar[0] && (
                          <span className="inline-flex items-center rounded-md bg-indigo-50 px-2 py-1 text-[11px] font-medium text-indigo-700">
                            Similar: {shortTicketCode(selectedSimilar[0].ticketId)}
                          </span>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-2 pt-1">
                        <button
                          type="button"
                          onClick={handleApproveDraft}
                          disabled={copilotBusy || latestGeneration.status === 'APPROVED'}
                          className="rounded-lg bg-indigo-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
                        >
                          {latestGeneration.status === 'APPROVED' ? 'Approved' : 'Approve'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setEditingDraft((prev) => !prev)}
                          disabled={copilotBusy || latestGeneration.status === 'APPROVED'}
                          className="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                        >
                          {editingDraft ? 'Cancel Edit' : 'Edit'}
                        </button>
                        <button
                          type="button"
                          onClick={handleRejectDraft}
                          disabled={copilotBusy || latestGeneration.status === 'REJECTED'}
                          className="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                        >
                          {latestGeneration.status === 'REJECTED' ? 'Rejected' : 'Reject'}
                        </button>
                      </div>
                    </>
                  )}
                </>
              )}
            </section>
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <DistributionCard
              title="Tickets by Category"
              total={overview.totalTickets}
              items={categories.map((c) => ({
                label: c.category,
                count: c.count,
                barClass: resolveBarColor('category', c.category),
              }))}
            />
            <DistributionCard
              title="Tickets by Priority"
              total={overview.totalTickets}
              items={priorities.map((p) => ({
                label: p.priority,
                count: p.count,
                barClass: resolveBarColor('priority', p.priority),
              }))}
            />
            <DistributionCard
              title="Status Distribution"
              total={overview.totalTickets}
              items={Object.entries(overview.byStatus).map(([label, count]) => ({
                label,
                count: count ?? 0,
                barClass: resolveBarColor('status', label),
              }))}
            />
            <DistributionCard
              title="Sentiment Distribution"
              total={overview.totalTickets}
              items={Object.entries(overview.bySentiment).map(([label, count]) => ({
                label,
                count: count ?? 0,
                barClass: resolveBarColor('sentiment', label),
              }))}
            />
          </div>
        </>
      )}
    </div>
  );
}

export default DashboardPage;
