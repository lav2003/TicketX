import api from './client'

export const lockSeats      = (showId, seatIds)  => api.post('/bookings/lock',    { showId, seatIds }).then(r => r.data)
export const confirmBooking = (lockToken)         => api.post('/bookings/confirm', { lockToken }).then(r => r.data)
export const getBookings    = ()                  => api.get('/bookings').then(r => r.data)
export const getBooking     = (id)                => api.get(`/bookings/${id}`).then(r => r.data)
export const cancelBooking  = (id)                => api.post(`/bookings/${id}/cancel`).then(r => r.data)
