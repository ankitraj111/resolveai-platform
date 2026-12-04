import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { organizationApi } from '../api/analyticsApi';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { OrganizationInfo, OrganizationMember } from '../types/analytics';
import { formatShortDate } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

export function SettingsPage() {
  const { user } = useAuth();
  const [org, setOrg] = useState<OrganizationInfo | null>(null);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadSettings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [orgInfo, memberList] = await Promise.all([
        organizationApi.getCurrent(),
        organizationApi.getMembers(),
      ]);
      setOrg(orgInfo);
      setMembers(memberList);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load organization settings.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSettings();
  }, [loadSettings]);

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading organization settings...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Organization Settings</h1>
          <p className="text-sm text-slate-600">
            Workspace profile, AI daily request quota, and team memberships
          </p>
        </div>
        {user?.role === 'ADMIN' && (
          <Link
            to="/admin"
            className="rounded-lg bg-slate-900 px-3.5 py-2 text-xs font-medium text-white hover:bg-slate-800"
          >
            Manage Team &amp; Quotas in Admin Console →
          </Link>
        )}
      </div>

      {error && (
        <div
          role="alert"
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700"
        >
          {error}
        </div>
      )}

      {org && (
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-base font-semibold text-slate-900">Workspace Profile</h2>
          <dl className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-3 text-sm">
            <div>
              <dt className="text-xs text-slate-500">Organization Name</dt>
              <dd className="font-medium text-slate-900">{org.name}</dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500">Plan</dt>
              <dd className="mt-0.5">
                <StatusBadge label={org.plan} tone="info" />
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500">Daily AI Quota</dt>
              <dd className="font-medium text-slate-900">{org.dailyAiQuota} requests / day</dd>
            </div>
          </dl>
        </section>
      )}

      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="border-b border-slate-200 px-6 py-4">
          <h2 className="text-base font-semibold text-slate-900">
            Team Members ({members.length})
          </h2>
        </div>
        {members.length === 0 ? (
          <div className="p-6 text-sm text-slate-500">No members found.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-6 py-3">Name</th>
                  <th className="px-6 py-3">Email</th>
                  <th className="px-6 py-3">Role</th>
                  <th className="px-6 py-3">Joined</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {members.map((m) => (
                  <tr key={m.userId}>
                    <td className="px-6 py-3 font-medium text-slate-900">{m.fullName}</td>
                    <td className="px-6 py-3 text-slate-600">{m.email}</td>
                    <td className="px-6 py-3">
                      <StatusBadge label={m.role} tone="neutral" />
                    </td>
                    <td className="px-6 py-3 text-xs text-slate-500">
                      {formatShortDate(m.joinedAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

export default SettingsPage;
