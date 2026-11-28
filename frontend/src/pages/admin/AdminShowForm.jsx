import { useState, useEffect } from 'react'
import toast from 'react-hot-toast'
import { getMovies, getSeatMap } from '../../api/catalog'
import { useCity } from '../../context/CityContext'
import api from '../../api/client'
import { createShow } from '../../api/admin'

export default function AdminShowForm() {
  const { cities } = useCity()
  const [movies, setMovies] = useState([])
  const [venues, setVenues] = useState([])
  const [form, setForm] = useState({
    movieId: '', venueId: '', showTime: '', basePrice: ''
  })
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    getMovies().then(setMovies).catch(() => {})
  }, [])

  // Load venues when city selected (we re-use catalog endpoint)
  const loadVenuesForCity = async (cityId) => {
    if (!cityId) { setVenues([]); return }
    try {
      const { data } = await api.get('/catalog/cities')
      // We need venues by city — use admin endpoint
      const r = await api.get(`/admin/catalog/venues?cityId=${cityId}`)
      setVenues(r.data || [])
    } catch {
      setVenues([])
    }
  }

  const set = e => {
    const { name, value } = e.target
    setForm(f => ({ ...f, [name]: value }))
    if (name === 'cityId') loadVenuesForCity(value)
  }

  const handleSubmit = async e => {
    e.preventDefault()
    setLoading(true)
    try {
      const show = await createShow(
        Number(form.movieId),
        Number(form.venueId),
        form.showTime,
        form.basePrice
      )
      toast.success(`Show created! ID: ${show.id}`)
      setForm({ movieId: '', venueId: '', showTime: '', basePrice: '' })
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to create show')
    } finally {
      setLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <h2 className="font-bold text-lg mb-2">Add Show</h2>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Movie *</label>
          <select name="movieId" value={form.movieId} onChange={set} required className="input">
            <option value="">Select movie…</option>
            {movies.map(m => <option key={m.id} value={m.id}>{m.title} ({m.language})</option>)}
          </select>
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">City</label>
          <select name="cityId" onChange={set} className="input">
            <option value="">Select city to filter venues…</option>
            {cities.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Venue *</label>
          <select name="venueId" value={form.venueId} onChange={set} required className="input">
            <option value="">Select venue…</option>
            {venues.map(v => <option key={v.id} value={v.id}>{v.name}</option>)}
          </select>
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Show Date &amp; Time *</label>
          <input name="showTime" type="datetime-local" value={form.showTime} onChange={set} required className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Base Price (₹) *</label>
          <input name="basePrice" type="number" step="0.01" value={form.basePrice} onChange={set} required placeholder="150" className="input" />
        </div>
      </div>
      <p className="text-xs text-gray-500">Seats are auto-generated: A–D = Silver (1×), E–H = Gold (1.5×), I–J = Recliner (2×)</p>
      <button type="submit" disabled={loading} className="btn-primary">
        {loading ? 'Creating…' : 'Create Show + Generate Seats'}
      </button>
    </form>
  )
}
