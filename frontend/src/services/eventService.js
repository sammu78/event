import api from './api';

export const eventService = {
  async listEvents() {
    const { data } = await api.get('/events');
    return data.data;
  },
  async getEvent(eventId) {
    const { data } = await api.get(`/events/${eventId}`);
    return data.data;
  },
  async getAvailability(eventId) {
    const { data } = await api.get(`/events/${eventId}/availability`);
    return data.data;
  },
  async createEvent(payload) {
    const { data } = await api.post('/events', payload);
    return data.data;
  },
};
