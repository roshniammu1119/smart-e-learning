import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  ArrowRight,
  HelpCircle,
  Lightbulb,
  Loader2,
  Sparkles,
} from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth } from '@/hooks'
import { quizService } from '@/services'
import type { QuizQuestion } from '@/types'
import { extractErrorMessage } from '@/utils'

export function QuizPage() {
  const { courseId = 'c1' } = useParams()
  const { session } = useAuth()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [questions, setQuestions] = useState<QuizQuestion[]>([])
  const [currentIndex, setCurrentIndex] = useState(0)
  const [selectedAnswers, setSelectedAnswers] = useState<Record<string, string>>({})
  const [showHint, setShowHint] = useState(false)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const loadQuiz = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const res = await quizService.getQuiz(courseId)
      setQuestions(res.questions)
      setCurrentIndex(0)
      setSelectedAnswers({})
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load quiz questions.'))
    } finally {
      setLoading(false)
    }
  }, [courseId])

  useEffect(() => {
    let active = true
    quizService
      .getQuiz(courseId)
      .then((res) => {
        if (!active) return
        setQuestions(res.questions)
        setCurrentIndex(0)
        setSelectedAnswers({})
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load quiz questions.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [courseId])

  if (loading) return <DashboardSkeleton />
  if (error) {
    return (
      <ErrorStateCard
        title="Could not load quiz"
        message={error}
        onRetry={() => void loadQuiz()}
      />
    )
  }

  if (!questions.length) {
    return (
      <EmptyStateCard
        title="No quiz questions available"
        description="This course does not have quiz questions configured yet."
        action={
          <Link
            to={`/courses/${courseId}`}
            className="inline-flex rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
          >
            Back to Course
          </Link>
        }
      />
    )
  }

  const currentQuestion = questions[currentIndex]
  const selectedOption = selectedAnswers[currentQuestion.id] ?? ''
  const isLast = currentIndex === questions.length - 1
  const allAnswered = questions.every((q) => Boolean(selectedAnswers[q.id]))
  const progressPct = Math.round(((currentIndex + 1) / questions.length) * 100)

  const handleSelectOption = (optionId: string) => {
    setSelectedAnswers((prev) => ({
      ...prev,
      [currentQuestion.id]: optionId,
    }))
  }

  const handleSubmitQuiz = async () => {
    if (userId <= 0 || !allAnswered) return
    setSubmitting(true)
    setError(null)
    try {
      const answers = questions.map((q) => ({
        question_id: q.id,
        selected_option: selectedAnswers[q.id],
      }))
      const result = await quizService.submitQuiz({
        user_id: userId,
        course_id: courseId,
        answers,
      })
      navigate(`/courses/${courseId}/quiz/results`, {
        replace: true,
        state: {
          result,
          answers,
          questions,
        },
      })
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not submit quiz.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center justify-between">
        <Link
          to={`/courses/${courseId}`}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back to Course</span>
        </Link>
        <span className="text-xs font-semibold text-slate-500">No time limit</span>
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8">
        <div className="flex items-center justify-between text-xs font-bold">
          <span className="text-[#2563EB] uppercase">
            Question {currentIndex + 1} of {questions.length}
          </span>
          <span className="text-slate-500">{progressPct}%</span>
        </div>

        <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-100">
          <div
            style={{ width: `${progressPct}%` }}
            className="h-full rounded-full bg-[#2563EB] transition-all"
          />
        </div>

        {/* Question Step Pills */}
        <div className="mt-4 flex flex-wrap gap-1.5">
          {questions.map((q, idx) => {
            const answered = Boolean(selectedAnswers[q.id])
            const active = idx === currentIndex
            return (
              <button
                key={q.id}
                type="button"
                onClick={() => {
                  setCurrentIndex(idx)
                  setShowHint(false)
                }}
                className={`h-7 min-w-[28px] rounded-lg px-2 text-xs font-bold transition ${
                  active
                    ? 'bg-[#2563EB] text-white'
                    : answered
                      ? 'bg-emerald-100 text-emerald-700'
                      : 'bg-slate-100 text-slate-600'
                }`}
              >
                {idx + 1}
              </button>
            )
          })}
        </div>

        <h1 className="mt-6 text-xl font-bold text-[#0F172A]">
          {currentQuestion.question_text}
        </h1>
        <p className="mt-1 text-xs text-slate-500">{currentQuestion.question_subtitle}</p>

        {/* Options or Fill-in-the-Blank */}
        {currentQuestion.options.length > 0 ? (
          <div className="mt-5 space-y-3">
            {currentQuestion.options.map((opt) => {
              const isSelected = selectedOption === opt.id
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => handleSelectOption(opt.id)}
                  className={`flex w-full items-center gap-3.5 rounded-2xl border p-4 text-left transition ${
                    isSelected
                      ? 'border-[#2563EB] bg-blue-50/70'
                      : 'border-slate-200 bg-white hover:bg-slate-50'
                  }`}
                >
                  <span
                    className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
                      isSelected
                        ? 'bg-[#2563EB] text-white'
                        : 'bg-slate-100 text-slate-700'
                    }`}
                  >
                    {opt.label}
                  </span>
                  <span className="flex-1 text-sm font-medium text-[#0F172A]">{opt.text}</span>
                </button>
              )
            })}
          </div>
        ) : (
          <div className="mt-5">
            <label htmlFor="quiz-blank-input" className="mb-1.5 block text-xs font-bold text-slate-600">
              Your Answer:
            </label>
            <input
              id="quiz-blank-input"
              type="text"
              value={selectedOption}
              onChange={(e) => handleSelectOption(e.target.value)}
              placeholder="Type the exact answer..."
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:bg-white"
            />
          </div>
        )}

        {/* Hint */}
        {currentQuestion.hint_text && (
          <div className="mt-5">
            <button
              type="button"
              onClick={() => setShowHint((prev) => !prev)}
              className="inline-flex items-center gap-1.5 text-xs font-bold text-[#7C3AED] hover:underline"
            >
              {showHint ? <Lightbulb className="h-3.5 w-3.5" /> : <HelpCircle className="h-3.5 w-3.5" />}
              <span>{showHint ? 'Hide Hint' : 'Need a hint?'}</span>
            </button>
            {showHint && (
              <div className="mt-2 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3 text-xs text-violet-900">
                <Sparkles className="mr-1.5 inline h-3.5 w-3.5 text-[#7C3AED]" />
                {currentQuestion.hint_text}
              </div>
            )}
          </div>
        )}

        {/* Navigation / Submit */}
        <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-5">
          <button
            type="button"
            disabled={currentIndex === 0}
            onClick={() => {
              setCurrentIndex((prev) => Math.max(0, prev - 1))
              setShowHint(false)
            }}
            className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
          >
            Previous
          </button>

          {!isLast ? (
            <button
              type="button"
              disabled={!selectedOption}
              onClick={() => {
                setCurrentIndex((prev) => Math.min(questions.length - 1, prev + 1))
                setShowHint(false)
              }}
              className="inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700 disabled:opacity-50"
            >
              <span>Next Question</span>
              <ArrowRight className="h-4 w-4" />
            </button>
          ) : (
            <button
              type="button"
              disabled={!allAnswered || submitting}
              onClick={() => void handleSubmitQuiz()}
              className="inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-6 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700 disabled:opacity-50"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              <span>{submitting ? 'Grading Quiz...' : 'Submit Answers'}</span>
            </button>
          )}
        </div>
      </section>
    </div>
  )
}
