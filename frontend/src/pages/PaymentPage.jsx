import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { initiatePayment, verifyPayment } from '../api/payment'
import { downloadTicketPdf } from '../api/ticket'
import { useAuth } from '../context/AuthContext'

export default function PaymentPage() {
  const { state }    = useLocation()
  const { user }     = useAuth()
  const navigate     = useNavigate()
  const [paying,  setPaying]  = useState(false)
  const [status,  setStatus]  = useState('idle')  // idle | success | failed

  const booking  = state?.booking
  const lockResp = state?.lockResp

  useEffect(() => {
    if (!booking) navigate('/', { replace: true })
  }, [booking, navigate])

  if (!booking) return null

  const handlePay = async () => {
    if (typeof window.Razorpay !== 'function') {
      toast.error('Razorpay Checkout could not be loaded. Check your internet connection and try again.')
      return
    }
    setPaying(true)
    try {
      // 1. Create Razorpay order on backend
      const order = await initiatePayment(booking.id)

      // 2. Open Razorpay checkout popup
      const options = {
        key:         order.razorpayKeyId,
        amount:      order.amount * 100,   // paise
        currency:    order.currency || 'INR',
        name:        'TicketX AI',
        description: `Booking #${booking.id}`,
        order_id:    order.razorpayOrderId,
        prefill: {
          name:  user?.name  || '',
          email: user?.email || '',
        },
        theme: { color: '#dc2626' },
        handler: async (response) => {
          // 3. Verify payment on backend
          try {
            await verifyPayment(
              response.razorpay_order_id,
              response.razorpay_payment_id,
              response.razorpay_signature
            )
            setStatus('success')
            setPaying(false)
            toast.success('Payment successful! Enjoy the show 🎉')
          } catch {
            setStatus('failed')
            setPaying(false)
            toast.error('Payment verification failed')
          }
        },
        modal: {
          ondismiss: () => { setPaying(false) }
        }
      }

      const rzp = new window.Razorpay(options)
      rzp.on('payment.failed', () => {
        setStatus('failed')
        toast.error('Payment failed')
        setPaying(false)
      })
      rzp.open()
    } catch (err) {
      toast.error(err.response?.data?.message || err.response?.data?.error || err.message || 'Could not initiate payment')
      setPaying(false)
    }
  }

  if (status === 'success') {
    return (
      <div className="max-w-md mx-auto px-4 py-24 text-center">
        <div className="text-6xl mb-6">🎉</div>
        <h1 className="text-2xl font-bold mb-2">Booking Confirmed!</h1>
        <p className="text-gray-400 mb-8">Your tickets are booked. Have a great time!</p>
        <div className="card p-5 text-left mb-6 space-y-2 text-sm">
          <div className="flex justify-between"><span className="text-gray-400">Booking ID</span><span className="font-mono">#{booking.id}</span></div>
          <div className="flex justify-between"><span className="text-gray-400">Seats</span><span>{lockResp?.seatLabels?.join(', ')}</span></div>
          <div className="flex justify-between"><span className="text-gray-400">Amount Paid</span><span className="font-bold text-brand-400">₹{booking.totalAmount}</span></div>
        </div>
        <div className="flex gap-3 justify-center flex-wrap">
          <button onClick={() => navigate('/bookings')} className="btn-primary">View My Bookings</button>
          <button
            onClick={() => downloadTicketPdf(booking.id).catch(() => {})}
            className="btn-secondary flex items-center gap-2"
          >
            📄 Download Ticket
          </button>
        </div>
      </div>
    )
  }

  if (status === 'failed') {
    return (
      <div className="max-w-md mx-auto px-4 py-24 text-center">
        <div className="text-6xl mb-6">❌</div>
        <h1 className="text-2xl font-bold mb-2">Payment Failed</h1>
        <p className="text-gray-400 mb-8">Your booking is still held. You can try paying again.</p>
        <button onClick={() => setStatus('idle')} className="btn-primary">Try Again</button>
      </div>
    )
  }

  return (
    <div className="max-w-md mx-auto px-4 py-16">
      <h1 className="text-2xl font-bold mb-8 text-center">Complete Payment</h1>

      <div className="card p-6 space-y-4">
        {/* Order summary */}
        <div>
          <h2 className="font-semibold text-gray-300 mb-3">Order Summary</h2>
          <div className="space-y-2 text-sm">
            {lockResp?.seatLabels?.map(label => (
              <div key={label} className="flex justify-between text-gray-400">
                <span>Seat {label}</span>
                <span>✓</span>
              </div>
            ))}
          </div>
        </div>

        <div className="border-t border-gray-700 pt-4 flex items-center justify-between">
          <span className="font-semibold">Total Amount</span>
          <span className="text-2xl font-bold text-brand-400">₹{booking.totalAmount}</span>
        </div>

        <p className="text-xs text-gray-500 text-center">
          Secure payment via Razorpay · UPI, Cards, Net Banking accepted
        </p>

        <button
          onClick={handlePay}
          disabled={paying}
          className="btn-primary w-full text-base py-3"
        >
          {paying ? '⏳ Opening Razorpay…' : `Pay ₹${booking.totalAmount}`}
        </button>

        <button
          onClick={() => navigate(-1)}
          className="btn-secondary w-full text-sm"
        >
          ← Change Seats
        </button>
      </div>

      <p className="text-xs text-center text-gray-600 mt-4">
        Seats reserved for {lockResp?.expiresInSeconds
          ? `${Math.round(lockResp.expiresInSeconds / 60)} minutes`
          : '10 minutes'}
      </p>
    </div>
  )
}
