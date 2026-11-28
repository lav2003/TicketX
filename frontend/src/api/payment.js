import api from './client'

export const initiatePayment = (bookingId)                            => api.post('/payments/initiate', { bookingId }).then(r => r.data)
export const verifyPayment   = (razorpayOrderId, razorpayPaymentId, razorpaySignature) =>
  api.post('/payments/verify', { razorpayOrderId, razorpayPaymentId, razorpaySignature }).then(r => r.data)
export const getPaymentStatus = (bookingId)                           => api.get(`/payments/status/${bookingId}`).then(r => r.data)
