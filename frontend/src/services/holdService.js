import api from './api';

export const holdService = {
  async createHold(eventId, quantity) {
    const { data } = await api.post(`/events/${eventId}/holds`, { quantity });
    return data.data;
  },
  async getHold(holdId) {
    const { data } = await api.get(`/holds/${holdId}`);
    return data.data;
  },
  async cancelHold(holdId) {
    const { data } = await api.delete(`/holds/${holdId}`);
    return data.data;
  },
};
