import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1',
  timeout: 12000,
  headers: { 'Content-Type': 'application/json' },
})

// Attach the current JWT to API requests. Public catalogue and seat-map
// endpoints continue to work without a token.
api.interceptors.request.use(config => {
  const token = localStorage.getItem('tx_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  else if (config.headers?.Authorization) delete config.headers.Authorization
  return config
})

// Never force a full-page navigation from a generic API interceptor. A 401
// belongs to the calling screen (or AuthContext's /auth/me session check),
// and must not turn public routes such as /shows/:showId/seats into `/`.
api.interceptors.response.use(
  response => response,
  error => Promise.reject(error)
)

export default api
