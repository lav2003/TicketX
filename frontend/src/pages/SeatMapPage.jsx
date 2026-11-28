import { useEffect, useState, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { getSeatMap } from '../api/catalog'
import { lockSeats, confirmBooking } from '../api/booking'
import SeatMap from '../components/SeatMap'
import { useSeatUpdates } from '../hooks/useSeatUpdates'
import { useAuth } from '../context/AuthContext'
import AuthModal from '../components/AuthModal'

export default function SeatMapPage() {
  const { showId } = useParams()
  const navigate   = useNavigate()
  const { user } = useAuth()

  const [showAuth, setShowAuth] = useState(false)
  const [authMode, setAuthMode] = useState('login')
  const [seatData,  setSeatData]  = useState(null)
  const [loading,   setLoading]   = useState(true)
  const [loadError, setLoadError] = useState('')
  const [selected,  setSelected]  = useState(new Set())
  const [locking,   setLocking]   = useState(false)

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    setSeatData(null)
    setSelected(new Set())
    getSeatMap(showId)
      .then(data => { if (active) setSeatData(data) })
      .catch(err => {
        if (!active) return
        const message = err.response?.data?.message || 'Could not load seats. Please try again.'
        setLoadError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [showId])

  // ── Real-time seat updates ────────────────────────────────────────────────
  const handleSeatUpdate = useCallback(({ seatId, status }) => {
    setSeatData(prev => {
      if (!prev) return prev
      return {
        ...prev,
        seats: prev.seats.map(s =>
          s.id === seatId ? { ...s, status } : s
        ),
      }
    })
    // If a selected seat just got locked/booked by someone else, deselect it
    if (status !== 'AVAILABLE') {
      setSelected(prev => {
        if (!prev.has(seatId)) return prev
        const next = new Set(prev)
        next.delete(seatId)
        toast.error('A seat you selected was just taken — it has been deselected.')
        return next
      })
    }
  }, [])

  useSeatUpdates(showId ? Number(showId) : null, handleSeatUpdate)
  // ─────────────────────────────────────────────────────────────────────────

  const toggleSeat = (seat) => {
    // Don't allow selecting a non-available seat
    if (seat.status && seat.status !== 'AVAILABLE') return
    setSelected(prev => {
      const next = new Set(prev)
      if (next.has(seat.id)) next.delete(seat.id)
      else next.add(seat.id)
      return next
    })
  }

  const totalAmount = seatData
    ? seatData.seats.filter(s => selected.has(s.id)).reduce((sum, s) => sum + s.price, 0)
    : 0

  const reserveSelectedSeats = async () => {
    if (selected.size === 0) { toast.error('Select at least one seat'); return }
    setLocking(true)
    try {
      const lockResp = await lockSeats(Number(showId), Array.from(selected))
      const booking = await confirmBooking(lockResp.lockToken)
      toast.success('Seats reserved! Proceeding to payment…')
      navigate('/payment', { state: { booking, lockResp } })
    } catch (err) {
      const status = err.response?.status
      if (status === 409) toast.error('Some seats were just booked by someone else. Please re-select.')
      else if (status === 410) toast.error('Seat lock expired. Please select seats again.')
      else toast.error(err.response?.data?.message || 'Could not reserve seats')
    } finally {
      setLocking(false)
    }
  }

  const handleProceed = async () => {
    if (selected.size === 0) { toast.error('Select at least one seat'); return }
    if (!user) {
      toast('Please log in or create an account to reserve your selected seats.')
      setAuthMode('login')
      setShowAuth(true)
      return
    }
    await reserveSelectedSeats()
  }

  if (loading) return (
    <div className="flex items-center justify-center min-h-[60vh]">
      <div className="animate-spin rounded-full h-10 w-10 border-t-2 border-brand-500" />
    </div>
  )

  if (!seatData) return (
    <div className="max-w-xl mx-auto px-4 py-24 text-center">
      <p className="text-gray-400 mb-4">{loadError || 'Could not load seat map.'}</p>
      <button className="btn-secondary" onClick={() => window.location.reload()}>Retry</button>
    </div>
  )

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <div className="mb-6">
        <div className="flex items-center gap-3">
          <h1 className="text-2xl font-bold">{seatData.movieTitle}</h1>
          {/* Live indicator */}
          <span className="flex items-center gap-1 text-xs text-green-400 bg-green-400/10 px-2 py-0.5 rounded-full">
            <span className="w-1.5 h-1.5 rounded-full bg-green-400 animate-pulse" />
            Live
          </span>
        </div>
        <p className="text-sm text-gray-400 mt-1">
          {seatData.venueName} · {new Date(seatData.showTime).toLocaleString('en-IN', {
            weekday: 'short', day: 'numeric', month: 'short',
            hour: '2-digit', minute: '2-digit', hour12: true
          })}
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Seat map */}
        <div className="lg:col-span-2 card p-6">
          <SeatMap
            seats={seatData.seats}
            selected={selected}
            onToggle={toggleSeat}
            maxSelect={6}
          />
        </div>

        {/* Summary panel */}
        <div className="space-y-4">
          <div className="card p-5">
            <h2 className="font-bold text-lg mb-4">Your Selection</h2>

            {selected.size === 0 ? (
              <p className="text-sm text-gray-500">No seats selected</p>
            ) : (
              <div className="space-y-2">
                {seatData.seats.filter(s => selected.has(s.id)).map(s => (
                  <div key={s.id} className="flex items-center justify-between text-sm">
                    <span className="font-medium">{s.seatLabel}</span>
                    <span className="text-gray-400">₹{s.price}</span>
                  </div>
                ))}
                <div className="border-t border-gray-700 pt-2 mt-2 flex items-center justify-between font-bold">
                  <span>Total</span>
                  <span className="text-brand-400 text-lg">₹{totalAmount}</span>
                </div>
              </div>
            )}

            <button
              onClick={handleProceed}
              disabled={selected.size === 0 || locking}
              className="btn-primary w-full mt-5"
            >
              {locking ? 'Reserving…' : `Proceed to Pay${selected.size > 0 ? ` · ₹${totalAmount}` : ''}`}
            </button>
            <p className="text-xs text-gray-500 text-center mt-2">
              {user ? 'Seats held for 10 minutes after reservation' : 'Log in is required only when you reserve seats'}
            </p>
          </div>

          {/* Category legend */}
          <div className="card p-4 space-y-2">
            <p className="text-xs font-semibold text-gray-400 uppercase tracking-wider mb-2">Categories</p>
            {[
              { cat: 'SILVER',   label: 'Silver',   mult: '1×' },
              { cat: 'GOLD',     label: 'Gold',     mult: '1.5×' },
              { cat: 'RECLINER', label: 'Recliner', mult: '2×' },
            ].map(({ cat, label, mult }) => (
              <div key={cat} className="flex items-center justify-between text-sm">
                <span className={`badge-${cat.toLowerCase()}`}>{label}</span>
                <span className="text-gray-400">{mult} price</span>
              </div>
            ))}
            {/* Status legend */}
            <div className="border-t border-gray-700 pt-2 mt-2 space-y-1">
              <p className="text-xs font-semibold text-gray-400 uppercase tracking-wider mb-1">Status</p>
              {[
                { color: 'bg-gray-600', label: 'Available' },
                { color: 'bg-yellow-500', label: 'Locked by someone' },
                { color: 'bg-red-700',    label: 'Booked' },
                { color: 'bg-brand-500',  label: 'Your selection' },
              ].map(({ color, label }) => (
                <div key={label} className="flex items-center gap-2 text-xs text-gray-400">
                  <span className={`w-3 h-3 rounded-sm ${color}`} />
                  {label}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
      {showAuth && (
        <AuthModal
          mode={authMode}
          onModeChange={setAuthMode}
          onSuccess={reserveSelectedSeats}
          onClose={() => setShowAuth(false)}
        />
      )}
    </div>
  )
}
