import { FormEvent, useCallback, useEffect, useState } from 'react';
import { adminApi, organizationApi } from '../api/analyticsApi';
import { StatusBadge } from '../components/StatusBadge';
import { AuditLogEntry, OrganizationInfo, OrganizationMember } from '../types/analytics';
import { Role } from '../types/common';
import { formatShortDate } from '../utils/badgeUtils';
import { extractApiErrorMessage } from '../utils/errorUtils';

const ROLES: Role[] = ['ADMIN', 'AGENT', 'VIEWER'];

interface AdminPageProps {
  section?: 'all' | 'users' | 'organization' | 'audit';
}

export function AdminPage({ section = 'all' }: AdminPageProps) {
  const [org, setOrg] = useState<OrganizationInfo | null>(null);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [orgName, setOrgName] = useState('');
  const [dailyQuota, setDailyQuota] = useState('100');
  const [savingOrg, setSavingOrg] = useState(false);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('AGENT');
  const [addingMember, setAddingMember] = useState(false);
  const [updatingRoleId, setUpdatingRoleId] = useState<string | null>(null);

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [orgInfo, memberList, logs] = await Promise.all([
        organizationApi.getCurrent(),
        organizationApi.getMembers(),
        adminApi.getAuditLogs(),
      ]);
      setOrg(orgInfo);
      setOrgName(orgInfo.name);
      setDailyQuota(String(orgInfo.dailyAiQuota));
      setMembers(memberList);
      setAuditLogs(logs);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load admin console.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAdminData();
  }, [loadAdminData]);

  const handleSaveOrg = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    const parsedQuota = Number.parseInt(dailyQuota, 10);
    if (!orgName.trim() || Number.isNaN(parsedQuota) || parsedQuota < 1 || parsedQuota > 10000) {
      setError('Organization name and a valid daily AI quota (1–10000) are required.');
      return;
    }

    setSavingOrg(true);
    try {
      const updated = await adminApi.updateOrganization({
        name: orgName.trim(),
        dailyAiQuota: parsedQuota,
      });
      setOrg(updated);
      setNotice('Organization settings updated.');
      setAuditLogs(await adminApi.getAuditLogs());
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to update organization settings.'));
    } finally {
      setSavingOrg(false);
    }
  };

  const handleAddMember = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setNotice(null);
    if (!fullName.trim() || !email.trim() || password.length < 8) {
      setError('Member name, valid email, and password (min 8 chars) are required.');
      return;
    }

    setAddingMember(true);
    try {
      const created = await adminApi.addMember({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        role,
      });
      setMembers((prev) => [...prev, created]);
      setFullName('');
      setEmail('');
      setPassword('');
      setNotice(`Added ${created.fullName} (${created.role}).`);
      setAuditLogs(await adminApi.getAuditLogs());
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to add workspace member.'));
    } finally {
      setAddingMember(false);
    }
  };

  const handleRoleChange = async (userId: string, nextRole: Role) => {
    setError(null);
    setNotice(null);
    setUpdatingRoleId(userId);
    try {
      const updated = await adminApi.updateMemberRole(userId, nextRole);
      setMembers((prev) => prev.map((m) => (m.userId === userId ? updated : m)));
      setNotice(`Updated ${updated.fullName}'s role to ${updated.role}.`);
      setAuditLogs(await adminApi.getAuditLogs());
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to update member role.'));
    } finally {
      setUpdatingRoleId(null);
    }
  };

  if (loading) {
    return <div className="p-8 text-sm text-slate-500">Loading admin console...</div>;
  }

  const adminCount = members.filter((m) => m.role === 'ADMIN').length;
  const agentCount = members.filter((m) => m.role === 'AGENT').length;
  const portalUserCount = members.filter((m) => m.role === 'VIEWER').length;
  const showUsers = section === 'all' || section === 'users';
  const showOrg = section === 'all' || section === 'organization';
  const showAudit = section === 'all' || section === 'audit';

  return (
    <div className="space-y-6">
      <div>
        <div className="flex items-center gap-2">
          <h1 className="text-2xl font-semibold text-slate-900">Admin Console</h1>
          <StatusBadge label="STANDALONE ADMIN" tone="info" />
        </div>
        <p className="text-sm text-slate-600">
          Manage workspace users, RBAC roles, AI quotas, and security audit logs
        </p>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <p className="text-xs font-medium text-slate-500">Total Users</p>
          <p className="mt-1 text-2xl font-semibold text-slate-900">{members.length}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <p className="text-xs font-medium text-slate-500">Admins / Agents</p>
          <p className="mt-1 text-2xl font-semibold text-indigo-700">
            {adminCount} / {agentCount}
          </p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <p className="text-xs font-medium text-slate-500">Portal Users</p>
          <p className="mt-1 text-2xl font-semibold text-slate-900">{portalUserCount}</p>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <p className="text-xs font-medium text-slate-500">Daily AI Quota</p>
          <p className="mt-1 text-2xl font-semibold text-emerald-700">{org?.dailyAiQuota ?? 0}</p>
        </div>
      </div>

      {error && (
        <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {notice && (
        <div role="status" className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          {notice}
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {showUsers && (
          )}

        {showOrg && (
          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Add Team Member / Portal User</h2>
          <p className="text-xs text-slate-500">
            Create AGENT accounts for support staff or VIEWER accounts for normal read-only portal users.
          </p>
          <form onSubmit={handleAddMember} className="space-y-3" noValidate>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label htmlFor="member-name" className="block text-xs font-medium text-slate-700">
                  Full name
                </label>
                <input
                  id="member-name"
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Riya Sharma"
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label htmlFor="member-role" className="block text-xs font-medium text-slate-700">
                  Role
                </label>
                <select
                  id="member-role"
                  aria-label="New member role"
                  value={role}
                  onChange={(e) => setRole(e.target.value as Role)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="AGENT">AGENT (Support Staff)</option>
                  <option value="VIEWER">VIEWER (Normal User Portal)</option>
                  <option value="ADMIN">ADMIN (Full Admin)</option>
                </select>
              </div>
            </div>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label htmlFor="member-email" className="block text-xs font-medium text-slate-700">
                  Work email
                </label>
                <input
                  id="member-email"
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="riya@company.com"
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label htmlFor="member-password" className="block text-xs font-medium text-slate-700">
                  Temporary password (min 8 chars)
                </label>
                <input
                  id="member-password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <button
              type="submit"
              disabled={addingMember}
              className="rounded-lg bg-slate-900 px-4 py-2 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60"
            >
              {addingMember ? 'Creating User...' : 'Create User'}
            </button>
          </form>
        </section>

        )}

        {showOrg && (
          <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Organization &amp; AI Quota Governance</h2>
          {org && (
            <form onSubmit={handleSaveOrg} className="space-y-3" noValidate>
              <div>
                <label htmlFor="org-name-input" className="block text-xs font-medium text-slate-700">
                  Organization Name
                </label>
                <input
                  id="org-name-input"
                  type="text"
                  value={orgName}
                  onChange={(e) => setOrgName(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label htmlFor="org-quota-input" className="block text-xs font-medium text-slate-700">
                    Daily AI Quota
                  </label>
                  <input
                    id="org-quota-input"
                    type="number"
                    min={1}
                    max={10000}
                    value={dailyQuota}
                    onChange={(e) => setDailyQuota(e.target.value)}
                    className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <span className="block text-xs font-medium text-slate-700">Current Plan</span>
                  <div className="mt-2">
                    <StatusBadge label={org.plan} tone="neutral" />
                  </div>
                </div>
              </div>
              <button
                type="submit"
                disabled={savingOrg}
                className="rounded-lg bg-slate-900 px-4 py-2 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60"
              >
                {savingOrg ? 'Saving...' : 'Save Organization'}
              </button>
            </form>
          )}
          </section>
        )}
      </div>

      {showUsers && (
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
        <h2 className="text-base font-semibold text-slate-900">
          Workspace Users &amp; Roles ({members.length})
        </h2>
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead>
              <tr className="text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                <th className="py-2 pr-4">Name</th>
                <th className="py-2 pr-4">Email</th>
                <th className="py-2 pr-4">Role</th>
                <th className="py-2">Joined</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {members.map((member) => (
                <tr key={member.userId}>
                  <td className="py-2.5 pr-4 font-medium text-slate-900">{member.fullName}</td>
                  <td className="py-2.5 pr-4 text-slate-600">{member.email}</td>
                  <td className="py-2.5 pr-4">
                    <select
                      aria-label={`Role for ${member.email}`}
                      value={member.role}
                      disabled={updatingRoleId === member.userId}
                      onChange={(e) => handleRoleChange(member.userId, e.target.value as Role)}
                      className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-medium"
                    >
                      {ROLES.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td className="py-2.5 text-xs text-slate-500">{formatShortDate(member.joinedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      )}

      {showAudit && (
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3">
        <h2 className="text-base font-semibold text-slate-900">
          Security &amp; Workflow Audit Trail ({auditLogs.length})
        </h2>
        {auditLogs.length === 0 ? (
          <p className="text-xs text-slate-500">No audit events recorded yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead>
                <tr className="text-left font-semibold uppercase tracking-wide text-slate-500">
                  <th className="py-2 pr-4">Action</th>
                  <th className="py-2 pr-4">Actor</th>
                  <th className="py-2 pr-4">Resource</th>
                  <th className="py-2">Timestamp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {auditLogs.map((log) => (
                  <tr key={log.id}>
                    <td className="py-2 pr-4 font-medium text-slate-900">{log.action}</td>
                    <td className="py-2 pr-4 text-slate-600">{log.actorEmail}</td>
                    <td className="py-2 pr-4 text-slate-600">{log.resourceType}</td>
                    <td className="py-2 text-slate-500">{formatShortDate(log.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      )}
    </div>
  );
}

export default AdminPage;
