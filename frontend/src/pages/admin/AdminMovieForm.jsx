import { useState } from 'react'
import toast from 'react-hot-toast'
import { createMovie } from '../../api/admin'

export default function AdminMovieForm() {
  const [form, setForm] = useState({
    title: '', genre: '', language: '', rating: 'U/A',
    durationMinutes: '', releaseDate: '', avgScore: '0'
  })
  const [loading, setLoading] = useState(false)

  const set = e => setForm(f => ({ ...f, [e.target.name]: e.target.value }))

  const handleSubmit = async e => {
    e.preventDefault()
    setLoading(true)
    try {
      const payload = {
        ...form,
        durationMinutes: Number(form.durationMinutes),
        avgScore: Number(form.avgScore),
      }
      await createMovie(payload)
      toast.success(`Movie "${form.title}" created!`)
      setForm({ title: '', genre: '', language: '', rating: 'U/A', durationMinutes: '', releaseDate: '', avgScore: '0' })
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to create movie')
    } finally {
      setLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <h2 className="font-bold text-lg mb-2">Add Movie</h2>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Title *</label>
          <input name="title" value={form.title} onChange={set} required placeholder="Kalki 2898-AD" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Genre *</label>
          <input name="genre" value={form.genre} onChange={set} required placeholder="Action" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Language *</label>
          <input name="language" value={form.language} onChange={set} required placeholder="Hindi" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Rating *</label>
          <select name="rating" value={form.rating} onChange={set} className="input">
            <option>U</option><option>U/A</option><option>A</option>
          </select>
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Duration (minutes) *</label>
          <input name="durationMinutes" type="number" value={form.durationMinutes} onChange={set} required placeholder="150" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Release Date</label>
          <input name="releaseDate" type="date" value={form.releaseDate} onChange={set} className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Avg Score (0–10)</label>
          <input name="avgScore" type="number" step="0.1" min="0" max="10" value={form.avgScore} onChange={set} className="input" />
        </div>
      </div>

      <button type="submit" disabled={loading} className="btn-primary">
        {loading ? 'Creating…' : 'Create Movie'}
      </button>
    </form>
  )
}
