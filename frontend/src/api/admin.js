import api from './client'

// Cities
export const createCity  = (name, state)                    => api.post('/admin/catalog/cities',  { name, state }).then(r => r.data)

// Venues
export const createVenue = (name, address, cityId, totalSeats) =>
  api.post('/admin/catalog/venues', { name, address, cityId, totalSeats }).then(r => r.data)

// Movies
export const createMovie = (data) => api.post('/admin/catalog/movies', data).then(r => r.data)

// Shows
export const createShow  = (movieId, venueId, showTime, basePrice) =>
  api.post('/admin/catalog/shows', { movieId, venueId, showTime, basePrice }).then(r => r.data)
