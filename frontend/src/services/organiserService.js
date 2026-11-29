import api from './api';

export const organiserService = {
  async getMyEvents() {
    const { data } = await api.get('/organiser/events');
    return data.data;
  },
  async getEventBookings(eventId) {
    const { data } = await api.get(`/organiser/events/${eventId}/bookings`);
    return data.data;
  },
  async updateEvent(eventId, payload) {
    const { data } = await api.put(`/organiser/events/${eventId}`, payload);
    return data.data;
  },
  async getReconciliation(eventId) {
    const { data } = await api.get(`/reconciliation/events/${eventId}`);
    return data.data;
  },
};
