import { useState } from 'react'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

export default function AuthModal({ mode, onModeChange, onClose, onSuccess, allowClose = true }) {
  const { login, register } = useAuth()
  const [form, setForm] = useState({ name: '', email: '', password: '', phone: '' })
  const [loading, setLoading] = useState(false)
  const [fieldErrors, setFieldErrors] = useState({})

  const isLogin = mode === 'login'
  const handleChange = e => {
    const { name, value } = e.target
    setForm(current => ({ ...current, [name]: value }))
    setFieldErrors(current => ({ ...current, [name]: '' }))
  }

  const handleSubmit = async e => {
    e.preventDefault()
    setLoading(true)
    setFieldErrors({})
    try {
      if (isLogin) {
        await login(form.email, form.password)
        toast.success('Welcome back!')
      } else {
        await register(form.name, form.email, form.password, form.phone)
        toast.success('Account created!')
      }
      onSuccess?.()
      onClose()
    } catch (err) {
      const data = err.response?.data
      const errors = data?.fieldErrors || {}
      setFieldErrors(errors)
      const firstFieldError = Object.values(errors)[0]
      const message = firstFieldError || data?.message ||
        (err.response?.status === 409
          ? 'This email is already registered. Please log in.'
          : isLogin ? 'Invalid email or password' : 'Could not create account. Please check your details.')
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  const fieldClass = name => `input ${fieldErrors[name] ? 'border-red-500 focus:border-red-500' : ''}`

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4"
      onClick={e => e.target === e.currentTarget && allowClose && onClose()}
    >
      <div className="bg-gray-900 border border-gray-700 rounded-2xl p-8 w-full max-w-sm shadow-2xl max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between mb-6">
          <h2 className="text-xl font-bold">{isLogin ? 'Welcome back' : 'Create account'}</h2>
          {allowClose && <button type="button" onClick={onClose} className="text-gray-400 hover:text-white text-xl leading-none" aria-label="Close">×</button>}
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {!isLogin && (
            <div>
              <label className="text-sm text-gray-400 mb-1 block" htmlFor="auth-name">Full Name</label>
              <input id="auth-name" name="name" value={form.name} onChange={handleChange}
                required maxLength={100} autoComplete="name" placeholder="Ravi Kumar" className={fieldClass('name')} />
              {fieldErrors.name && <p className="text-xs text-red-400 mt-1">{fieldErrors.name}</p>}
            </div>
          )}
          <div>
            <label className="text-sm text-gray-400 mb-1 block" htmlFor="auth-email">Email</label>
            <input id="auth-email" name="email" type="email" value={form.email} onChange={handleChange}
              required maxLength={150} autoComplete="email" placeholder="you@example.com" className={fieldClass('email')} />
            {fieldErrors.email && <p className="text-xs text-red-400 mt-1">{fieldErrors.email}</p>}
          </div>
          <div>
            <label className="text-sm text-gray-400 mb-1 block" htmlFor="auth-password">Password</label>
            <input id="auth-password" name="password" type="password" value={form.password} onChange={handleChange}
              required minLength={isLogin ? undefined : 8} maxLength={72}
              autoComplete={isLogin ? 'current-password' : 'new-password'}
              placeholder="At least 8 characters" className={fieldClass('password')} />
            {!isLogin && <p className="text-xs text-gray-500 mt-1">Use at least 8 characters.</p>}
            {fieldErrors.password && <p className="text-xs text-red-400 mt-1">{fieldErrors.password}</p>}
          </div>
          {!isLogin && (
            <div>
              <label className="text-sm text-gray-400 mb-1 block" htmlFor="auth-phone">Phone (optional)</label>
              <input id="auth-phone" name="phone" type="tel" value={form.phone} onChange={handleChange}
                maxLength={20} autoComplete="tel" placeholder="9876543210" className={fieldClass('phone')} />
              {fieldErrors.phone && <p className="text-xs text-red-400 mt-1">{fieldErrors.phone}</p>}
            </div>
          )}

          <button type="submit" disabled={loading} className="btn-primary w-full mt-2">
            {loading ? 'Please wait…' : (isLogin ? 'Login' : 'Create Account')}
          </button>
        </form>

        <p className="text-center text-sm text-gray-400 mt-4">
          {isLogin ? "Don't have an account? " : 'Already have an account? '}
          <button type="button" onClick={() => { setFieldErrors({}); onModeChange(isLogin ? 'register' : 'login') }}
            className="text-brand-400 hover:text-brand-300 font-medium">
            {isLogin ? 'Sign up' : 'Login'}
          </button>
        </p>
      </div>
    </div>
  )
}
