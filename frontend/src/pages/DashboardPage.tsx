import { useCallback, useEffect, useState } from 'react';
import { analyticsApi } from '../api/analyticsApi';
import { AnalyticsOverview, CategoryMetric, PriorityMetric } from '../types/analytics';
import { extractApiErrorMessage } from '../utils/errorUtils';

interface DistributionItem {
  label: string;
  count: number;
}

function DistributionCard({ title, items }: { title: string; items: DistributionItem[] }) {
  const maxCount = Math.max(1, ...items.map((item) => item.count));

  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
      <h2 className="text-sm font-semibold text-slate-900">{title}</h2>
      {items.length === 0 ? (
        <p className="text-xs text-slate-500">No ticket data recorded yet.</p>
      ) : (
        <div className="space-y-2.5">
          {items.map((item) => (
            <div key={item.label} className="space-y-1">
              <div className="flex justify-between text-xs">
                <span className="font-medium text-slate-700">{item.label}</span>
                <span className="text-slate-600">{item.count}</span>
              </div>
              <div className="h-2 w-full rounded-full bg-slate-100 overflow-hidden">
                <div
                  className="h-full rounded-full bg-slate-800"
                  style={{ width: `${Math.round((item.count / maxCount) * 100)}%` }}
                />
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

export function DashboardPage() {
  const [overview, setOverview] = useState<AnalyticsOverview | null>(null);
  const [categories, setCategories] = useState<CategoryMetric[]>([]);
  const [priorities, setPriorities] = useState<PriorityMetric[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [ov, cat, pri] = await Promise.all([
        analyticsApi.getOverview(),
        analyticsApi.getByCategory(),
        analyticsApi.getByPriority(),
      ]);
      setOverview(ov);
      setCategories(cat);
      setPriorities(pri);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load dashboard analytics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading dashboard metrics...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Support Overview</h1>
          <p className="text-sm text-slate-600">
            Live database-backed ticket metrics for your organization
          </p>
        </div>
        <button
          type="button"
          onClick={loadDashboard}
          className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
        >
          Refresh
        </button>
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
              <p className="mt-1 text-2xl font-semibold text-slate-900">{overview.openTickets}</p>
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
              items={categories.map((c) => ({ label: c.category, count: c.count }))}
            />
            <DistributionCard
              title="Tickets by Priority"
              items={priorities.map((p) => ({ label: p.priority, count: p.count }))}
            />
            <DistributionCard
              title="Status Distribution"
              items={Object.entries(overview.byStatus).map(([label, count]) => ({
                label,
                count: count ?? 0,
              }))}
            />
            <DistributionCard
              title="Sentiment Distribution"
              items={Object.entries(overview.bySentiment).map(([label, count]) => ({
                label,
                count: count ?? 0,
              }))}
            />
          </div>
        </>
      )}
    </div>
  );
}

export default DashboardPage;
