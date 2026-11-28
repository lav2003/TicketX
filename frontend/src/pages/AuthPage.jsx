
import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import AuthModal from '../components/AuthModal'

export default function AuthPage() {
  const location = useLocation()
  const navigate = useNavigate()

  const [mode, setMode] = useState(
    location.state?.mode || 'login'
  )

  const handleSuccess = () => {
    const destination = location.state?.from

    navigate(destination?.pathname || '/', {
      replace: true,
      state: destination?.state
    })
  }

  return (
    <main className="min-h-screen flex flex-col items-center justify-center px-4 py-12 bg-gray-950">
      <div className="text-center mb-7">
        <div className="text-4xl mb-3">🎟️</div>

        <h1 className="text-3xl font-extrabold tracking-tight">
          Ticket<span className="text-brand-500">X</span>
        </h1>

        <p className="text-gray-400 mt-2">
          Sign in or create an account to continue
        </p>
      </div>

      <AuthModal
        mode={mode}
        onModeChange={setMode}
        onClose={() => {}}
        onSuccess={handleSuccess}
        allowClose={false}
      />
    </main>
  )
}
