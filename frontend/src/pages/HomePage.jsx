import { useCallback, useEffect, useMemo, useState } from 'react'
import { useCity } from '../context/CityContext'
import { getMovies } from '../api/catalog'
import MovieCard from '../components/MovieCard'

export default function HomePage() {
  const { cities, selectedCity, selectCity } = useCity()
  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const retry = useCallback(() => setReloadKey(key => key + 1), [])

  useEffect(() => {
    if (!selectedCity?.id) {
      setMovies([])
      setLoading(false)
      return undefined
    }

    const controller = new AbortController()
    setLoading(true)
    setError('')

    getMovies({ cityId: selectedCity.id }, { signal: controller.signal })
      .then(data => {
        if (!Array.isArray(data)) {
          throw new Error('The movies API returned an unexpected response.')
        }
        setMovies(data)
      })
      .catch(err => {
        if (err.code === 'ERR_CANCELED' || err.name === 'CanceledError') return
        setMovies([])
        if (err.code === 'ECONNABORTED') {
          setError('The movies request timed out. Check that the backend is responding, then try again.')
        } else if (!err.response) {
          setError('Cannot reach the TicketX API. Make sure Docker services are running and refresh the page.')
        } else {
          setError(`The movies API returned HTTP ${err.response.status}. Please retry; if it continues, check the backend logs.`)
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })

    return () => controller.abort()
  }, [selectedCity?.id, reloadKey])

  const filteredMovies = useMemo(() => {
    const query = search.trim().toLowerCase()
    if (!query) return movies

    return movies.filter(movie =>
      movie.title?.toLowerCase().includes(query) ||
      movie.genre?.toLowerCase().includes(query) ||
      movie.language?.toLowerCase().includes(query)
    )
  }, [movies, search])

  if (!selectedCity) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-16 text-center">
        <div className="text-6xl mb-6">🎟️</div>
        <h1 className="text-4xl font-extrabold mb-3">
          Book Smarter with <span className="text-brand-500">TicketX</span>
        </h1>
        <p className="text-gray-400 mb-10">Search movies, discover shows and book your seats.</p>

        <div className="max-w-xl mx-auto mb-10 text-left">
          <label htmlFor="home-city-search" className="block text-sm text-gray-300 mb-2">
            Select your city to get started
          </label>
          {cities.length === 0 ? (
            <p className="text-sm text-gray-400">Loading cities…</p>
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              {cities.map(city => (
                <button
                  key={city.id}
                  onClick={() => selectCity(city)}
                  className="card p-4 hover:border-brand-700 hover:bg-gray-800 transition-all text-left group"
                >
                  <div className="text-2xl mb-1">🏙️</div>
                  <div className="font-semibold group-hover:text-brand-400">{city.name}</div>
                  <div className="text-xs text-gray-500">{city.state}</div>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    )
  }

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <section className="mb-8">
        <p className="text-brand-400 text-sm font-semibold uppercase tracking-wider mb-2">
          Welcome to TicketX
        </p>
        <h1 className="text-3xl sm:text-4xl font-extrabold mb-2">
          Find your next <span className="text-brand-500">movie</span>
        </h1>
        <p className="text-gray-400 text-sm">
          Browse the catalogue in {selectedCity.name} and search by title, genre or language.
        </p>
      </section>

      <section className="card p-4 sm:p-5 mb-8" aria-label="Movie search">
        <label htmlFor="home-movie-search" className="block text-sm font-semibold text-gray-200 mb-2">
          Search movies
        </label>
        <div className="flex flex-col sm:flex-row gap-3">
          <div className="relative flex-1">
            <span className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" aria-hidden="true">⌕</span>
            <input
              id="home-movie-search"
              type="search"
              value={search}
              onChange={event => setSearch(event.target.value)}
              placeholder="Search by movie name, genre or language..."
              className="input pl-11"
              autoComplete="off"
            />
          </div>
          {search && (
            <button
              type="button"
              onClick={() => setSearch('')}
              className="btn-secondary whitespace-nowrap"
            >
              Clear search
            </button>
          )}
        </div>
        {!loading && !error && (
          <p className="text-xs text-gray-500 mt-3" aria-live="polite">
            {filteredMovies.length} of {movies.length} movies
          </p>
        )}
      </section>

      <div className="flex items-end justify-between gap-3 mb-5">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold">
            Explore movies in <span className="text-brand-500">{selectedCity.name}</span>
          </h2>
          <p className="text-gray-400 text-sm mt-1">Choose a movie to check available local shows.</p>
        </div>
      </div>

      {loading ? (
        <div aria-label="Loading movies" aria-live="polite" className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {Array.from({ length: 8 }).map((_, index) => (
            <div key={index} className="card animate-pulse">
              <div className="h-56 bg-gray-800" />
              <div className="p-4 space-y-2">
                <div className="h-4 bg-gray-700 rounded w-3/4" />
                <div className="h-3 bg-gray-800 rounded w-1/2" />
              </div>
            </div>
          ))}
        </div>
      ) : error ? (
        <div role="alert" className="card border border-red-800/70 bg-red-950/30 p-6 text-center">
          <div className="text-3xl mb-3">⚠️</div>
          <h2 className="font-semibold text-white mb-2">Unable to load movies</h2>
          <p className="text-sm text-gray-300 mb-4">{error}</p>
          <button onClick={retry} className="btn-primary">Try again</button>
        </div>
      ) : filteredMovies.length === 0 ? (
        <div className="text-center py-20 text-gray-400">
          <div className="text-5xl mb-4">🎬</div>
          <h2 className="text-lg font-semibold text-white mb-2">No movies found</h2>
          <p className="text-sm mb-4">Try a different title, genre or language.</p>
          {search && (
            <button onClick={() => setSearch('')} className="text-brand-400 hover:text-brand-300">
              Clear search
            </button>
          )}
        </div>
      ) : (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {filteredMovies.map(movie => <MovieCard key={movie.id} movie={movie} />)}
        </div>
      )}
    </div>
  )
}
