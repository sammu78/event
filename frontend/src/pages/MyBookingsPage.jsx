import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { RefreshCw } from 'lucide-react';
import { bookingService } from '../services/bookingService';
import { holdService } from '../services/holdService';
import { extractApiError, formatDateTime } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';
import StatusBadge from '../components/StatusBadge';
import CountdownTimer from '../components/CountdownTimer';
import EmptyState from '../components/EmptyState';

export default function MyBookingsPage() {
  const [data, setData] = useState({ holds: [], bookings: [] });
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const loadData = async () => {
    setError('');
    try {
      const res = await bookingService.getMyBookings();
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load your bookings and holds.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCancelBooking = async (bookingId) => {
    setError('');
    setSuccessMsg('');
    setBusyId(`booking-${bookingId}`);
    try {
      await bookingService.cancelBooking(bookingId);
      setSuccessMsg(`Booking #${bookingId} cancelled and seats released.`);
      await loadData();
    } catch (err) {
      setError(extractApiError(err, 'Could not cancel booking.'));
    } finally {
      setBusyId(null);
    }
  };

  const handleCancelHold = async (holdId) => {
    setError('');
    setSuccessMsg('');
    setBusyId(`hold-${holdId}`);
    try {
      await holdService.cancelHold(holdId);
      setSuccessMsg(`Hold #${holdId} cancelled and seats released.`);
      await loadData();
    } catch (err) {
      setError(extractApiError(err, 'Could not cancel hold.'));
    } finally {
      setBusyId(null);
    }
  };

  if (loading) return <LoadingSpinner label="Loading your booking history..." />;

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">My Bookings & Seat Holds</h1>
          <p className="text-sm text-slate-600">
            Track your active holds, expired/cancelled holds, confirmed tickets, and cancellations.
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
      <AlertBanner type="success" message={successMsg} onDismiss={() => setSuccessMsg('')} />

      <section className="space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Confirmed & Cancelled Bookings</h2>
        {data.bookings.length === 0 ? (
          <EmptyState
            title="No bookings yet"
            description="Reserve seats on an event and confirm your hold to see your bookings here."
            action={
              <Link
                to="/events"
                className="inline-flex rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
              >
                Browse Events
              </Link>
            }
          />
        ) : (
          <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-5 py-3.5">Booking ID</th>
                    <th className="px-5 py-3.5">Event</th>
                    <th className="px-5 py-3.5">Seats</th>
                    <th className="px-5 py-3.5">Status</th>
                    <th className="px-5 py-3.5">Created At</th>
                    <th className="px-5 py-3.5 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.bookings.map((b) => (
                    <tr key={b.id} className="hover:bg-slate-50/70">
                      <td className="px-5 py-4 font-semibold text-slate-900">#{b.id}</td>
                      <td className="px-5 py-4">
                        <Link to={`/events/${b.eventId}`} className="font-medium text-brand-700 hover:underline">
                          {b.eventName}
                        </Link>
                        <p className="text-xs text-slate-500">{b.eventVenue}</p>
                      </td>
                      <td className="px-5 py-4 font-medium text-slate-700">{b.quantity}</td>
                      <td className="px-5 py-4">
                        <StatusBadge status={b.status} />
                      </td>
                      <td className="px-5 py-4 text-xs text-slate-600">{formatDateTime(b.createdAt)}</td>
                      <td className="px-5 py-4 text-right">
                        {b.status === 'CONFIRMED' ? (
                          <button
                            type="button"
                            disabled={busyId === `booking-${b.id}`}
                            onClick={() => handleCancelBooking(b.id)}
                            className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-60"
                          >
                            {busyId === `booking-${b.id}` ? 'Cancelling...' : 'Cancel Booking'}
                          </button>
                        ) : (
                          <span className="text-xs text-slate-400">
                            Cancelled {b.cancelledAt ? formatDateTime(b.cancelledAt) : ''}
                          </span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </section>

      <section className="space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Seat Holds History</h2>
        {data.holds.length === 0 ? (
          <EmptyState title="No seat holds" description="Your temporary seat holds will appear here." />
        ) : (
          <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-5 py-3.5">Hold ID</th>
                    <th className="px-5 py-3.5">Event</th>
                    <th className="px-5 py-3.5">Seats</th>
                    <th className="px-5 py-3.5">Status</th>
                    <th className="px-5 py-3.5">Created / Expires</th>
                    <th className="px-5 py-3.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.holds.map((h) => (
                    <tr key={h.id} className="hover:bg-slate-50/70">
                      <td className="px-5 py-4 font-semibold text-slate-900">#{h.id}</td>
                      <td className="px-5 py-4">
                        <Link to={`/events/${h.eventId}`} className="font-medium text-brand-700 hover:underline">
                          {h.eventName}
                        </Link>
                      </td>
                      <td className="px-5 py-4 font-medium text-slate-700">{h.quantity}</td>
                      <td className="px-5 py-4">
                        <StatusBadge status={h.status} />
                      </td>
                      <td className="px-5 py-4 text-xs text-slate-600">
                        <div>Created: {formatDateTime(h.createdAt)}</div>
                        <div>Expires: {formatDateTime(h.expiresAt)}</div>
                        {h.status === 'ACTIVE' && (
                          <div className="mt-1.5">
                            <CountdownTimer expiresAt={h.expiresAt} />
                          </div>
                        )}
                      </td>
                      <td className="px-5 py-4 text-right">
                        {h.status === 'ACTIVE' ? (
                          <div className="flex justify-end gap-2">
                            <Link
                              to={`/holds/${h.id}`}
                              className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700"
                            >
                              Confirm
                            </Link>
                            <button
                              type="button"
                              disabled={busyId === `hold-${h.id}`}
                              onClick={() => handleCancelHold(h.id)}
                              className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-60"
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <span className="text-xs text-slate-400">—</span>
                        )}
                      </td>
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
