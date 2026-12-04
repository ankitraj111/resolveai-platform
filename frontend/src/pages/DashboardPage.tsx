import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { analyticsApi } from '../api/analyticsApi';
import { ticketApi } from '../api/ticketApi';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { AnalyticsOverview, CategoryMetric, PriorityMetric } from '../types/analytics';
import { TicketSummary } from '../types/ticket';
import { formatShortDate, priorityTone, ticketStatusTone } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

interface DistributionItem {
  label: string;
  count: number;
  barClass?: string;
}

function resolveBarColor(kind: 'category' | 'priority' | 'status' | 'sentiment', label: string): string {
  if (kind === 'priority') {
    if (label === 'URGENT') return 'bg-rose-600';
    if (label === 'HIGH') return 'bg-orange-500';
    if (label === 'MEDIUM') return 'bg-amber-500';
    return 'bg-slate-500';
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
  const [recentTickets, setRecentTickets] = useState<TicketSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [ov, cat, pri, recentPage] = await Promise.all([
        analyticsApi.getOverview(),
        analyticsApi.getByCategory(),
        analyticsApi.getByPriority(),
        ticketApi.listTickets({ page: 0, size: 5 }).catch(() => null),
      ]);
      setOverview(ov);
      setCategories(cat);
      setPriorities(pri);
      setRecentTickets(recentPage?.content ?? []);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load dashboard analytics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading dashboard metrics...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Support Overview</h1>
          <p className="text-sm text-slate-600">
            Live database-backed ticket metrics for your organization
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Link
            to="/tickets"
            className="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
          >
            + Manage Tickets
          </Link>
          <Link
            to="/knowledge"
            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
          >
            Knowledge Base
          </Link>
          {user?.role === 'ADMIN' && (
            <Link
              to="/admin"
              className="rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-medium text-indigo-700 hover:bg-indigo-100"
            >
              Admin Console
            </Link>
          )}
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
              <p className="text-xs font-medium text-slate-500">Total Tickets</p>
              <p className="mt-1 text-2xl font-semibold text-slate-900">{overview.totalTickets}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Open Tickets</p>
              <p className="mt-1 text-2xl font-semibold text-indigo-700">{overview.openTickets}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Resolved Tickets</p>
              <p className="mt-1 text-2xl font-semibold text-emerald-700">
                {overview.resolvedTickets}
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-medium text-slate-500">Needs Human Review</p>
              <p className="mt-1 text-2xl font-semibold text-amber-700">
                {overview.needsReviewTickets}
              </p>
            </div>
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

          <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-slate-900">Recent Support Tickets</h2>
              <Link to="/tickets" className="text-xs font-medium text-slate-700 hover:underline">
                View all →
              </Link>
            </div>
            {recentTickets.length === 0 ? (
              <p className="text-xs text-slate-500">
                No tickets yet. Create a ticket from the Tickets page to trigger ML triage and AI Copilot.
              </p>
            ) : (
              <ul className="divide-y divide-slate-100">
                {recentTickets.map((t) => (
                  <li key={t.id} className="py-2.5 flex flex-wrap items-center justify-between gap-3">
                    <div className="min-w-0">
                      <Link
                        to={`/tickets/${t.id}`}
                        className="text-sm font-medium text-slate-900 hover:underline"
                      >
                        {t.title}
                      </Link>
                      <p className="text-xs text-slate-500">
                        {t.customerName} · {t.category ?? 'Unassigned'} · {formatShortDate(t.createdAt)}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      {t.reviewStatus === 'NEEDS_REVIEW' && (
                        <StatusBadge label="NEEDS_REVIEW" tone="warning" />
                      )}
                      <StatusBadge label={t.priority} tone={priorityTone(t.priority)} />
                      <StatusBadge label={t.status} tone={ticketStatusTone(t.status)} />
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </>
      )}
    </div>
  );
}

export default DashboardPage;
