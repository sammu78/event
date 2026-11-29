import api from './api';

export const bookingService = {
  async confirmHold(holdId, idempotencyKey) {
    const { data } = await api.post(
      `/holds/${holdId}/confirm`,
      {},
      {
        headers: {
          'Idempotency-Key': idempotencyKey,
        },
      }
    );
    return data.data;
  },
  async cancelBooking(bookingId) {
    const { data } = await api.delete(`/bookings/${bookingId}`);
    return data.data;
  },
  async getMyBookings() {
    const { data } = await api.get('/bookings/my');
    return data.data;
  },
};
