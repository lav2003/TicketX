import { createContext, useContext, useState, useEffect, useCallback } from 'react'
import api from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user,  setUser]  = useState(null)   // { id, name, email, role }
  const [token, setToken] = useState(() => localStorage.getItem('tx_token'))
  const [loading, setLoading] = useState(true)

  // On mount, verify token still valid
  useEffect(() => {
    if (token) {
      api.get('/auth/me', { headers: { Authorization: `Bearer ${token}` } })
        .then(r => setUser(r.data))
        .catch(() => logout())
        .finally(() => setLoading(false))
    } else {
      setLoading(false)
    }
  }, []) // eslint-disable-line

  // AuthResponse returns profile fields inside `user`; /auth/me returns the
  // profile directly. Accept both shapes so login and registration hydrate the
  // same authenticated user state.
  const applyAuthResponse = useCallback(data => {
    const profile = data.user || data
    localStorage.setItem('tx_token', data.token)
    setToken(data.token)
    setUser({
      id: profile.id,
      name: profile.name,
      email: profile.email,
      role: profile.role,
    })
  }, [])

  const login = useCallback(async (email, password) => {
    const { data } = await api.post('/auth/login', { email: email.trim(), password })
    applyAuthResponse(data)
    return data
  }, [applyAuthResponse])

  const register = useCallback(async (name, email, password, phone) => {
    const { data } = await api.post('/auth/register', {
      name: name.trim(), email: email.trim(), password, phone: phone.trim() || null,
    })
    applyAuthResponse(data)
    return data
  }, [applyAuthResponse])

  const logout = useCallback(() => {
    localStorage.removeItem('tx_token')
    setToken(null)
    setUser(null)
  }, [])

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)
