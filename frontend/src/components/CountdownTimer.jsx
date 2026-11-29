import { Clock } from 'lucide-react';
import { useCountdown } from '../hooks/useCountdown';

export default function CountdownTimer({ expiresAt }) {
  const { formatted, isExpired, secondsLeft } = useCountdown(expiresAt);

  return (
    <div
      className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-sm font-semibold ${
        isExpired
          ? 'border-rose-200 bg-rose-50 text-rose-700'
          : secondsLeft <= 30
          ? 'border-amber-200 bg-amber-50 text-amber-800'
          : 'border-brand-200 bg-brand-50 text-brand-800'
      }`}
    >
      <Clock className="h-4 w-4" />
      <span>{isExpired ? 'Hold Expired (00:00)' : `Expires in ${formatted}`}</span>
    </div>
  );
}
