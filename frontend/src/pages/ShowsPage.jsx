import { useEffect, useState } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { getMovie, getShows } from '../api/catalog'
import { useCity } from '../context/CityContext'

function formatTime(dt) {
  return new Date(dt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true })
}
function formatDate(dt) {
  return new Date(dt).toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short' })
}

export default function ShowsPage() {
  const { id: movieId } = useParams()
  const { selectedCity } = useCity()
  const navigate         = useNavigate()

  const [movie,   setMovie]   = useState(null)
  const [shows,   setShows]   = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    setShows([])
    getMovie(movieId).then(data => { if (active) setMovie(data) }).catch(() => {})

    if (!selectedCity?.id) {
      setError('Please select a city from the navigation bar to see available shows.')
      setLoading(false)
      return () => { active = false }
    }

    getShows(movieId, { cityId: selectedCity.id })
      .then(data => { if (active) setShows(Array.isArray(data) ? data : []) })
      .catch(err => {
        if (!active) return
        setShows([])
        setError(err.response?.data?.message || 'Could not load showtimes. Please try again.')
      })
      .finally(() => { if (active) setLoading(false) })

    return () => { active = false }
  }, [movieId, selectedCity?.id, reloadKey])

  // Group shows by date
  const grouped = {}
  for (const s of shows) {
    const day = formatDate(s.showTime)
    if (!grouped[day]) grouped[day] = []
    grouped[day].push(s)
  }

  const handleSelectShow = (show) => {
    navigate(`/shows/${show.id}/seats`)
  }

  return (
    <div className="max-w-4xl mx-auto px-4 py-8">
      <Link to={`/movies/${movieId}`} className="text-sm text-gray-400 hover:text-white mb-4 inline-flex items-center gap-1">
        ← {movie?.title || 'Back'}
      </Link>

      <h1 className="text-2xl font-bold mt-4 mb-2">
        Select a Show {selectedCity ? `in ${selectedCity.name}` : ''}
      </h1>

      {loading ? (
        <div className="space-y-4 mt-6">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="card p-4 animate-pulse h-24 bg-gray-800" />
          ))}
        </div>
      ) : error ? (
        <div role="alert" className="card p-6 mt-6 text-center">
          <p className="text-gray-300">{error}</p>
          <button onClick={() => setReloadKey(key => key + 1)} className="btn-primary mt-4">Try again</button>
        </div>
      ) : Object.keys(grouped).length === 0 ? (
        <div className="text-center py-24 text-gray-500">
          <div className="text-5xl mb-4">📅</div>
          <p>No upcoming shows {selectedCity ? `in ${selectedCity.name}` : ''}</p>
          <p className="text-sm mt-1">Try selecting a different city or check back later</p>
          <button onClick={() => setReloadKey(key => key + 1)} className="mt-4 text-brand-400 hover:text-brand-300">Refresh showtimes</button>
        </div>
      ) : (
        <div className="space-y-8 mt-6">
          {Object.entries(grouped).map(([date, dayShows]) => (
            <div key={date}>
              <h2 className="text-sm font-semibold text-gray-400 uppercase tracking-wider mb-3">{date}</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {dayShows.map(show => {
                  const full = show.availableSeats === 0
                  return (
                    <button
                      key={show.id}
                      disabled={full || show.status === 'CANCELLED'}
                      onClick={() => handleSelectShow(show)}
                      className={`card p-4 text-left transition-all
                        ${full || show.status === 'CANCELLED'
                          ? 'opacity-50 cursor-not-allowed'
                          : 'hover:border-brand-700 hover:bg-gray-800 cursor-pointer'}`}
                    >
                      <div className="flex items-center justify-between">
                        <span className="text-lg font-bold">{formatTime(show.showTime)}</span>
                        {full ? (
                          <span className="text-xs bg-red-900/50 text-red-400 px-2 py-0.5 rounded">HOUSEFUL</span>
                        ) : show.status === 'CANCELLED' ? (
                          <span className="text-xs bg-gray-700 text-gray-400 px-2 py-0.5 rounded">CANCELLED</span>
                        ) : (
                          <span className="text-xs bg-green-900/40 text-green-400 px-2 py-0.5 rounded">
                            {show.availableSeats} seats
                          </span>
                        )}
                      </div>
                      <div className="text-sm text-gray-400 mt-1">{show.venueName}</div>
                      <div className="text-xs text-gray-500 mt-0.5">From ₹{show.basePrice}</div>
                    </button>
                  )
                })}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
