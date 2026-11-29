import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, RefreshCw } from 'lucide-react';
import { eventService } from '../services/eventService';
import { organiserService } from '../services/organiserService';
import { extractApiError, formatDateTime } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';
import StatusBadge from '../components/StatusBadge';
import EmptyState from '../components/EmptyState';

export default function EventBookingsManagementPage() {
  const { id } = useParams();

  const [event, setEvent] = useState(null);
  const [bookings, setBookings] = useState([]);
  const [reconciliation, setReconciliation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadData = async () => {
    setError('');
    try {
      const [ev, bks, rec] = await Promise.all([
        eventService.getEvent(id),
        organiserService.getEventBookings(id),
        organiserService.getReconciliation(id),
      ]);
      setEvent(ev);
      setBookings(bks);
      setReconciliation(rec);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load event management data.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [id]);

  if (loading) return <LoadingSpinner label="Loading event bookings..." />;
  if (!event) return <AlertBanner type="error" message={error || 'Event not found'} />;

  return (
    <div className="space-y-6">
      <Link
        to="/organiser/dashboard"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-brand-600"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Organiser Dashboard
      </Link>

      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">{event.name}</h1>
          <p className="text-sm text-slate-600">
            {formatDateTime(event.eventDate)} · {event.venue}
          </p>
        </div>
        <button
          type="button"
          onClick={loadData}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className="h-4 w-4" />
          Refresh
        </button>
      </div>

      <AlertBanner type="error" message={error} onDismiss={() => setError('')} />

      <div className="grid gap-4 sm:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Capacity</p>
          <p className="mt-1 text-2xl font-bold text-slate-900">{event.capacity}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Available</p>
          <p className="mt-1 text-2xl font-bold text-brand-700">{event.availableSeats}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Active Holds</p>
          <p className="mt-1 text-2xl font-bold text-amber-700">{event.activeHolds}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Confirmed</p>
          <p className="mt-1 text-2xl font-bold text-emerald-700">{event.confirmedBookings}</p>
        </div>
      </div>

      {reconciliation && (
        <div
          className={`flex items-center gap-3 rounded-2xl border px-5 py-3.5 text-sm ${
            reconciliation.consistent
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          <CheckCircle2 className="h-5 w-5 shrink-0" />
          <span>
            Inventory Reconciliation:{' '}
            <strong>{reconciliation.consistent ? 'CONSISTENT' : `DISCREPANCY (${reconciliation.discrepancy})`}</strong>{' '}
            — Recorded Available ({reconciliation.recordedAvailableSeats}) vs Expected ({reconciliation.expectedAvailableSeats})
          </span>
        </div>
      )}

      <section className="space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Attendee Bookings ({bookings.length})</h2>
        {bookings.length === 0 ? (
          <EmptyState
            title="No confirmed bookings yet"
            description="Bookings confirmed by attendees for this event will appear here."
          />
        ) : (
          <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-5 py-3.5">Booking ID</th>
                    <th className="px-5 py-3.5">Attendee</th>
                    <th className="px-5 py-3.5">Seats</th>
                    <th className="px-5 py-3.5">Status</th>
                    <th className="px-5 py-3.5">Booked At</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {bookings.map((b) => (
                    <tr key={b.bookingId} className="hover:bg-slate-50/70">
                      <td className="px-5 py-4 font-semibold text-slate-900">#{b.bookingId}</td>
                      <td className="px-5 py-4">
                        <div className="font-medium text-slate-900">{b.attendeeName}</div>
                        <div className="text-xs text-slate-500">{b.attendeeEmail}</div>
                      </td>
                      <td className="px-5 py-4 font-medium text-slate-800">{b.quantity}</td>
                      <td className="px-5 py-4">
                        <StatusBadge status={b.status} />
                      </td>
                      <td className="px-5 py-4 text-xs text-slate-600">{formatDateTime(b.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
