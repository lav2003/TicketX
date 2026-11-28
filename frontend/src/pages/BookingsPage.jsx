import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { getBookings, cancelBooking } from '../api/booking'
import { downloadTicketPdf } from '../api/ticket'

const STATUS_STYLES = {
  PENDING:   'bg-yellow-900/40 text-yellow-400',
  CONFIRMED: 'bg-blue-900/40 text-blue-400',
  PAID:      'bg-green-900/40 text-green-400',
  CANCELLED: 'bg-gray-800 text-gray-500',
}

function fmt(dt) {
  return new Date(dt).toLocaleString('en-IN', {
    weekday: 'short', day: 'numeric', month: 'short',
    hour: '2-digit', minute: '2-digit', hour12: true,
  })
}

export default function BookingsPage() {
  const [bookings,    setBookings]    = useState([])
  const [loading,     setLoading]     = useState(true)
  const [cancelling,  setCancelling]  = useState(null)
  const [downloading, setDownloading] = useState(null)

  const load = () => {
    setLoading(true)
    getBookings()
      .then(setBookings)
      .catch(() => toast.error('Could not load bookings'))
      .finally(() => setLoading(false))
  }

  useEffect(load, [])

  const handleCancel = async (id) => {
    if (!confirm('Cancel this booking?')) return
    setCancelling(id)
    try {
      await cancelBooking(id)
      toast.success('Booking cancelled')
      load()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Could not cancel')
    } finally {
      setCancelling(null)
    }
  }

  const handleDownload = async (id) => {
    setDownloading(id)
    try {
      await downloadTicketPdf(id)
      toast.success('Ticket downloaded!')
    } catch {
      toast.error('Could not download ticket')
    } finally {
      setDownloading(null)
    }
  }

  if (loading) return (
    <div className="max-w-3xl mx-auto px-4 py-8 space-y-4">
      {Array.from({ length: 3 }).map((_, i) => (
        <div key={i} className="card animate-pulse h-32 bg-gray-800" />
      ))}
    </div>
  )

  return (
    <div className="max-w-3xl mx-auto px-4 py-8">
      <h1 className="text-2xl font-bold mb-6">My Bookings</h1>

      {bookings.length === 0 ? (
        <div className="text-center py-24 text-gray-500">
          <div className="text-5xl mb-4">🎟️</div>
          <p>No bookings yet.</p>
          <Link to="/movies" className="text-brand-400 hover:underline mt-2 inline-block">Browse movies →</Link>
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map(b => (
            <div key={b.id} className="card p-5">
              <div className="flex items-start justify-between gap-4">
                <div>
                  <h2 className="font-bold text-lg">{b.movieTitle || `Booking #${b.id}`}</h2>
                  {b.showTime && (
                    <p className="text-sm text-gray-400 mt-0.5">{fmt(b.showTime)}</p>
                  )}
                  {b.venueName && (
                    <p className="text-xs text-gray-500 mt-0.5">{b.venueName}</p>
                  )}
                </div>
                <span className={`text-xs font-bold px-2 py-1 rounded shrink-0 ${STATUS_STYLES[b.status] || 'bg-gray-700 text-gray-300'}`}>
                  {b.status}
                </span>
              </div>

              <div className="flex flex-wrap items-center gap-3 mt-4">
                <div className="flex gap-1 flex-wrap">
                  {b.seatLabels?.map(s => (
                    <span key={s} className="text-xs bg-gray-800 text-gray-300 px-2 py-0.5 rounded font-mono">{s}</span>
                  ))}
                </div>
                <span className="text-brand-400 font-bold ml-auto">₹{b.totalAmount}</span>
              </div>

              <div className="flex flex-wrap gap-4 mt-4 items-center">
                {/* Download ticket — only for PAID bookings */}
                {b.status === 'PAID' && (
                  <button
                    onClick={() => handleDownload(b.id)}
                    disabled={downloading === b.id}
                    className="flex items-center gap-1.5 text-sm text-green-400 hover:text-green-300 font-medium transition-colors disabled:opacity-50"
                  >
                    {downloading === b.id ? '⏳ Generating…' : '📄 Download Ticket'}
                  </button>
                )}

                {/* Pay now — CONFIRMED but not yet paid */}
                {b.status === 'CONFIRMED' && (
                  <Link
                    to="/payment"
                    state={{ booking: b }}
                    className="text-sm text-brand-400 hover:text-brand-300 font-medium"
                  >
                    💳 Complete Payment →
                  </Link>
                )}

                {/* Cancel — only PENDING or CONFIRMED */}
                {(b.status === 'CONFIRMED' || b.status === 'PENDING') && (
                  <button
                    onClick={() => handleCancel(b.id)}
                    disabled={cancelling === b.id}
                    className="text-sm text-red-400 hover:text-red-300 transition-colors disabled:opacity-50"
                  >
                    {cancelling === b.id ? 'Cancelling…' : 'Cancel Booking'}
                  </button>
                )}

                <span className="text-xs text-gray-600 ml-auto">#{b.id}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
