import { Calendar, MapPin, Users } from 'lucide-react';
import { Link } from 'react-router-dom';
import { formatDateTime } from '../utils/formatters';

export default function EventCard({ event, actionLabel = 'View Details', actionTo }) {
  const soldOut = event.availableSeats <= 0;
  const target = actionTo || `/events/${event.id}`;

  return (
    <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:border-brand-300 hover:shadow-md">
      <div>
        <div className="flex items-start justify-between gap-3">
          <h3 className="text-lg font-semibold text-slate-900 line-clamp-2">{event.name}</h3>
          <span
            className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold ${
              soldOut ? 'bg-rose-100 text-rose-700' : 'bg-emerald-100 text-emerald-700'
            }`}
          >
            {soldOut ? 'Sold Out' : `${event.availableSeats} / ${event.capacity} left`}
          </span>
        </div>

        <p className="mt-2 text-sm text-slate-600 line-clamp-2">{event.description}</p>

        <div className="mt-4 space-y-2 text-xs text-slate-500">
          <div className="flex items-center gap-2">
            <Calendar className="h-4 w-4 text-brand-600" />
            <span>{formatDateTime(event.eventDate)}</span>
          </div>
          <div className="flex items-center gap-2">
            <MapPin className="h-4 w-4 text-brand-600" />
            <span>{event.venue}</span>
          </div>
          <div className="flex items-center gap-2">
            <Users className="h-4 w-4 text-brand-600" />
            <span>Organised by {event.organiserName}</span>
          </div>
        </div>
      </div>

      <div className="mt-6 pt-4 border-t border-slate-100 flex items-center justify-between">
        <div className="text-xs text-slate-500">
          <span className="font-medium text-slate-700">{event.confirmedBookings}</span> booked ·{' '}
          <span className="font-medium text-slate-700">{event.activeHolds}</span> held
        </div>
        <Link
          to={target}
          className="inline-flex items-center justify-center rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white transition hover:bg-brand-700"
        >
          {actionLabel}
        </Link>
      </div>
    </div>
  );
}
