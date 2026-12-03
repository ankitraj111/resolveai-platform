import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { StatusBadge } from './components/StatusBadge';

function WorkspacePlaceholder() {
  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-6">
      <div className="max-w-xl w-full rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex items-center justify-between gap-4">
          <h1 className="text-2xl font-semibold text-slate-900">ResolveAI</h1>
          <StatusBadge label="Day 2 Skeleton Ready" tone="info" />
        </div>
        <p className="mt-3 text-sm text-slate-600">
          Multi-tenant AI Customer Support Intelligence &amp; Human-in-the-Loop Copilot.
        </p>
        <div className="mt-6 rounded-lg bg-slate-50 border border-slate-200 p-4 text-xs text-slate-600 space-y-1">
          <p>
            <span className="font-semibold text-slate-800">Next milestone:</span> Connect
            authentication and ticket CRUD APIs from Spring Boot.
          </p>
        </div>
      </div>
    </div>
  );
}

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<WorkspacePlaceholder />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
