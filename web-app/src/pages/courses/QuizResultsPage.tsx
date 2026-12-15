import { Link, useLocation, useParams } from 'react-router-dom'
import { Award, CheckCircle2, RotateCcw, Sparkles, XCircle } from 'lucide-react'
import { ROUTE_PATHS } from '@/routes/routePaths'
import type { QuizAnswerSubmission, SubmitQuizResponse } from '@/services'
import type { QuizQuestion } from '@/types'

interface QuizResultsLocationState {
  result?: SubmitQuizResponse
  answers?: QuizAnswerSubmission[]
  questions?: QuizQuestion[]
}

export function QuizResultsPage() {
  const { courseId = 'c1' } = useParams()
  const location = useLocation()
  const state = (location.state as QuizResultsLocationState | null) ?? null

  if (!state?.result) {
    return (
      <div className="mx-auto max-w-xl rounded-2xl border border-slate-200 bg-white p-8 text-center">
        <h1 className="text-xl font-bold text-[#0F172A]">No recent quiz submission</h1>
        <p className="mt-2 text-xs text-slate-500">
          Complete the course quiz to view your graded score and breakdown.
        </p>
        <Link
          to={`/courses/${courseId}/quiz`}
          className="mt-5 inline-flex rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white"
        >
          Start Quiz
        </Link>
      </div>
    )
  }

  const { result, answers = [], questions = [] } = state
  const revisitCount = Math.max(0, result.total_questions - result.correct_answers)

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <section className="rounded-3xl border border-slate-200 bg-white p-8 text-center">
        <div
          className={`mx-auto flex h-28 w-28 flex-col items-center justify-center rounded-full border-4 ${
            result.passed
              ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
              : 'border-amber-200 bg-amber-50 text-amber-700'
          }`}
        >
          <span className="text-3xl font-extrabold">{result.score}%</span>
          <span className="text-[10px] font-bold tracking-wider uppercase">Quiz Score</span>
        </div>

        <h1 className="mt-5 text-2xl font-extrabold text-[#0F172A]">
          {result.passed ? "Great Job! You Passed!" : "Keep Practicing — You'll Get There!"}
        </h1>
        <p className="mt-1 text-sm text-slate-600">{result.message}</p>

        <div className="mt-6 grid gap-3 sm:grid-cols-2">
          <div className="flex items-center gap-3 rounded-2xl border border-emerald-200 bg-emerald-50/70 p-4 text-left">
            <CheckCircle2 className="h-6 w-6 shrink-0 text-emerald-600" />
            <div>
              <div className="text-lg font-bold text-emerald-800">
                {result.correct_answers} correct
              </div>
              <div className="text-xs text-emerald-700">
                Out of {result.total_questions} graded questions
              </div>
            </div>
          </div>

          <div className="flex items-center gap-3 rounded-2xl border border-amber-200 bg-amber-50/70 p-4 text-left">
            <XCircle className="h-6 w-6 shrink-0 text-amber-600" />
            <div>
              <div className="text-lg font-bold text-amber-900">{revisitCount} to revisit</div>
              <div className="text-xs text-amber-800">Passing threshold: 70%</div>
            </div>
          </div>
        </div>

        <div className="mt-6 rounded-2xl border border-violet-200 bg-violet-50/70 p-4 text-left">
          <div className="flex items-center gap-2 text-xs font-bold text-[#7C3AED]">
            <Sparkles className="h-4 w-4" />
            <span>Recommended Next Step</span>
          </div>
          <p className="mt-1 text-xs text-slate-700">
            {result.passed
              ? 'Check your earned badges & completion certificates, or explore your next recommended topic.'
              : 'Review your AI study notes and flashcards, then retake the quiz to boost your mastery.'}
          </p>
        </div>

        <div className="mt-6 flex flex-col gap-3 sm:flex-row">
          <Link
            to={result.passed ? ROUTE_PATHS.ACHIEVEMENTS : `/courses/${courseId}/learn`}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-5 py-3 text-xs font-bold text-white hover:bg-blue-700"
          >
            {result.passed && <Award className="h-4 w-4" />}
            <span>{result.passed ? 'View Achievements' : 'Review Flashcards & Notes'}</span>
          </Link>
          <Link
            to={`/courses/${courseId}/quiz`}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-5 py-3 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
          >
            <RotateCcw className="h-4 w-4" />
            <span>Retake Quiz</span>
          </Link>
        </div>
      </section>

      {questions.length > 0 && (
        <section className="rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-sm font-bold text-[#0F172A]">Your Submitted Answers</h2>
          <div className="mt-3 space-y-2.5">
            {questions.map((q, idx) => {
              const chosenId = answers.find((a) => a.question_id === q.id)?.selected_option
              const chosenOpt = q.options.find((o) => o.id === chosenId)
              return (
                <div
                  key={q.id}
                  className="rounded-xl border border-slate-100 bg-slate-50 p-3.5 text-xs"
                >
                  <div className="font-bold text-[#0F172A]">
                    Q{idx + 1}. {q.question_text}
                  </div>
                  <div className="mt-1 text-slate-600">
                    Selected: <span className="font-semibold text-[#2563EB]">{chosenId}</span>{' '}
                    {chosenOpt ? `— ${chosenOpt.text}` : ''}
                  </div>
                </div>
              )
            })}
          </div>
        </section>
      )}
    </div>
  )
}
