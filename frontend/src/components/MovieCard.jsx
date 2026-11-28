
import { Link } from 'react-router-dom'
import { useState } from 'react'

const GENRE_COLORS = {
  Action: 'bg-red-900/70 text-red-200',
  Adventure: 'bg-orange-900/70 text-orange-200',
  Drama: 'bg-blue-900/70 text-blue-200',
  Fantasy: 'bg-purple-900/70 text-purple-200',
  Comedy: 'bg-yellow-900/70 text-yellow-200',
  Thriller: 'bg-orange-900/70 text-orange-200',
  Horror: 'bg-gray-950/80 text-red-300',
  Romance: 'bg-pink-900/70 text-pink-200',
  'Sci-Fi': 'bg-cyan-900/70 text-cyan-200',
  'Science Fiction': 'bg-cyan-900/70 text-cyan-200',
  Animation: 'bg-indigo-900/70 text-indigo-200',
  Crime: 'bg-slate-900/70 text-slate-200',
  Mystery: 'bg-violet-900/70 text-violet-200',
}

export default function MovieCard({ movie }) {
  const [posterError, setPosterError] = useState(false)

  const genreColor =
    GENRE_COLORS[movie.genre] || 'bg-gray-800/90 text-gray-200'

  const score = Number(movie.avgScore)

  return (
    <Link
      to={`/movies/${movie.id}`}
      className="card group overflow-hidden hover:border-gray-600 transition-all duration-300 hover:-translate-y-1 hover:shadow-xl"
    >
      {/* Movie poster */}
      <div className="relative h-64 bg-gradient-to-br from-gray-800 to-gray-950 overflow-hidden">

        {movie.posterUrl && !posterError ? (
          <img
            src={movie.posterUrl}
            alt={`${movie.title} poster`}
            loading="lazy"
            className="absolute inset-0 w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
            onError={() => setPosterError(true)}
          />
        ) : (
          <div className="absolute inset-0 flex flex-col items-center justify-center text-gray-500">
            <span className="text-6xl opacity-40">🎬</span>
            <span className="text-xs mt-2">Poster unavailable</span>
          </div>
        )}

        {/* Poster gradient */}
        <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-transparent to-black/10 pointer-events-none" />

        {/* Genre */}
        {movie.genre && (
          <span
            className={`absolute bottom-3 left-3 z-10 text-xs font-semibold px-3 py-1.5 rounded-lg backdrop-blur-sm ${genreColor}`}
          >
            {movie.genre}
          </span>
        )}

        {/* Age rating */}
        {movie.rating && (
          <span className="absolute top-3 right-3 z-10 bg-black/70 text-white text-xs font-bold px-2 py-1 rounded-md">
            {movie.rating}
          </span>
        )}
      </div>

      {/* Movie information */}
      <div className="p-4">

        <h3 className="font-bold text-gray-100 group-hover:text-white truncate text-base">
          {movie.title}
        </h3>

        {/* Language and duration */}
        <div className="flex items-center gap-2 mt-2 text-xs text-gray-400 flex-wrap">
          {movie.language && <span>{movie.language}</span>}

          {movie.language && movie.durationMinutes && <span>·</span>}

          {movie.durationMinutes && (
            <span>{movie.durationMinutes} min</span>
          )}
        </div>

        {/* Score */}
        {Number.isFinite(score) && score > 0 && (
          <div className="flex items-center gap-1.5 mt-3">
            <span className="text-yellow-400 text-sm">★</span>

            <span className="text-sm font-semibold text-gray-200">
              {score.toFixed(1)}
            </span>

            <span className="text-xs text-gray-500">
              TicketX Score
            </span>
          </div>
        )}

        {/* View details */}
        <div className="mt-4 pt-3 border-t border-gray-800 flex items-center justify-between">
          <span className="text-xs text-gray-400">
            Explore movie
          </span>

          <span className="text-brand-400 text-sm group-hover:translate-x-1 transition-transform">
            →
          </span>
        </div>

      </div>
    </Link>
  )
}
