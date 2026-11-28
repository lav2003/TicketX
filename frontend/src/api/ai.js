import api from './client'

export const getRecommendations = (mood, language, cityId) =>
  api.get('/ai/recommend', { params: { mood, language, cityId } }).then(r => r.data)
