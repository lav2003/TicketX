import api from './client'

export const getCities  = (config = {}) => api.get('/catalog/cities', config).then(r => r.data)
export const getMovies  = (params = {}, config = {}) => api.get('/catalog/movies', { ...config, params }).then(r => r.data)
export const getMovie   = (id)          => api.get(`/catalog/movies/${id}`).then(r => r.data)
export const getShows   = (movieId, params = {}) =>
  api.get(`/catalog/movies/${movieId}/shows`, { params }).then(r => r.data)
export const getSeatMap = (showId)      => api.get(`/catalog/shows/${showId}/seats`).then(r => r.data)
