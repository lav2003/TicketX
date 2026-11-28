import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useCity } from '../context/CityContext'
import AuthModal from './AuthModal'

export default function Navbar() {
  const { user, logout } = useAuth()
  const { cities, selectedCity, selectCity } = useCity()
  const [showAuth,   setShowAuth]   = useState(false)
  const [authMode,   setAuthMode]   = useState('login')
  const [cityOpen,   setCityOpen]   = useState(false)
  const navigate = useNavigate()

  const openLogin    = () => { setAuthMode('login');    setShowAuth(true) }
  const openRegister = () => { setAuthMode('register'); setShowAuth(true) }

  return (
    <>
      <nav className="sticky top-0 z-40 bg-gray-950/95 backdrop-blur border-b border-gray-800">
        <div className="max-w-7xl mx-auto px-4 h-16 flex items-center justify-between gap-4">

          {/* Logo */}
          <Link to="/" className="flex items-center gap-2 shrink-0">
            <span className="text-2xl">🎟️</span>
            <span className="font-extrabold text-lg tracking-tight text-white">
              Ticket<span className="text-brand-500">X</span>
            </span>
          </Link>

          {/* City selector */}
          <div className="relative">
            <button
              onClick={() => setCityOpen(o => !o)}
              className="flex items-center gap-1 text-sm text-gray-300 hover:text-white bg-gray-800 hover:bg-gray-700 px-3 py-1.5 rounded-lg transition-colors"
            >
              📍 {selectedCity ? selectedCity.name : 'Select City'}
              <span className="ml-1 text-xs">▾</span>
            </button>
            {cityOpen && (
              <div className="absolute left-0 mt-2 w-48 bg-gray-800 border border-gray-700 rounded-xl shadow-xl overflow-hidden z-50">
                {cities.map(c => (
                  <button
                    key={c.id}
                    onClick={() => { selectCity(c); setCityOpen(false) }}
                    className={`w-full text-left px-4 py-2.5 text-sm hover:bg-gray-700 transition-colors
                      ${selectedCity?.id === c.id ? 'text-brand-400 font-semibold' : 'text-gray-200'}`}
                  >
                    {c.name}
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Nav links */}
          <div className="hidden sm:flex items-center gap-5 flex-1">
            <Link to="/movies" className="text-sm text-gray-300 hover:text-white transition-colors">Movies</Link>
            <Link to="/ai"     className="text-sm text-gray-300 hover:text-white transition-colors flex items-center gap-1">
              <span>🤖</span> AI Picks
            </Link>
          </div>

          {/* Auth area */}
          <div className="flex items-center gap-2 shrink-0">
            {user ? (
              <>
                <Link to="/bookings" className="text-sm text-gray-300 hover:text-white transition-colors hidden sm:block">
                  My Bookings
                </Link>
                {user.role === 'ADMIN' && (
                  <Link to="/admin" className="text-sm bg-brand-900/60 text-brand-300 hover:text-brand-200 px-2 py-1 rounded transition-colors hidden sm:block">
                    Admin
                  </Link>
                )}
                <div className="flex items-center gap-2 bg-gray-800 rounded-lg px-3 py-1.5">
                  <span className="text-sm font-medium text-gray-100">{user.name.split(' ')[0]}</span>
                </div>
                <button
                  onClick={() => { logout(); navigate('/') }}
                  className="text-sm text-gray-400 hover:text-white transition-colors"
                >
                  Logout
                </button>
              </>
            ) : (
              <>
                <button onClick={openLogin}    className="text-sm text-gray-300 hover:text-white transition-colors">Login</button>
                <button onClick={openRegister} className="btn-primary text-sm py-1.5 px-4">Sign Up</button>
              </>
            )}
          </div>
        </div>
      </nav>

      {showAuth && (
        <AuthModal
          mode={authMode}
          onModeChange={setAuthMode}
          onClose={() => setShowAuth(false)}
        />
      )}
    </>
  )
}
