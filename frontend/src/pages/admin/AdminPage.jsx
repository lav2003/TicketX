import { useState } from 'react'
import { useAuth } from '../../context/AuthContext'
import { Navigate } from 'react-router-dom'
import AdminMovieForm from './AdminMovieForm'
import AdminVenueForm from './AdminVenueForm'
import AdminShowForm from './AdminShowForm'
import AdminCityForm from './AdminCityForm'

const TABS = [
  { key: 'movie',  label: '🎬 Add Movie'  },
  { key: 'city',   label: '🏙️ Add City'   },
  { key: 'venue',  label: '🏟️ Add Venue'  },
  { key: 'show',   label: '📅 Add Show'   },
]

export default function AdminPage() {
  const { user } = useAuth()
  const [tab, setTab] = useState('movie')

  if (!user || user.role !== 'ADMIN') return <Navigate to="/" replace />

  return (
    <div className="max-w-3xl mx-auto px-4 py-8">
      <div className="flex items-center gap-3 mb-8">
        <span className="text-3xl">🛠️</span>
        <div>
          <h1 className="text-2xl font-bold">Admin Dashboard</h1>
          <p className="text-sm text-gray-400">Manage movies, venues and shows</p>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex gap-2 flex-wrap mb-6">
        {TABS.map(t => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors
              ${tab === t.key ? 'bg-brand-600 text-white' : 'bg-gray-800 text-gray-300 hover:bg-gray-700'}`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Form panel */}
      <div className="card p-6">
        {tab === 'movie' && <AdminMovieForm />}
        {tab === 'city'  && <AdminCityForm  />}
        {tab === 'venue' && <AdminVenueForm />}
        {tab === 'show'  && <AdminShowForm  />}
      </div>
    </div>
  )
}
