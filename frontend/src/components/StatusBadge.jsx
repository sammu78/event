const BADGE_STYLES = {
  ACTIVE: 'bg-amber-100 text-amber-800 border-amber-200',
  CONFIRMED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  EXPIRED: 'bg-slate-100 text-slate-700 border-slate-200',
  CANCELLED: 'bg-rose-100 text-rose-800 border-rose-200',
  USER: 'bg-brand-100 text-brand-800 border-brand-200',
  ORGANISER: 'bg-indigo-100 text-indigo-800 border-indigo-200',
};

export default function StatusBadge({ status }) {
  const style = BADGE_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${style}`}>
      {status}
    </span>
  );
}
