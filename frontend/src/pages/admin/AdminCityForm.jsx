import { useState } from 'react'
import toast from 'react-hot-toast'
import { createCity } from '../../api/admin'

export default function AdminCityForm() {
  const [form, setForm] = useState({ name: '', state: '' })
  const [loading, setLoading] = useState(false)

  const set = e => setForm(f => ({ ...f, [e.target.name]: e.target.value }))

  const handleSubmit = async e => {
    e.preventDefault()
    setLoading(true)
    try {
      await createCity(form.name, form.state)
      toast.success(`City "${form.name}" created!`)
      setForm({ name: '', state: '' })
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to create city')
    } finally {
      setLoading(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <h2 className="font-bold text-lg mb-2">Add City</h2>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label className="text-sm text-gray-400 mb-1 block">City Name *</label>
          <input name="name" value={form.name} onChange={set} required placeholder="Mumbai" className="input" />
        </div>
        <div>
          <label className="text-sm text-gray-400 mb-1 block">State *</label>
          <input name="state" value={form.state} onChange={set} required placeholder="Maharashtra" className="input" />
        </div>
      </div>
      <button type="submit" disabled={loading} className="btn-primary">
        {loading ? 'Creating…' : 'Create City'}
      </button>
    </form>
  )
}
