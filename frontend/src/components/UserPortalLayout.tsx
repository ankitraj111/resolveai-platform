import { Link, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from './StatusBadge';

export function UserPortalLayout() {
  const { user, logout } = useAuth();
  const canReturnToWorkspace = user?.role === 'ADMIN' || user?.role === 'AGENT';

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-3">
            <Link to="/portal" className="text-lg font-semibold text-slate-900 tracking-tight">
              ResolveAI Support Portal
            </Link>
            <StatusBadge
              label={user?.role === 'VIEWER' ? 'USER PORTAL' : `${user?.role ?? 'USER'} PREVIEW`}
              tone="info"
            />
          </div>

          <div className="flex items-center gap-3">
            {canReturnToWorkspace && (
              <Link
                to={user?.role === 'ADMIN' ? '/admin' : '/dashboard'}
                className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
              >
                ← Back to {user?.role === 'ADMIN' ? 'Admin Workspace' : 'Agent Workspace'}
              </Link>
            )}
            <div className="hidden text-right text-xs text-slate-500 sm:block">
              <p className="font-medium text-slate-800">{user?.email}</p>
              <p>{user?.organizationName ?? 'Workspace'}</p>
            </div>
            <button
              type="button"
              onClick={logout}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
            >
              Sign out
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 p-6">
        <Outlet />
      </main>
    </div>
  );
}
