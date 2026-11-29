import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, CheckCircle2, MapPin, ShieldCheck } from 'lucide-react';
import { holdService } from '../services/holdService';
import { bookingService } from '../services/bookingService';
import { extractApiError, formatDateTime, generateIdempotencyKey } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';
import CountdownTimer from '../components/CountdownTimer';
import StatusBadge from '../components/StatusBadge';

export default function HoldConfirmationPage() {
  const { id } = useParams();

  const [hold, setHold] = useState(null);
  const [booking, setBooking] = useState(null);
  const [idempotencyKey] = useState(() => {
    const storageKey = `eventease_idem_hold_${id}`;
    const existing = sessionStorage.getItem(storageKey);
    if (existing) return existing;
    const generated = generateIdempotencyKey();
    sessionStorage.setItem(storageKey, generated);
    return generated;
  });

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const loadHold = async () => {
    setError('');
    try {
      const data = await holdService.getHold(id);
      setHold(data);
    } catch (err) {
      setError(extractApiError(err, 'Could not load hold details.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHold();
  }, [id]);

  const handleConfirm = async () => {
    setError('');
    setSubmitting(true);
    try {
      const confirmed = await bookingService.confirmHold(id, idempotencyKey);
      setBooking(confirmed);
      setHold((prev) => (prev ? { ...prev, status: 'CONFIRMED' } : prev));
      setSuccessMsg('Your booking is confirmed!');
    } catch (err) {
      setError(extractApiError(err, 'Could not confirm hold.'));
      await loadHold();
    } finally {
      setSubmitting(false);
    }
  };

  const handleCancelHold = async () => {
    setError('');
    setSubmitting(true);
    try {
      const cancelled = await holdService.cancelHold(id);
      setHold(cancelled);
      setSuccessMsg('Hold cancelled and seats released.');
    } catch (err) {
      setError(extractApiError(err, 'Could not cancel hold.'));
      await loadHold();
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading hold details..." />;
  if (!hold) return <AlertBanner type="error" message={error || 'Hold not found'} />;

  if (booking) {
    return (
      <div className="mx-auto max-w-2xl space-y-6">
        <div className="rounded-3xl border border-emerald-200 bg-white p-8 shadow-sm">
          <div className="flex items-center gap-3 text-emerald-700">
            <CheckCircle2 className="h-8 w-8" />
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider">Booking Confirmed</p>
              <h1 className="text-2xl font-bold text-slate-900">Booking Reference #{booking.id}</h1>
            </div>
          </div>

          <div className="mt-6 grid gap-4 rounded-2xl bg-slate-50 p-5 sm:grid-cols-2">
            <div>
              <p className="text-xs text-slate-500">Event</p>
              <p className="font-semibold text-slate-900">{booking.eventName}</p>
            </div>
            <div>
              <p className="text-xs text-slate-500">Status</p>
              <div className="mt-1">
                <StatusBadge status={booking.status} />
              </div>
            </div>
            <div>
              <p className="text-xs text-slate-500">Venue</p>
              <p className="font-medium text-slate-800">{booking.eventVenue}</p>
            </div>
            <div>
              <p className="text-xs text-slate-500">Event Date</p>
              <p className="font-medium text-slate-800">{formatDateTime(booking.eventDate)}</p>
            </div>
            <div>
              <p className="text-xs text-slate-500">Seats Booked</p>
              <p className="font-semibold text-slate-900">{booking.quantity} seat(s)</p>
            </div>
            <div>
              <p className="text-xs text-slate-500">Booked At</p>
              <p className="font-medium text-slate-800">{formatDateTime(booking.createdAt)}</p>
            </div>
          </div>

          <p className="mt-4 text-xs text-slate-500">
            Idempotency Key: <code className="rounded bg-slate-100 px-1.5 py-0.5">{booking.idempotencyKey}</code>
          </p>

          <div className="mt-8 flex flex-wrap gap-3">
            <Link
              to="/my-bookings"
              className="rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-700"
            >
              View My Bookings
            </Link>
            <Link
              to="/events"
              className="rounded-xl border border-slate-200 px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              Browse More Events
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const isActive = hold.status === 'ACTIVE';

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <Link
        to={`/events/${hold.eventId}`}
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-brand-600"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Event
      </Link>

      <AlertBanner type="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner type="success" message={successMsg} onDismiss={() => setSuccessMsg('')} />

      <div className="rounded-3xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-100 pb-6">
          <div>
            <div className="flex items-center gap-2.5">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Hold #{hold.id}
              </span>
              <StatusBadge status={hold.status} />
            </div>
            <h1 className="mt-2 text-2xl font-bold text-slate-900">{hold.eventName}</h1>
            <div className="mt-2 flex flex-wrap gap-4 text-sm text-slate-600">
              <span className="inline-flex items-center gap-1.5">
                <Calendar className="h-4 w-4 text-brand-600" />
                {formatDateTime(hold.eventDate)}
              </span>
              <span className="inline-flex items-center gap-1.5">
                <MapPin className="h-4 w-4 text-brand-600" />
                {hold.eventVenue}
              </span>
            </div>
          </div>

          {isActive && <CountdownTimer expiresAt={hold.expiresAt} />}
        </div>

        <div className="mt-6 grid gap-4 rounded-2xl bg-slate-50 p-5 sm:grid-cols-3">
          <div>
            <p className="text-xs text-slate-500">Held Quantity</p>
            <p className="mt-1 text-xl font-bold text-slate-900">{hold.quantity} seat(s)</p>
          </div>
          <div>
            <p className="text-xs text-slate-500">Created At</p>
            <p className="mt-1 text-sm font-medium text-slate-800">{formatDateTime(hold.createdAt)}</p>
          </div>
          <div>
            <p className="text-xs text-slate-500">Server Expiry</p>
            <p className="mt-1 text-sm font-medium text-slate-800">{formatDateTime(hold.expiresAt)}</p>
          </div>
        </div>

        <div className="mt-4 flex items-center gap-2 text-xs text-slate-500">
          <ShieldCheck className="h-4 w-4 text-brand-600" />
          <span>Protected by idempotency key: {idempotencyKey}</span>
        </div>

        {isActive ? (
          <div className="mt-8 flex flex-wrap gap-3">
            <button
              type="button"
              disabled={submitting}
              onClick={handleConfirm}
              className="rounded-xl bg-brand-600 px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:opacity-60"
            >
              {submitting ? 'Confirming...' : 'Confirm Booking'}
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={handleCancelHold}
              className="rounded-xl border border-rose-200 bg-rose-50 px-6 py-2.5 text-sm font-semibold text-rose-700 transition hover:bg-rose-100 disabled:opacity-60"
            >
              Cancel Hold
            </button>
          </div>
        ) : (
          <div className="mt-8 flex flex-wrap gap-3">
            <Link
              to={`/events/${hold.eventId}`}
              className="rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-700"
            >
              Return to Event
            </Link>
            <Link
              to="/my-bookings"
              className="rounded-xl border border-slate-200 px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              View My Bookings
            </Link>
          </div>
        )}
      </div>
    </div>
  );
}
