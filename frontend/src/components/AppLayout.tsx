import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const WORKSPACE_NAV_ITEMS = [
  { to: '/dashboard', label: 'My Dashboard' },
  { to: '/tickets', label: 'All Tickets' },
  { to: '/knowledge', label: 'Knowledge Base' },
  { to: '/settings', label: 'Settings' },
];

export function AppLayout() {
  const { user, logout } = useAuth();

  return (
    <div className="min-h-screen bg-slate-50 flex">
      <aside className="w-60 bg-slate-950 text-slate-100 flex flex-col justify-between p-5 shrink-0">
        <div>
          <div className="pb-6 border-b border-slate-800/80">
            <span className="text-lg font-semibold tracking-tight text-white">ResolveAI</span>
          </div>
          <nav className="mt-6 space-y-1.5">
            {WORKSPACE_NAV_ITEMS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `block rounded-lg px-3.5 py-2 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-indigo-600 text-white shadow-sm'
                      : 'text-slate-300 hover:bg-slate-800/70 hover:text-white'
                  }`
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="pt-4 border-t border-slate-800/80 space-y-3">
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

      <main className="flex-1 p-6 sm:p-8 overflow-y-auto">
        <Outlet />
      </main>
    </div>
  );
}
