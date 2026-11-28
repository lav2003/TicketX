
import { useEffect, useMemo, useState } from 'react'
import { useCity } from '../context/CityContext'
import { getMovies } from '../api/catalog'
import MovieCard from '../components/MovieCard'

const GENRES = [
  'All',
  'Action',
  'Adventure',
  'Comedy',
  'Drama',
  'Fantasy',
  'Horror',
  'Romance',
  'Thriller',
  'Sci-Fi',
  'Animation',
  'Crime',
  'Mystery',
]

const LANGUAGES = [
  'All',
  'Hindi',
  'Telugu',
  'Tamil',
  'English',
]

export default function MoviesPage() {
  const { selectedCity } = useCity()

  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  const [genre, setGenre] = useState('All')
  const [lang, setLang] = useState('All')
  const [search, setSearch] = useState('')

  useEffect(() => {
    let cancelled = false

    const fetchMovies = async () => {
      setLoading(true)
      setError(false)

      const params = {}

      if (selectedCity) {
        params.cityId = selectedCity.id
      }

      if (genre !== 'All') {
        params.genre = genre
      }

      if (lang !== 'All') {
        params.language = lang
      }

      try {
        const data = await getMovies(params)

        if (!cancelled) {
          setMovies(Array.isArray(data) ? data : [])
        }
      } catch (err) {
        console.error('Failed to load movies:', err)

        if (!cancelled) {
          setMovies([])
          setError(true)
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    fetchMovies()

    return () => {
      cancelled = true
    }
  }, [selectedCity, genre, lang])

  const filteredMovies = useMemo(() => {
    const query = search.trim().toLowerCase()

    if (!query) {
      return movies
    }

    return movies.filter(movie =>
      movie.title?.toLowerCase().includes(query) ||
      movie.genre?.toLowerCase().includes(query) ||
      movie.language?.toLowerCase().includes(query)
    )
  }, [movies, search])

  const clearFilters = () => {
    setGenre('All')
    setLang('All')
    setSearch('')
  }

  const activeFilters =
    genre !== 'All' || lang !== 'All' || search.trim() !== ''

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">

      {/* Page heading */}
      <div className="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-3 mb-8">
        <div>
          <p className="text-brand-400 text-sm font-semibold uppercase tracking-wider mb-2">
            Explore and discover
          </p>

          <h1 className="text-3xl font-bold text-white">
            Movies {selectedCity ? `in ${selectedCity.name}` : ''}
          </h1>

          <p className="text-gray-400 mt-2">
            Find your next favourite movie on TicketX.
          </p>
        </div>

        {!loading && (
          <p className="text-sm text-gray-400">
            {filteredMovies.length} movies found
          </p>
        )}
      </div>

      {/* Search */}
      <div className="card p-4 mb-6">
        <label className="block text-sm font-medium text-gray-300 mb-2">
          Search movies
        </label>

        <div className="flex flex-col sm:flex-row gap-3">
          <input
            type="text"
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by movie title, genre or language..."
            className="input w-full"
          />

          {activeFilters && (
            <button
              type="button"
              onClick={clearFilters}
              className="px-4 py-2 rounded-lg bg-gray-700 text-white hover:bg-gray-600 transition-colors whitespace-nowrap"
            >
              Clear filters
            </button>
          )}
        </div>
      </div>

      {/* Genre filters */}
      <div className="mb-6">
        <h2 className="text-sm font-semibold text-gray-300 mb-3">
          Browse by genre
        </h2>

        <div className="flex flex-wrap gap-2">
          {GENRES.map(item => (
            <button
              key={item}
              type="button"
              onClick={() => setGenre(item)}
              className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                genre === item
                  ? 'bg-brand-600 text-white'
                  : 'bg-gray-800 text-gray-300 hover:bg-gray-700'
              }`}
            >
              {item}
            </button>
          ))}
        </div>
      </div>

      {/* Language filters */}
      <div className="mb-8">
        <h2 className="text-sm font-semibold text-gray-300 mb-3">
          Browse by language
        </h2>

        <div className="flex flex-wrap gap-2">
          {LANGUAGES.map(item => (
            <button
              key={item}
              type="button"
              onClick={() => setLang(item)}
              className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                lang === item
                  ? 'bg-indigo-700 text-white'
                  : 'bg-gray-800 text-gray-300 hover:bg-gray-700'
              }`}
            >
              {item}
            </button>
          ))}
        </div>
      </div>

      {/* Movie catalogue */}
      {loading ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {Array.from({ length: 10 }).map((_, index) => (
            <div
              key={index}
              className="card animate-pulse h-72 bg-gray-800"
            />
          ))}
        </div>
      ) : error ? (
        <div className="text-center py-20">
          <div className="text-5xl mb-4">⚠️</div>

          <h2 className="text-xl font-semibold text-white mb-2">
            Unable to load movies
          </h2>

          <p className="text-gray-400 mb-5">
            Please check your connection and try again.
          </p>

          <button
            type="button"
            onClick={() => setGenre(current => current)}
            className="px-5 py-2 rounded-lg bg-brand-600 text-white hover:bg-brand-500"
          >
            Try again
          </button>
        </div>
      ) : filteredMovies.length === 0 ? (
        <div className="text-center py-24 text-gray-400">
          <div className="text-6xl mb-4">🎬</div>

          <h2 className="text-xl font-semibold text-white mb-2">
            No movies found
          </h2>

          <p className="mb-5">
            Try another search or change your filters.
          </p>

          <button
            type="button"
            onClick={clearFilters}
            className="px-5 py-2 rounded-lg bg-brand-600 text-white hover:bg-brand-500"
          >
            Reset filters
          </button>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
            {filteredMovies.map(movie => (
              <MovieCard
                key={movie.id}
                movie={movie}
              />
            ))}
          </div>
        </>
      )}

    </div>
  )
}
