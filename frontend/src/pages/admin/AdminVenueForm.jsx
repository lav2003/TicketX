import { useState } from 'react'
import toast from 'react-hot-toast'
import { useCity } from '../../context/CityContext'
import { createVenue } from '../../api/admin'

export default function AdminVenueForm() {
  const { cities } = useCity()
  const [form, setForm] = useState({ name: '', address: '', cityId: '', totalSeats: '' })
  const [loading, setLoading] = useState(false)

  const set = e => setForm(f => ({ ...f, [e.target.name]: e.target.value }))

  const handleSubmit = async e => {
    e.preventDefault()
    setLoading(true)
    try {
      await createVenue(form.name, form.address, Number(form.cityId), Number(form.totalSeats))
      toast.success(`Venue "${form.name}" created!`)
      setForm({ name: '', address: '', cityId: '', totalSeats: '' })
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to create venue')
    } finally {
      setLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <h2 className="font-bold text-lg mb-2">Add Venue</h2>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Venue Name *</label>
          <input name="name" value={form.name} onChange={set} required placeholder="PVR Juhu" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">City *</label>
          <select name="cityId" value={form.cityId} onChange={set} required className="input">
            <option value="">Select city…</option>
            {cities.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </div>
        <div className="sm:col-span-2">
          <label className="text-sm text-gray-400 mb-1 block">Address *</label>
          <input name="address" value={form.address} onChange={set} required placeholder="Juhu, Mumbai" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">Total Seats *</label>
          <input name="totalSeats" type="number" value={form.totalSeats} onChange={set} required placeholder="200" className="input" />
        </div>
      </div>
      <button type="submit" disabled={loading} className="btn-primary">
        {loading ? 'Creating…' : 'Create Venue'}
      </button>
    </form>
  )
}
