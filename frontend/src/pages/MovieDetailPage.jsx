
import { useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { getMovie } from '../api/catalog'

export default function MovieDetailPage() {
  const { id } = useParams()

  const [movie, setMovie] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [posterError, setPosterError] = useState(false)

  useEffect(() => {
    let cancelled = false

    setLoading(true)
    setError(null)
    setMovie(null)
    setPosterError(false)

    getMovie(id)
      .then(data => {
        if (!cancelled) {
          setMovie(data)
        }
      })
      .catch(err => {
        console.error('Failed to load movie:', err)

        if (!cancelled) {
          setError('Movie not found or unable to load movie details.')
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false)
        }
      })

    return () => {
      cancelled = true
    }
  }, [id])

  if (loading) {
    return (
      <div className="max-w-5xl mx-auto px-4 py-12 animate-pulse">
        <div className="h-5 bg-gray-800 rounded w-32 mb-8" />

        <div className="flex flex-col sm:flex-row gap-8">
          <div className="w-full sm:w-64 h-80 bg-gray-800 rounded-xl" />

          <div className="flex-1 space-y-4">
            <div className="h-9 bg-gray-800 rounded w-3/4" />
            <div className="h-5 bg-gray-800 rounded w-1/2" />
            <div className="h-24 bg-gray-800 rounded" />
          </div>
        </div>
      </div>
    )
  }

  if (error || !movie) {
    return (
      <div className="text-center py-24 text-gray-400">
        <div className="text-5xl mb-4">❌</div>

        <h2 className="text-xl font-bold text-white mb-2">
          Unable to load movie
        </h2>

        <p>{error || 'Movie not found.'}</p>

        <Link
          to="/movies"
          className="text-brand-400 hover:underline mt-4 inline-block"
        >
          ← Back to movies
        </Link>
      </div>
    )
  }

  const formattedDate = movie.releaseDate
    ? new Date(`${movie.releaseDate}T00:00:00`).toLocaleDateString('en-IN', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      })
    : null

  return (
    <div className="max-w-5xl mx-auto px-4 py-10">

      {/* Back navigation */}
      <Link
        to="/movies"
        className="text-sm text-gray-400 hover:text-white mb-8 inline-flex items-center gap-2"
      >
        ← All Movies
      </Link>

      {/* Movie details */}
      <div className="flex flex-col sm:flex-row gap-8 mt-5">

        {/* Movie poster */}
        <div className="w-full sm:w-64 shrink-0">
          <div className="aspect-[2/3] overflow-hidden rounded-2xl bg-gradient-to-br from-gray-800 to-gray-950 flex items-center justify-center shadow-xl">

            {movie.posterUrl && !posterError ? (
              <img
                src={movie.posterUrl}
                alt={`${movie.title} poster`}
                className="w-full h-full object-cover"
                onError={() => setPosterError(true)}
              />
            ) : (
              <div className="flex flex-col items-center justify-center text-gray-500">
                <span className="text-7xl mb-3">🎬</span>
                <span className="text-sm">Poster unavailable</span>
              </div>
            )}

          </div>
        </div>

        {/* Movie information */}
        <div className="flex-1 min-w-0">

          {/* Title and rating */}
          <div className="flex items-start gap-3 flex-wrap">
            <h1 className="text-3xl sm:text-4xl font-extrabold text-white">
              {movie.title}
            </h1>

            {movie.rating && (
              <span className="bg-gray-700 text-gray-200 text-xs font-bold px-3 py-1.5 rounded-lg mt-2">
                {movie.rating}
              </span>
            )}
          </div>

          {/* Movie metadata */}
          <div className="flex flex-wrap gap-3 mt-5 text-sm text-gray-400">

            {movie.genre && (
              <span className="bg-gray-800 px-3 py-2 rounded-lg">
                🎭 {movie.genre}
              </span>
            )}

            {movie.language && (
              <span className="bg-gray-800 px-3 py-2 rounded-lg">
                🗣️ {movie.language}
              </span>
            )}

            {movie.durationMinutes && (
              <span className="bg-gray-800 px-3 py-2 rounded-lg">
                ⏱️ {movie.durationMinutes} min
              </span>
            )}

            {formattedDate && (
              <span className="bg-gray-800 px-3 py-2 rounded-lg">
                📅 {formattedDate}
              </span>
            )}

          </div>

          {/* Movie score */}
          {movie.avgScore != null && movie.avgScore > 0 && (
            <div className="flex items-center gap-3 mt-6">
              <div className="flex items-center gap-2 bg-green-900/40 text-green-400 px-4 py-2 rounded-xl">
                <span className="text-xl font-bold">
                  {Number(movie.avgScore).toFixed(1)}
                </span>
                <span className="text-yellow-400">★</span>
              </div>

              <span className="text-sm text-gray-400">
                TicketX Score
              </span>
            </div>
          )}

          {/* Movie description */}
          <div className="mt-8">
            <h2 className="text-lg font-bold text-white mb-3">
              About the movie
            </h2>

            <p className="text-gray-400 leading-7">
              {movie.description || 'Movie description is currently unavailable.'}
            </p>
          </div>

          {/* Booking action */}
          <div className="mt-8">
            <Link
              to={`/movies/${id}/shows`}
              className="btn-primary inline-flex items-center justify-center gap-2 px-6 py-3"
            >
              🎟️ View Showtimes
            </Link>

            <p className="text-xs text-gray-500 mt-3">
              Showtimes and ticket availability depend on your selected city.
            </p>
          </div>

        </div>
      </div>
    </div>
  )
}
