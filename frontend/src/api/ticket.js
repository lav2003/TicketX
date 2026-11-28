import api from './client'

/**
 * Downloads the PDF ticket for a booking.
 * Uses a hidden <a> trick so the browser saves the file.
 */
export const downloadTicketPdf = async (bookingId) => {
  const response = await api.get(`/tickets/${bookingId}`, { responseType: 'blob' })
  const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }))
  const a   = document.createElement('a')
  a.href     = url
  a.download = `ticketx-booking-${bookingId}.pdf`
  a.click()
  window.URL.revokeObjectURL(url)
}

export const downloadQrPng = async (bookingId) => {
  const response = await api.get(`/tickets/${bookingId}/qr`, { responseType: 'blob' })
  const url = window.URL.createObjectURL(new Blob([response.data], { type: 'image/png' }))
  const a   = document.createElement('a')
  a.href     = url
  a.download = `ticketx-qr-${bookingId}.png`
  a.click()
  window.URL.revokeObjectURL(url)
}
