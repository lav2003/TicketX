
import { useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { getRecommendations } from '../api/ai'
import { useCity } from '../context/CityContext'

const MOODS = [
  { label: '🔥 Action', value: 'action' },
  { label: '😂 Comedy', value: 'comedy' },
  { label: '💕 Romance', value: 'romance' },
  { label: '😱 Horror', value: 'horror' },
  { label: '🔍 Thriller', value: 'thriller' },
  { label: '🚀 Sci-Fi', value: 'sci-fi' },
  { label: '🧙 Fantasy', value: 'fantasy' },
  { label: '🎭 Drama', value: 'drama' },
  { label: '🎨 Animation', value: 'animation' },
]

const LANGS = ['Any', 'Hindi', 'Telugu', 'Tamil', 'English']

export default function AiRecommendPage() {
  const { selectedCity } = useCity()

  const [mood, setMood] = useState('')
  const [lang, setLang] = useState('Any')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)

  const handleSearch = async () => {
    if (!mood) {
      toast.error('Please select your mood first!')
      return
    }

    setLoading(true)
    setResult(null)

    try {
      const data = await getRecommendations(
        mood,
        lang === 'Any' ? undefined : lang,
        selectedCity?.id
      )

      setResult(data)
    } catch (error) {
      console.error('Recommendation error:', error)
      toast.error('Could not get recommendations. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">

      {/* Header */}
      <div className="text-center mb-10">
        <div className="text-6xl mb-4">🤖</div>

        <h1 className="text-3xl sm:text-4xl font-extrabold mb-3">
          TicketX <span className="text-brand-500">AI</span> Picks
        </h1>

        <p className="text-gray-400">
          Tell us your mood. We'll find movies you'll love.
        </p>

        <p className="text-xs text-gray-500 mt-2">
          Personalized picks powered by TicketX smart recommendations.
        </p>
      </div>

      {/* Mood selection */}
      <div className="mb-8">
        <h2 className="text-sm text-gray-300 mb-4 font-semibold">
          What are you in the mood for?
        </h2>

        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
          {MOODS.map(item => (
            <button
              key={item.value}
              type="button"
              onClick={() => {
                setMood(item.value)
                setResult(null)
              }}
              aria-pressed={mood === item.value}
              className={`p-4 rounded-xl border text-sm font-semibold transition-all ${
                mood === item.value
                  ? 'bg-brand-700 border-brand-400 text-white scale-[1.02]'
                  : 'bg-gray-900 border-gray-700 text-gray-300 hover:border-gray-500 hover:bg-gray-800'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {/* Language selection */}
      <div className="mb-8">
        <h2 className="text-sm text-gray-300 mb-4 font-semibold">
          Preferred movie language
        </h2>

        <div className="flex flex-wrap gap-2">
          {LANGS.map(language => (
            <button
              key={language}
              type="button"
              onClick={() => {
                setLang(language)
                setResult(null)
              }}
              aria-pressed={lang === language}
              className={`px-4 py-2 rounded-full text-sm font-medium transition-colors ${
                lang === language
                  ? 'bg-indigo-700 text-white'
                  : 'bg-gray-800 text-gray-400 hover:bg-gray-700'
              }`}
            >
              {language}
            </button>
          ))}
        </div>
      </div>

      {/* Selected preferences */}
      {mood && (
        <div className="mb-5 text-sm text-gray-400">
          Selected mood:{' '}
          <span className="text-brand-300 font-semibold">
            {MOODS.find(item => item.value === mood)?.label}
          </span>
          {' · '}
          Language:{' '}
          <span className="text-white">{lang}</span>
        </div>
      )}

      {/* Recommendation button */}
      <button
        type="button"
        onClick={handleSearch}
        disabled={loading || !mood}
        className="btn-primary w-full py-3 text-base disabled:opacity-50 disabled:cursor-not-allowed"
      >
        {loading
          ? '🤖 Finding your movies...'
          : '✨ Get My Recommendations'}
      </button>

      {/* Results */}
      {result && (
        <div className="mt-10">

          <div className="flex items-center justify-between flex-wrap gap-3 mb-5">
            <h2 className="text-xl font-bold text-white">
              Your Movie Recommendations
            </h2>

            <span className="text-xs bg-indigo-900/50 text-indigo-300 px-3 py-1.5 rounded-full">
              ⚡ TicketX Smart Picks
            </span>
          </div>

          <p className="text-gray-300 mb-6">
            {result.summary}
          </p>

          {result.recommendations?.length > 0 ? (
            <div className="space-y-4">
              {result.recommendations.map((rec, index) => (
                <div
                  key={rec.id}
                  className="card p-5 flex gap-4 items-start hover:border-gray-600 transition-colors"
                >
                  {/* Ranking */}
                  <div className="text-3xl font-black text-gray-600 w-8 shrink-0">
                    {index + 1}
                  </div>

                  {/* Movie information */}
                  <div className="flex-1 min-w-0">

                    <h3 className="font-bold text-lg text-white">
                      {rec.title}
                    </h3>

                    <div className="flex flex-wrap gap-2 mt-2 text-sm text-gray-400">
                      {rec.genre && <span>{rec.genre}</span>}

                      {rec.genre && rec.language && <span>·</span>}

                      {rec.language && <span>{rec.language}</span>}
                    </div>

                    {rec.reason && (
                      <p className="text-sm text-brand-300 mt-3">
                        💡 {rec.reason}
                      </p>
                    )}

                    <Link
                      to={`/movies/${rec.id}`}
                      className="inline-block mt-4 text-sm text-brand-400 hover:text-brand-300 font-semibold"
                    >
                      View Movie Details →
                    </Link>

                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="text-center py-12 card">
              <div className="text-5xl mb-4">🎬</div>

              <h3 className="text-lg font-bold text-white mb-2">
                No matching movies found
              </h3>

              <p className="text-gray-400 text-sm">
                Try selecting another mood or language.
              </p>
            </div>
          )}

        </div>
      )}
    </div>
  )
}
