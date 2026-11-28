/**
 * SeatMap component
 * Renders a grid of seats grouped by category (SILVER / GOLD / RECLINER).
 * Props:
 *   seats      – array of SeatInfo from API (each has { id, seatLabel, category, price, status })
 *   selected   – Set of seat IDs currently selected
 *   onToggle   – (seat) => void called when user clicks a seat
 *   maxSelect  – max seats per booking (default 6)
 *
 * status values fed by real-time WebSocket:
 *   "AVAILABLE" → clickable
 *   "LOCKED"    → yellow, not selectable (someone is in checkout)
 *   "BOOKED"    → dark red, not selectable
 */

const CAT_LABEL = { SILVER: 'Silver', GOLD: 'Gold', RECLINER: 'Recliner' }
const CAT_ORDER = ['SILVER', 'GOLD', 'RECLINER']

const CAT_STYLES = {
  SILVER:   { base: 'bg-gray-600 hover:bg-gray-500',     sel: 'bg-brand-500 ring-2 ring-brand-300' },
  GOLD:     { base: 'bg-yellow-700 hover:bg-yellow-600', sel: 'bg-brand-500 ring-2 ring-brand-300' },
  RECLINER: { base: 'bg-purple-700 hover:bg-purple-600', sel: 'bg-brand-500 ring-2 ring-brand-300' },
}

function seatColor(seat, isSelected) {
  if (isSelected)              return CAT_STYLES[seat.category]?.sel ?? 'bg-brand-500'
  if (seat.status === 'BOOKED')  return 'bg-red-900 cursor-not-allowed border border-red-800'
  if (seat.status === 'LOCKED')  return 'bg-yellow-500/50 cursor-not-allowed border border-yellow-500'
  return CAT_STYLES[seat.category]?.base ?? 'bg-gray-600 hover:bg-gray-500'
}

export default function SeatMap({ seats = [], selected, onToggle, maxSelect = 6 }) {
  const grouped = {}
  for (const s of seats) {
    if (!grouped[s.category]) grouped[s.category] = []
    grouped[s.category].push(s)
  }

  const rows = (seatList) => {
    const map = {}
    for (const s of seatList) {
      const row = s.seatLabel.match(/^[A-Z]+/)?.[0] || '?'
      if (!map[row]) map[row] = []
      map[row].push(s)
    }
    return map
  }

  return (
    <div className="space-y-8">
      {/* Screen indicator */}
      <div className="text-center">
        <div className="inline-block px-16 py-1.5 bg-gray-700 rounded-full text-xs text-gray-400 tracking-widest">
          SCREEN THIS WAY
        </div>
        <div className="h-1 w-48 mx-auto mt-1 bg-gradient-to-r from-transparent via-gray-500 to-transparent rounded" />
      </div>

      {/* Legend */}
      <div className="flex flex-wrap justify-center gap-4 text-xs">
        <span className="flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-gray-600 inline-block" /> Available
        </span>
        <span className="flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-brand-500 inline-block" /> Selected
        </span>
        <span className="flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-yellow-500/50 border border-yellow-500 inline-block" /> Locked
        </span>
        <span className="flex items-center gap-1.5">
          <span className="w-4 h-4 rounded bg-red-900 border border-red-800 inline-block" /> Booked
        </span>
      </div>

      {CAT_ORDER.filter(c => grouped[c]).map(cat => (
        <div key={cat}>
          <div className="flex items-center gap-3 mb-3">
            <span className={`badge-${cat.toLowerCase()}`}>{CAT_LABEL[cat]}</span>
            <span className="text-xs text-gray-400">
              {seats.filter(s => s.category === cat && s.status === 'AVAILABLE').length} available
            </span>
          </div>

          {Object.entries(rows(grouped[cat])).sort(([a], [b]) => a.localeCompare(b)).map(([row, rowSeats]) => (
            <div key={row} className="flex items-center gap-2 mb-1.5">
              <span className="text-xs text-gray-500 w-4 text-right">{row}</span>
              <div className="flex gap-1 flex-wrap">
                {rowSeats.sort((a, b) => a.seatLabel.localeCompare(b.seatLabel)).map(seat => {
                  const unavailable = seat.status === 'BOOKED' || seat.status === 'LOCKED'
                  const isSelected  = selected.has(seat.id)

                  return (
                    <button
                      key={seat.id}
                      disabled={unavailable}
                      onClick={() => {
                        if (unavailable) return
                        if (!isSelected && selected.size >= maxSelect) return
                        onToggle(seat)
                      }}
                      title={`${seat.seatLabel} · ₹${seat.price}${seat.status === 'LOCKED' ? ' · Being selected by someone' : seat.status === 'BOOKED' ? ' · Booked' : ''}`}
                      className={`
                        w-8 h-8 rounded text-xs font-bold transition-all
                        ${seatColor(seat, isSelected)}
                        ${unavailable ? '' : 'text-gray-100 cursor-pointer'}
                      `}
                    >
                      {seat.seatLabel.replace(/^[A-Z]+/, '')}
                    </button>
                  )
                })}
              </div>
            </div>
          ))}
        </div>
      ))}
    </div>
  )
}
