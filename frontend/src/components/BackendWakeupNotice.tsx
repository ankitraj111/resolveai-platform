import { useEffect, useState } from 'react';

interface BackendWakeupNoticeProps {
  active: boolean;
}

export function BackendWakeupNotice({ active }: BackendWakeupNoticeProps) {
  const [showSlowNotice, setShowSlowNotice] = useState(false);

  useEffect(() => {
    if (!active) {
      setShowSlowNotice(false);
      return;
    }
    const timer = window.setTimeout(() => setShowSlowNotice(true), 3500);
    return () => window.clearTimeout(timer);
  }, [active]);

  if (!active || !showSlowNotice) {
    return null;
  }

  return (
    <div
      role="status"
      className="mt-4 rounded-lg border border-sky-200 bg-sky-50 px-3 py-2 text-xs text-sky-800"
    >
      Waking up backend server (free-tier cold start can take 45–75 seconds)...
    </div>
  );
}
