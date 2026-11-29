import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, MapPin, RefreshCw, Users } from 'lucide-react';
import { eventService } from '../services/eventService';
import { holdService } from '../services/holdService';
import { useAuth } from '../hooks/useAuth';
import { extractApiError, formatDateTime } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';

export default function EventDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const [event, setEvent] = useState(null);
  const [availability, setAvailability] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [holding, setHolding] = useState(false);
  const [error, setError] = useState('');

  const fetchDetails = async () => {
    setError('');
    try {
      const [ev, avail] = await Promise.all([
        eventService.getEvent(id),
        eventService.getAvailability(id),
      ]);
      setEvent(ev);
      setAvailability(avail);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load event details.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDetails();
  }, [id]);

  const handleHoldSeats = async (e) => {
    e.preventDefault();
    setError('');
    setHolding(true);
    try {
      const hold = await holdService.createHold(id, Number(quantity));
      navigate(`/holds/${hold.id}`);
    } catch (err) {
      setError(extractApiError(err, 'Unable to hold seats. Please refresh availability.'));
      await fetchDetails();
    } finally {
      setHolding(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading event details..." />;
  if (!event) return <AlertBanner type="error" message={error || 'Event not found'} />;

  const available = availability?.availableSeats ?? event.availableSeats;
  const maxSelectable = Math.max(1, Math.min(available, 20));

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <Link
        to="/events"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-brand-600"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Events
      </Link>

      <AlertBanner type="error" message={error} onDismiss={() => setError('')} />

      <div className="rounded-3xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-col justify-between gap-4 border-b border-slate-100 pb-6 sm:flex-row sm:items-start">
          <div>
            <h1 className="text-3xl font-bold text-slate-900">{event.name}</h1>
            <div className="mt-3 flex flex-wrap gap-4 text-sm text-slate-600">
              <span className="inline-flex items-center gap-1.5">
                <Calendar className="h-4 w-4 text-brand-600" />
                {formatDateTime(event.eventDate)}
              </span>
              <span className="inline-flex items-center gap-1.5">
                <MapPin className="h-4 w-4 text-brand-600" />
                {event.venue}
              </span>
              <span className="inline-flex items-center gap-1.5">
                <Users className="h-4 w-4 text-brand-600" />
                Organiser: {event.organiserName}
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={fetchDetails}
            className="inline-flex items-center gap-1.5 self-start rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh Live Count
          </button>
        </div>

        <p className="mt-6 whitespace-pre-line text-sm leading-relaxed text-slate-700">{event.description}</p>

        <div className="mt-8 grid gap-4 sm:grid-cols-4">
          <div className="rounded-2xl bg-slate-50 p-4">
            <p className="text-xs font-semibold uppercase text-slate-500">Total Capacity</p>
            <p className="mt-1 text-2xl font-bold text-slate-900">{availability?.totalCapacity ?? event.capacity}</p>
          </div>
          <div className="rounded-2xl bg-brand-50 p-4">
            <p className="text-xs font-semibold uppercase text-brand-700">Available Seats</p>
            <p className="mt-1 text-2xl font-bold text-brand-700">{available}</p>
          </div>
          <div className="rounded-2xl bg-amber-50 p-4">
            <p className="text-xs font-semibold uppercase text-amber-700">Active Holds</p>
            <p className="mt-1 text-2xl font-bold text-amber-800">{availability?.activeHolds ?? event.activeHolds}</p>
          </div>
          <div className="rounded-2xl bg-emerald-50 p-4">
            <p className="text-xs font-semibold uppercase text-emerald-700">Confirmed</p>
            <p className="mt-1 text-2xl font-bold text-emerald-800">
              {availability?.confirmedBookings ?? event.confirmedBookings}
            </p>
          </div>
        </div>

        <div className="mt-8 border-t border-slate-100 pt-6">
          {user?.role === 'ORGANISER' ? (
            <AlertBanner
              type="info"
              message="You are signed in as an Organiser. Switch to an Attendee account to hold and book seats."
            />
          ) : available <= 0 ? (
            <AlertBanner
              type="error"
              message="This event currently has 0 available seats. Expired holds may release seats shortly."
            />
          ) : (
            <form onSubmit={handleHoldSeats} className="flex flex-col gap-4 sm:flex-row sm:items-end">
              <div className="w-full sm:w-48">
                <label htmlFor="quantity" className="block text-sm font-medium text-slate-700">
                  Number of Seats
                </label>
                <input
                  id="quantity"
                  type="number"
                  min={1}
                  max={maxSelectable}
                  value={quantity}
                  onChange={(e) => setQuantity(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm font-semibold focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
                />
              </div>

              <button
                type="submit"
                disabled={holding}
                className="rounded-xl bg-brand-600 px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:opacity-60"
              >
                {holding ? 'Reserving Seats...' : `Hold ${quantity} Seat${Number(quantity) === 1 ? '' : 's'}`}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
