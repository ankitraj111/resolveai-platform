import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from './StatusBadge';

const WORKSPACE_NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard' },
  { to: '/tickets', label: 'Tickets' },
  { to: '/knowledge', label: 'Knowledge Base' },
  { to: '/settings', label: 'Settings' },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  return (
    <div className="min-h-screen bg-slate-50 flex">
      <aside className="w-64 bg-slate-900 text-slate-100 flex flex-col justify-between p-5">
        <div>
          <div className="flex items-center justify-between pb-6 border-b border-slate-800">
            <span className="text-lg font-semibold tracking-tight">ResolveAI</span>
            <StatusBadge label={user?.role ?? 'AGENT'} tone="info" />
          </div>
          <nav className="mt-6 space-y-1">
            {WORKSPACE_NAV_ITEMS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-slate-800 text-white'
                      : 'text-slate-300 hover:bg-slate-800/60 hover:text-white'
                  }`
                }
              >
                {item.label}
              </NavLink>
            ))}

            {isAdmin && (
              <div className="pt-4 mt-4 border-t border-slate-800 space-y-1">
                <p className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Administration
                </p>
                <NavLink
                  to="/admin"
                  className={({ isActive }) =>
                    `block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-indigo-600 text-white'
                        : 'text-indigo-200 hover:bg-slate-800/60 hover:text-white'
                    }`
                  }
                >
                  Admin Console
                </NavLink>
              </div>
            )}

            <div className="pt-4 mt-4 border-t border-slate-800">
              <NavLink
                to="/portal"
                className="block rounded-lg px-3 py-2 text-xs font-medium text-slate-400 hover:bg-slate-800/60 hover:text-white"
              >
                Switch to User Portal →
              </NavLink>
            </div>
          </nav>
        </div>

        <div className="pt-4 border-t border-slate-800 space-y-3">
          <div className="text-xs text-slate-400 truncate">
            <p className="font-medium text-slate-200 truncate">{user?.email}</p>
            <p className="truncate">{user?.organizationName ?? 'Organization'}</p>
          </div>
          <button
            type="button"
            onClick={logout}
            className="w-full rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800"
          >
            Sign out
          </button>
        </div>
      </aside>

      <main className="flex-1 p-8 overflow-y-auto">
        <Outlet />
      </main>
    </div>
  );
}
