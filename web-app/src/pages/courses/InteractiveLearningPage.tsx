import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  ArrowRight,
  Bookmark,
  BookOpen,
  Bot,
  Brain,
  CheckCircle2,
  ClipboardCheck,
  FileText,
  Layers,
  Loader2,
  NotebookPen,
  RefreshCw,
  RotateCcw,
  Save,
  Send,
  Shuffle,
  Sparkles,
  Target,
  XCircle,
} from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard, StatusBadge } from '@/components'
import { useAuth, useToast } from '@/hooks'
import {
  aiService,
  courseService,
  learningService,
  type CourseTopicsResponse,
  type DynamicQuizResponse,
  type FlashcardsResponse,
  type GeneratedNotesResponse,
  type TopicQuizSubmitResponse,
  type TopicRecommendationsResponse,
} from '@/services'
import type {
  DifficultyLevel,
  FlashcardItem,
  GeneratedNote,
} from '@/types'
import { extractErrorMessage } from '@/utils'

type LearningTab = 'flashcards' | 'notes' | 'quiz' | 'coach'
const DIFFICULTIES: DifficultyLevel[] = ['Beginner', 'Intermediate', 'Advanced']

export function InteractiveLearningPage() {
  const { courseId = 'c1', lessonId: routeTopicId } = useParams()
  const { session } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [topicsData, setTopicsData] = useState<CourseTopicsResponse | null>(null)
  const [selectedTopicId, setSelectedTopicId] = useState<string>(routeTopicId || '')
  const [selectedDifficulty, setSelectedDifficulty] = useState<DifficultyLevel>('Beginner')
  const [activeTab, setActiveTab] = useState<LearningTab>('flashcards')
  const [isBookmarked, setIsBookmarked] = useState(false)

  const [loadingTopics, setLoadingTopics] = useState(true)
  const [topicsError, setTopicsError] = useState<string | null>(null)

  // Flashcards state
  const [flashcardsRes, setFlashcardsRes] = useState<FlashcardsResponse | null>(null)
  const [cards, setCards] = useState<FlashcardItem[]>([])
  const [cardFilter, setCardFilter] = useState<'all' | 'need_to_learn' | 'bookmarked'>('all')
  const [cardIdx, setCardIdx] = useState(0)
  const [isFlipped, setIsFlipped] = useState(false)
  const [cardsLoading, setCardsLoading] = useState(false)
  const [cardsError, setCardsError] = useState<string | null>(null)
  const [cardSavingId, setCardSavingId] = useState<number | null>(null)

  // Notes state
  const [notesRes, setNotesRes] = useState<GeneratedNotesResponse | null>(null)
  const [notesLoading, setNotesLoading] = useState(false)
  const [notesError, setNotesError] = useState<string | null>(null)
  const [savedNotes, setSavedNotes] = useState<GeneratedNote[]>([])
  const [showSavedNotes, setShowSavedNotes] = useState(false)
  const [revealedPractice, setRevealedPractice] = useState<Record<number, boolean>>({})

  // Quiz state
  const [quizRes, setQuizRes] = useState<DynamicQuizResponse | null>(null)
  const [quizLoading, setQuizLoading] = useState(false)
  const [quizError, setQuizError] = useState<string | null>(null)
  const [quizIdx, setQuizIdx] = useState(0)
  const [quizAnswers, setQuizAnswers] = useState<Record<number, string>>({})
  const [quizSubmitting, setQuizSubmitting] = useState(false)
  const [quizResult, setQuizResult] = useState<TopicQuizSubmitResponse | null>(null)

  // Coach & Recommendations state
  const [topicRecs, setTopicRecs] = useState<TopicRecommendationsResponse | null>(null)
  const [coachQuestion, setCoachQuestion] = useState('')
  const [coachReply, setCoachReply] = useState<string | null>(null)
  const [coachLoading, setCoachLoading] = useState(false)

  const loadTopics = useCallback(async () => {
    if (userId <= 0) return
    setLoadingTopics(true)
    setTopicsError(null)
    try {
      const [topicsPayload, detailsRes] = await Promise.all([
        learningService.getCourseTopics(courseId, userId),
        courseService.getCourseDetails(courseId, userId).catch(() => null),
      ])
      setTopicsData(topicsPayload)
      if (detailsRes) {
        setIsBookmarked(detailsRes.is_bookmarked)
      }
      const chosen =
        topicsPayload.topics.find((t) => t.id === routeTopicId) ??
        topicsPayload.topics.find((t) => t.id === topicsPayload.recommended_next_topic?.topic_id) ??
        topicsPayload.topics[0]
      if (chosen) {
        setSelectedTopicId(chosen.id)
        setSelectedDifficulty(chosen.difficulty_level)
      }
    } catch (err) {
      setTopicsError(extractErrorMessage(err, 'Unable to load course topics.'))
    } finally {
      setLoadingTopics(false)
    }
  }, [courseId, routeTopicId, userId])

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    Promise.all([
      learningService.getCourseTopics(courseId, userId),
      courseService.getCourseDetails(courseId, userId).catch(() => null),
    ])
      .then(([topicsPayload, detailsRes]) => {
        if (!active) return
        setTopicsData(topicsPayload)
        if (detailsRes) {
          setIsBookmarked(detailsRes.is_bookmarked)
        }
        const chosen =
          topicsPayload.topics.find((t) => t.id === routeTopicId) ??
          topicsPayload.topics.find(
            (t) => t.id === topicsPayload.recommended_next_topic?.topic_id,
          ) ??
          topicsPayload.topics[0]
        if (chosen) {
          setSelectedTopicId(chosen.id)
          setSelectedDifficulty(chosen.difficulty_level)
        }
        setTopicsError(null)
      })
      .catch((err) => {
        if (!active) return
        setTopicsError(extractErrorMessage(err, 'Unable to load course topics.'))
      })
      .finally(() => {
        if (active) setLoadingTopics(false)
      })
    return () => {
      active = false
    }
  }, [courseId, routeTopicId, userId])

  const loadFlashcards = useCallback(
    async (topicId: string, diff: DifficultyLevel, regenerate = false) => {
      if (!topicId || userId <= 0) return
      setCardsLoading(true)
      setCardsError(null)
      try {
        const res = await learningService.getFlashcards({
          courseId,
          topicId,
          difficulty: diff,
          userId,
          regenerate,
        })
        setFlashcardsRes(res)
        setCards(res.flashcards)
        setCardIdx(0)
        setIsFlipped(false)
        if (regenerate) {
          showToast('Generated fresh flashcards for this topic.')
        }
      } catch (err) {
        setCardsError(extractErrorMessage(err, 'Failed to generate flashcards.'))
      } finally {
        setCardsLoading(false)
      }
    },
    [courseId, showToast, userId],
  )

  const loadNotes = useCallback(
    async (topicId: string, diff: DifficultyLevel, regenerate = false) => {
      if (!topicId || userId <= 0) return
      setNotesLoading(true)
      setNotesError(null)
      try {
        const res = await learningService.getNotes({
          courseId,
          topicId,
          difficulty: diff,
          userId,
          regenerate,
        })
        setNotesRes(res)
        setRevealedPractice({})
        if (regenerate) {
          showToast('Generated updated structured notes.')
        }
      } catch (err) {
        setNotesError(extractErrorMessage(err, 'Failed to generate study notes.'))
      } finally {
        setNotesLoading(false)
      }
    },
    [courseId, showToast, userId],
  )

  const loadQuiz = useCallback(
    async (topicId: string, diff: DifficultyLevel, regenerate = false) => {
      if (!topicId || userId <= 0) return
      setQuizLoading(true)
      setQuizError(null)
      setQuizResult(null)
      try {
        const res = await learningService.getQuiz({
          courseId,
          topicId,
          difficulty: diff,
          userId,
          regenerate,
        })
        setQuizRes(res)
        setQuizIdx(0)
        setQuizAnswers({})
        if (regenerate) {
          showToast('Generated new dynamic quiz questions.')
        }
      } catch (err) {
        setQuizError(extractErrorMessage(err, 'Failed to generate quiz.'))
      } finally {
        setQuizLoading(false)
      }
    },
    [courseId, showToast, userId],
  )

  const loadTopicRecommendations = useCallback(async () => {
    if (userId <= 0) return
    try {
      const res = await learningService.getRecommendations(userId, courseId)
      setTopicRecs(res)
    } catch {
      // Keep non-blocking
    }
  }, [courseId, userId])

  useEffect(() => {
    if (!selectedTopicId || userId <= 0) return
    let active = true

    learningService
      .getFlashcards({
        courseId,
        topicId: selectedTopicId,
        difficulty: selectedDifficulty,
        userId,
      })
      .then((res) => {
        if (!active) return
        setFlashcardsRes(res)
        setCards(res.flashcards)
        setCardIdx(0)
        setIsFlipped(false)
        setCardsError(null)
      })
      .catch((err) => {
        if (!active) return
        setCardsError(extractErrorMessage(err, 'Failed to generate flashcards.'))
      })
      .finally(() => {
        if (active) setCardsLoading(false)
      })

    learningService
      .getNotes({
        courseId,
        topicId: selectedTopicId,
        difficulty: selectedDifficulty,
        userId,
      })
      .then((res) => {
        if (!active) return
        setNotesRes(res)
        setRevealedPractice({})
        setNotesError(null)
      })
      .catch((err) => {
        if (!active) return
        setNotesError(extractErrorMessage(err, 'Failed to generate study notes.'))
      })
      .finally(() => {
        if (active) setNotesLoading(false)
      })

    learningService
      .getQuiz({
        courseId,
        topicId: selectedTopicId,
        difficulty: selectedDifficulty,
        userId,
      })
      .then((res) => {
        if (!active) return
        setQuizRes(res)
        setQuizIdx(0)
        setQuizAnswers({})
        setQuizResult(null)
        setQuizError(null)
      })
      .catch((err) => {
        if (!active) return
        setQuizError(extractErrorMessage(err, 'Failed to generate quiz.'))
      })
      .finally(() => {
        if (active) setQuizLoading(false)
      })

    learningService
      .getRecommendations(userId, courseId)
      .then((res) => {
        if (active) setTopicRecs(res)
      })
      .catch(() => {
        // Keep non-blocking
      })

    return () => {
      active = false
    }
  }, [courseId, selectedDifficulty, selectedTopicId, userId])

  const filteredCards = useMemo(() => {
    if (cardFilter === 'need_to_learn') {
      return cards.filter((c) => c.user_status === 'need_to_learn')
    }
    if (cardFilter === 'bookmarked') {
      return cards.filter((c) => c.is_bookmarked)
    }
    return cards
  }, [cardFilter, cards])

  const currentCard = filteredCards[cardIdx] ?? null
  const activeTopic = useMemo(
    () => topicsData?.topics.find((t) => t.id === selectedTopicId) ?? null,
    [selectedTopicId, topicsData],
  )

  const handleToggleCourseBookmark = async () => {
    if (userId <= 0) return
    try {
      const res = await courseService.bookmarkCourse(userId, courseId, !isBookmarked)
      setIsBookmarked(res.is_bookmarked)
      showToast(res.is_bookmarked ? 'Course bookmarked.' : 'Bookmark removed.')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update bookmark.'), 'error')
    }
  }

  const handleShuffleCards = () => {
    setCards((prev) => {
      const copy = [...prev]
      for (let i = copy.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1))
        ;[copy[i], copy[j]] = [copy[j], copy[i]]
      }
      return copy
    })
    setCardIdx(0)
    setIsFlipped(false)
    showToast('Flashcards shuffled.', 'info')
  }

  const handleCardAction = async (
    card: FlashcardItem,
    updates: { status?: 'unseen' | 'known' | 'need_to_learn'; is_bookmarked?: boolean },
  ) => {
    if (userId <= 0) return
    setCardSavingId(card.id)
    try {
      const res = await learningService.saveFlashcardProgress({
        user_id: userId,
        flashcard_id: card.id,
        status: updates.status ?? card.user_status,
        is_bookmarked: updates.is_bookmarked ?? card.is_bookmarked,
      })
      setCards((prev) =>
        prev.map((item) =>
          item.id === card.id
            ? {
                ...item,
                user_status: res.status,
                is_bookmarked: res.is_bookmarked,
              }
            : item,
        ),
      )
      void loadTopicRecommendations()
      if (updates.status === 'known') {
        showToast('Marked card as Known!')
        if (cardIdx < filteredCards.length - 1) {
          setCardIdx((prev) => prev + 1)
          setIsFlipped(false)
        }
      } else if (updates.status === 'need_to_learn') {
        showToast('Added to Need to Learn review queue.', 'info')
        if (cardIdx < filteredCards.length - 1) {
          setCardIdx((prev) => prev + 1)
          setIsFlipped(false)
        }
      } else if (updates.is_bookmarked !== undefined) {
        showToast(res.is_bookmarked ? 'Flashcard bookmarked.' : 'Bookmark removed.', 'info')
      }
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to save flashcard progress.'), 'error')
    } finally {
      setCardSavingId(null)
    }
  }

  const handleNoteBookmark = async (action: 'save' | 'bookmark') => {
    const note = notesRes?.note
    if (!note || userId <= 0) return
    try {
      const nextVal = action === 'save' ? !note.is_saved : !note.is_bookmarked
      const res = await learningService.updateNoteBookmark({
        user_id: userId,
        note_id: note.id,
        action,
        ...(action === 'save' ? { is_saved: nextVal } : { is_bookmarked: nextVal }),
      })
      setNotesRes((prev) =>
        prev
          ? {
              ...prev,
              note: {
                ...prev.note,
                is_saved: res.is_saved,
                is_bookmarked: res.is_bookmarked,
              },
            }
          : prev,
      )
      showToast(
        action === 'save'
          ? res.is_saved
            ? 'Study notes saved to library.'
            : 'Removed from saved notes.'
          : res.is_bookmarked
            ? 'Note bookmarked!'
            : 'Note bookmark removed.',
        'info',
      )
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update note preference.'), 'error')
    }
  }

  const handleToggleSavedNotes = async () => {
    if (showSavedNotes) {
      setShowSavedNotes(false)
      return
    }
    try {
      const res = await learningService.getSavedNotes(userId, courseId)
      setSavedNotes(res.saved_notes)
      setShowSavedNotes(true)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Unable to load saved notes.'), 'error')
    }
  }

  const handleQuizSubmit = async () => {
    if (!quizRes || !selectedTopicId || userId <= 0) return
    const unanswered = quizRes.questions.some((q) => !(quizAnswers[q.id] ?? '').trim())
    if (unanswered) {
      showToast('Please answer every question before submitting.', 'error')
      return
    }
    setQuizSubmitting(true)
    try {
      const payload = quizRes.questions.map((q) => ({
        question_id: q.id,
        selected_answer: (quizAnswers[q.id] ?? '').trim(),
      }))
      const res = await learningService.submitQuiz({
        user_id: userId,
        course_id: courseId,
        topic_id: selectedTopicId,
        difficulty: selectedDifficulty,
        answers: payload,
      })
      setQuizResult(res)
      showToast(res.passed ? `Topic mastered (${res.score}%)!` : `Score: ${res.score}% — review feedback below.`)
      void loadTopics()
      void loadTopicRecommendations()
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to submit quiz.'), 'error')
    } finally {
      setQuizSubmitting(false)
    }
  }

  const handleCoachSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!coachQuestion.trim() || userId <= 0) return
    setCoachLoading(true)
    try {
      const res = await aiService.sendChatMessage(
        userId,
        coachQuestion.trim(),
        courseId,
        selectedTopicId,
      )
      setCoachReply(res.reply)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not reach AI Concept Coach.'), 'error')
    } finally {
      setCoachLoading(false)
    }
  }

  if (loadingTopics) return <DashboardSkeleton />
  if (topicsError || !topicsData) {
    return (
      <ErrorStateCard
        title="Unable to load learning module"
        message={topicsError || 'No learning topics found.'}
        onRetry={() => void loadTopics()}
      />
    )
  }

  const knownCount = cards.filter((c) => c.user_status === 'known').length
  const needLearnCount = cards.filter((c) => c.user_status === 'need_to_learn').length

  return (
    <div className="space-y-6">
      {/* Header Bar */}
      <header className="rounded-2xl border border-slate-200 bg-white p-5">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Link
              to={`/courses/${courseId}/curriculum`}
              className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-[#0F172A] hover:bg-slate-50"
              aria-label="Back to Curriculum"
            >
              <ArrowLeft className="h-4 w-4" />
            </Link>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-lg font-bold text-[#0F172A] sm:text-xl">
                  {topicsData.course.title}
                </h1>
                <StatusBadge variant="purple">
                  Recommended: {topicsData.recommended_difficulty}
                </StatusBadge>
              </div>
              <p className="mt-0.5 text-xs text-slate-500">
                {topicsData.completed_topics} of {topicsData.total_topics} topics mastered ·{' '}
                {topicsData.mastery_percent}% course mastery
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link
              to={`/courses/${courseId}/notes`}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50"
            >
              <NotebookPen className="h-3.5 w-3.5 text-[#2563EB]" />
              <span>Personal Notes</span>
            </Link>
            <button
              type="button"
              onClick={() => void handleToggleCourseBookmark()}
              aria-label="Bookmark course"
              className={`inline-flex h-9 w-9 items-center justify-center rounded-xl border transition ${
                isBookmarked
                  ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                  : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              <Bookmark className={`h-4 w-4 ${isBookmarked ? 'fill-current' : ''}`} />
            </button>
          </div>
        </div>

        {/* Topic & Difficulty Controls */}
        <div className="mt-4 flex flex-col gap-3 border-t border-slate-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-1 flex-wrap items-center gap-2">
            <label htmlFor="topicSelect" className="text-xs font-bold text-slate-600">
              Topic:
            </label>
            <select
              id="topicSelect"
              value={selectedTopicId}
              onChange={(e) => {
                const nextId = e.target.value
                setSelectedTopicId(nextId)
                const found = topicsData.topics.find((t) => t.id === nextId)
                if (found) setSelectedDifficulty(found.difficulty_level)
                navigate(`/courses/${courseId}/learn/${nextId}`, { replace: true })
              }}
              className="min-w-[220px] flex-1 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs font-semibold text-[#0F172A] outline-none focus:border-[#2563EB] sm:max-w-sm"
            >
              {topicsData.topics.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.order_index}. {t.subtopic_name} (
                  {t.progress.mastery_status === 'completed'
                    ? 'Mastered'
                    : t.progress.mastery_status === 'needs_revision'
                      ? 'Revise'
                      : t.difficulty_level}
                  )
                </option>
              ))}
            </select>
          </div>

          <div className="flex items-center gap-1.5 rounded-xl bg-slate-100 p-1">
            {DIFFICULTIES.map((lvl) => (
              <button
                key={lvl}
                type="button"
                onClick={() => setSelectedDifficulty(lvl)}
                className={`rounded-lg px-3 py-1.5 text-xs font-bold transition ${
                  selectedDifficulty === lvl
                    ? 'bg-white text-[#2563EB] shadow-xs'
                    : 'text-slate-600 hover:text-[#0F172A]'
                }`}
              >
                {lvl}
              </button>
            ))}
          </div>
        </div>

        {/* Learning Mode Tabs */}
        <div className="mt-4 flex flex-wrap gap-2">
          {(
            [
              { id: 'flashcards', label: 'AI Flashcards', icon: Layers },
              { id: 'notes', label: 'Structured AI Notes', icon: BookOpen },
              { id: 'quiz', label: 'Quiz & Assessment', icon: ClipboardCheck },
              { id: 'coach', label: 'AI Coach & Recommendations', icon: Brain },
            ] as const
          ).map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              onClick={() => setActiveTab(id)}
              className={`inline-flex items-center gap-2 rounded-xl border px-4 py-2 text-xs font-bold transition ${
                activeTab === id
                  ? 'border-[#2563EB] bg-[#2563EB] text-white'
                  : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              <span>{label}</span>
            </button>
          ))}
        </div>
      </header>

      {/* TAB 1: AI FLASHCARDS */}
      {activeTab === 'flashcards' && (
        <section className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white px-5 py-3.5">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <span className="font-bold text-[#0F172A]">
                {activeTopic?.subtopic_name} · {selectedDifficulty}
              </span>
              <span className="rounded-md bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-700">
                Known: {knownCount}
              </span>
              <span className="rounded-md bg-amber-50 px-2 py-0.5 font-semibold text-amber-700">
                Need to Learn: {needLearnCount}
              </span>
              {flashcardsRes && (
                <span className="rounded-md bg-violet-50 px-2 py-0.5 font-semibold text-[#7C3AED]">
                  {flashcardsRes.slm_configured ? `SLM: ${flashcardsRes.slm_model}` : 'RAG Dataset Grounded'}
                </span>
              )}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {(['all', 'need_to_learn', 'bookmarked'] as const).map((f) => (
                <button
                  key={f}
                  type="button"
                  onClick={() => {
                    setCardFilter(f)
                    setCardIdx(0)
                    setIsFlipped(false)
                  }}
                  className={`rounded-lg px-2.5 py-1 text-[11px] font-bold ${
                    cardFilter === f
                      ? 'bg-blue-50 text-[#2563EB]'
                      : 'text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  {f === 'all' ? 'All' : f === 'need_to_learn' ? 'Need to Learn' : 'Bookmarked'}
                </button>
              ))}
              <button
                type="button"
                onClick={handleShuffleCards}
                disabled={filteredCards.length < 2}
                className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-[11px] font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
              >
                <Shuffle className="h-3 w-3" />
                <span>Shuffle</span>
              </button>
              <button
                type="button"
                disabled={cardsLoading}
                onClick={() => void loadFlashcards(selectedTopicId, selectedDifficulty, true)}
                className="inline-flex items-center gap-1 rounded-lg bg-violet-50 px-3 py-1 text-[11px] font-bold text-[#7C3AED] hover:bg-violet-100 disabled:opacity-50"
              >
                {cardsLoading ? (
                  <Loader2 className="h-3 w-3 animate-spin" />
                ) : (
                  <RefreshCw className="h-3 w-3" />
                )}
                <span>Generate New Cards</span>
              </button>
            </div>
          </div>

          {cardsLoading ? (
            <DashboardSkeleton />
          ) : cardsError ? (
            <ErrorStateCard
              title="Could not generate flashcards"
              message={cardsError}
              onRetry={() => void loadFlashcards(selectedTopicId, selectedDifficulty, false)}
            />
          ) : currentCard ? (
            <div className="mx-auto max-w-2xl space-y-4">
              {/* Interactive Flip Card */}
              <div
                role="button"
                tabIndex={0}
                onClick={() => setIsFlipped((v) => !v)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    setIsFlipped((v) => !v)
                  }
                }}
                className="cursor-pointer rounded-3xl border border-slate-200 bg-white p-6 shadow-sm transition hover:border-blue-300 sm:p-8"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <StatusBadge variant={isFlipped ? 'purple' : 'primary'}>
                      {isFlipped ? 'Answer & Explanation' : 'Front · Question'}
                    </StatusBadge>
                    {currentCard.concept_tag && (
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-600">
                        {currentCard.concept_tag}
                      </span>
                    )}
                  </div>
                  <span className="text-xs font-bold text-slate-400">
                    Card {cardIdx + 1} / {filteredCards.length}
                  </span>
                </div>

                {!isFlipped ? (
                  <div className="py-10 text-center">
                    <h2 className="text-xl font-bold leading-snug text-[#0F172A]">
                      {currentCard.front_question}
                    </h2>
                    <p className="mt-4 text-xs font-medium text-slate-400">
                      Click card or press Space to flip and reveal answer
                    </p>
                  </div>
                ) : (
                  <div className="mt-5 space-y-4">
                    <div className="rounded-2xl bg-blue-50/70 p-4">
                      <div className="text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
                        Answer
                      </div>
                      <p className="mt-1 text-base font-bold text-[#0F172A]">
                        {currentCard.back_answer}
                      </p>
                    </div>

                    {currentCard.explanation && (
                      <p className="text-xs leading-relaxed text-slate-600">
                        {currentCard.explanation}
                      </p>
                    )}

                    {currentCard.important_points.length > 0 && (
                      <ul className="space-y-1 text-xs text-slate-700">
                        {currentCard.important_points.map((pt) => (
                          <li key={pt} className="flex items-start gap-2">
                            <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-600" />
                            <span>{pt}</span>
                          </li>
                        ))}
                      </ul>
                    )}

                    {currentCard.example_text && (
                      <div className="rounded-xl bg-[#0F172A] p-3.5 font-mono text-xs whitespace-pre-wrap text-slate-100">
                        {currentCard.example_text}
                      </div>
                    )}
                  </div>
                )}
              </div>

              {/* Card Controls */}
              <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    disabled={cardIdx <= 0}
                    onClick={() => {
                      setCardIdx((i) => Math.max(0, i - 1))
                      setIsFlipped(false)
                    }}
                    className="inline-flex items-center gap-1 rounded-xl border border-slate-200 px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                  >
                    <ArrowLeft className="h-3.5 w-3.5" />
                    <span>Previous</span>
                  </button>
                  <button
                    type="button"
                    disabled={cardIdx >= filteredCards.length - 1}
                    onClick={() => {
                      setCardIdx((i) => Math.min(filteredCards.length - 1, i + 1))
                      setIsFlipped(false)
                    }}
                    className="inline-flex items-center gap-1 rounded-xl border border-slate-200 px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                  >
                    <span>Next</span>
                    <ArrowRight className="h-3.5 w-3.5" />
                  </button>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    disabled={cardSavingId === currentCard.id}
                    onClick={() =>
                      void handleCardAction(currentCard, {
                        is_bookmarked: !currentCard.is_bookmarked,
                      })
                    }
                    className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-bold transition ${
                      currentCard.is_bookmarked
                        ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                        : 'border-slate-200 text-slate-700 hover:bg-slate-50'
                    }`}
                  >
                    <Bookmark
                      className={`h-3.5 w-3.5 ${currentCard.is_bookmarked ? 'fill-current' : ''}`}
                    />
                    <span>{currentCard.is_bookmarked ? 'Saved' : 'Bookmark'}</span>
                  </button>

                  <button
                    type="button"
                    disabled={cardSavingId === currentCard.id}
                    onClick={() => void handleCardAction(currentCard, { status: 'need_to_learn' })}
                    className={`inline-flex items-center gap-1.5 rounded-xl border px-3.5 py-2 text-xs font-bold transition ${
                      currentCard.user_status === 'need_to_learn'
                        ? 'border-amber-400 bg-amber-50 text-amber-800'
                        : 'border-amber-200 bg-amber-50/50 text-amber-700 hover:bg-amber-50'
                    }`}
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    <span>Need to Learn</span>
                  </button>

                  <button
                    type="button"
                    disabled={cardSavingId === currentCard.id}
                    onClick={() => void handleCardAction(currentCard, { status: 'known' })}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700 disabled:opacity-60"
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" />
                    <span>Mark as Known</span>
                  </button>
                </div>
              </div>
            </div>
          ) : (
            <EmptyStateCard
              title="No flashcards match this filter"
              description="Switch back to All cards or generate a fresh set for this topic."
              action={
                <button
                  type="button"
                  onClick={() => setCardFilter('all')}
                  className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
                >
                  Show All Cards
                </button>
              }
            />
          )}
        </section>
      )}

      {/* TAB 2: AI STRUCTURED NOTES */}
      {activeTab === 'notes' && (
        <section className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white px-5 py-3.5">
            <div className="flex items-center gap-2 text-xs text-slate-600">
              <FileText className="h-4 w-4 text-[#2563EB]" />
              <span>Source: {notesRes?.dataset_source || 'Educational Dataset + SLM'}</span>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => void handleNoteBookmark('save')}
                className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold ${
                  notesRes?.note.is_saved
                    ? 'border-emerald-300 bg-emerald-50 text-emerald-700'
                    : 'border-slate-200 text-slate-700 hover:bg-slate-50'
                }`}
              >
                <Save className="h-3.5 w-3.5" />
                <span>{notesRes?.note.is_saved ? 'Saved' : 'Save Note'}</span>
              </button>
              <button
                type="button"
                onClick={() => void handleNoteBookmark('bookmark')}
                className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold ${
                  notesRes?.note.is_bookmarked
                    ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                    : 'border-slate-200 text-slate-700 hover:bg-slate-50'
                }`}
              >
                <Bookmark
                  className={`h-3.5 w-3.5 ${notesRes?.note.is_bookmarked ? 'fill-current' : ''}`}
                />
                <span>{notesRes?.note.is_bookmarked ? 'Bookmarked' : 'Bookmark'}</span>
              </button>
              <button
                type="button"
                onClick={() => void handleToggleSavedNotes()}
                className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-700 hover:bg-slate-50"
              >
                {showSavedNotes ? 'Hide Library' : 'Saved Library'}
              </button>
              <button
                type="button"
                disabled={notesLoading}
                onClick={() => void loadNotes(selectedTopicId, selectedDifficulty, true)}
                className="inline-flex items-center gap-1 rounded-xl bg-violet-50 px-3 py-1.5 text-xs font-bold text-[#7C3AED] hover:bg-violet-100"
              >
                <RefreshCw className={`h-3.5 w-3.5 ${notesLoading ? 'animate-spin' : ''}`} />
                <span>Regenerate</span>
              </button>
            </div>
          </div>

          {showSavedNotes && (
            <div className="rounded-2xl border border-blue-200 bg-blue-50/40 p-5">
              <h2 className="text-sm font-bold text-[#0F172A]">Saved &amp; Bookmarked AI Notes</h2>
              {savedNotes.length > 0 ? (
                <div className="mt-3 grid gap-2 sm:grid-cols-2">
                  {savedNotes.map((sn) => (
                    <button
                      key={sn.id}
                      type="button"
                      onClick={() => {
                        setSelectedTopicId(sn.topic_id)
                        setSelectedDifficulty(sn.difficulty_level)
                        setShowSavedNotes(false)
                      }}
                      className="rounded-xl border border-slate-200 bg-white p-3 text-left transition hover:border-blue-300"
                    >
                      <div className="text-xs font-bold text-[#0F172A]">{sn.title}</div>
                      <div className="mt-0.5 text-[11px] text-slate-500">
                        {sn.subtopic_name} · {sn.difficulty_level}
                      </div>
                    </button>
                  ))}
                </div>
              ) : (
                <p className="mt-2 text-xs text-slate-500">
                  Save or bookmark any topic note to revisit it quickly here.
                </p>
              )}
            </div>
          )}

          {notesLoading ? (
            <DashboardSkeleton />
          ) : notesError || !notesRes ? (
            <ErrorStateCard
              title="Could not load structured study notes"
              message={notesError || 'Notes unavailable.'}
              onRetry={() => void loadNotes(selectedTopicId, selectedDifficulty, false)}
            />
          ) : (
            <article className="space-y-6 rounded-2xl border border-slate-200 bg-white p-6">
              <div>
                <StatusBadge variant="primary">{notesRes.note.difficulty_level}</StatusBadge>
                <h2 className="mt-2 text-2xl font-extrabold text-[#0F172A]">
                  {notesRes.note.title}
                </h2>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  1. Topic Introduction
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-700">
                  {notesRes.note.introduction}
                </p>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  2. Learning Objectives
                </h3>
                <ul className="mt-2 space-y-1.5 text-sm text-slate-700">
                  {notesRes.note.learning_objectives.map((obj) => (
                    <li key={obj} className="flex items-start gap-2">
                      <Target className="mt-1 h-3.5 w-3.5 shrink-0 text-[#7C3AED]" />
                      <span>{obj}</span>
                    </li>
                  ))}
                </ul>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  3. Important Concepts
                </h3>
                <div className="mt-2 grid gap-3 sm:grid-cols-2">
                  {notesRes.note.important_concepts.map((c) => (
                    <div key={c.name} className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                      <div className="text-xs font-bold text-[#0F172A]">{c.name}</div>
                      <p className="mt-1 text-xs leading-relaxed text-slate-600">{c.detail}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  4. Detailed Explanation
                </h3>
                <div className="mt-2 space-y-3 text-sm leading-relaxed whitespace-pre-line text-slate-700">
                  {notesRes.note.detailed_explanation}
                </div>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  5. Key Definitions
                </h3>
                <div className="mt-2 space-y-2">
                  {notesRes.note.key_definitions.map((d) => (
                    <div key={d.term} className="rounded-xl border border-slate-200 p-3.5 text-xs">
                      <span className="font-bold text-[#0F172A]">{d.term}: </span>
                      <span className="text-slate-700">{d.definition}</span>
                      {d.example && (
                        <div className="mt-1 font-medium text-[#7C3AED]">Example: {d.example}</div>
                      )}
                    </div>
                  ))}
                </div>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  6. Real-World Examples
                </h3>
                <div className="mt-2 space-y-3">
                  {notesRes.note.real_world_examples.map((ex) => (
                    <div key={ex.title} className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                      <div className="text-xs font-bold text-[#0F172A]">{ex.title}</div>
                      <pre className="mt-2 overflow-x-auto rounded-lg bg-[#0F172A] p-3 font-mono text-xs text-slate-100">
                        {ex.code}
                      </pre>
                      <p className="mt-2 text-xs font-medium text-emerald-700">{ex.outcome}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  7. Important Points
                </h3>
                <ul className="mt-2 space-y-1.5 text-xs text-slate-700">
                  {notesRes.note.important_points.map((pt) => (
                    <li key={pt} className="flex items-start gap-2">
                      <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-600" />
                      <span>{pt}</span>
                    </li>
                  ))}
                </ul>
              </div>

              <div className="rounded-2xl border border-violet-200 bg-violet-50/60 p-4">
                <h3 className="text-xs font-bold text-[#7C3AED] uppercase">8. Summary</h3>
                <p className="mt-1 text-sm leading-relaxed text-[#0F172A]">
                  {notesRes.note.summary}
                </p>
              </div>

              <div>
                <h3 className="text-sm font-bold text-[#2563EB] uppercase">
                  9. Practice Questions
                </h3>
                <div className="mt-2 space-y-2.5">
                  {notesRes.note.practice_questions.map((pq, idx) => (
                    <div key={pq.question} className="rounded-xl border border-slate-200 p-3.5">
                      <div className="flex items-start justify-between gap-3">
                        <p className="text-xs font-bold text-[#0F172A]">
                          Q{idx + 1}. {pq.question}
                        </p>
                        <button
                          type="button"
                          onClick={() =>
                            setRevealedPractice((prev) => ({ ...prev, [idx]: !prev[idx] }))
                          }
                          className="shrink-0 text-xs font-bold text-[#2563EB] hover:underline"
                        >
                          {revealedPractice[idx] ? 'Hide' : 'Show Answer'}
                        </button>
                      </div>
                      {revealedPractice[idx] && (
                        <p className="mt-2 rounded-lg bg-emerald-50 p-2.5 text-xs font-medium text-emerald-800">
                          {pq.answer}
                        </p>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            </article>
          )}
        </section>
      )}

      {/* TAB 3: DYNAMIC QUIZ & ASSESSMENT */}
      {activeTab === 'quiz' && (
        <section className="mx-auto max-w-2xl space-y-4">
          {quizLoading ? (
            <DashboardSkeleton />
          ) : quizError ? (
            <ErrorStateCard
              title="Could not generate quiz"
              message={quizError}
              onRetry={() => void loadQuiz(selectedTopicId, selectedDifficulty, false)}
            />
          ) : quizResult ? (
            <div className="space-y-4 rounded-3xl border border-slate-200 bg-white p-6">
              <div className="text-center">
                <div
                  className={`mx-auto inline-flex h-24 w-24 flex-col items-center justify-center rounded-full border-4 ${
                    quizResult.passed
                      ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                      : 'border-amber-200 bg-amber-50 text-amber-700'
                  }`}
                >
                  <span className="text-2xl font-extrabold">{quizResult.score}%</span>
                  <span className="text-[10px] font-bold uppercase">Score</span>
                </div>
                <h2 className="mt-4 text-xl font-bold text-[#0F172A]">{quizResult.message}</h2>
                <p className="mt-1 text-xs text-slate-500">
                  {quizResult.correct_count} of {quizResult.total_questions} correct · Recommended
                  Difficulty: {quizResult.recommended_difficulty}
                </p>
              </div>

              <div className="space-y-3">
                {quizResult.evaluations.map((ev, i) => (
                  <div
                    key={ev.question_id}
                    className={`rounded-2xl border p-4 text-xs ${
                      ev.is_correct
                        ? 'border-emerald-200 bg-emerald-50/40'
                        : 'border-red-200 bg-red-50/40'
                    }`}
                  >
                    <div className="flex items-start gap-2">
                      {ev.is_correct ? (
                        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                      ) : (
                        <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
                      )}
                      <div className="space-y-1">
                        <div className="font-bold text-[#0F172A]">
                          Q{i + 1} ({ev.question_type}): {ev.question_text}
                        </div>
                        <div>Your answer: {ev.user_answer || '—'}</div>
                        {!ev.is_correct && (
                          <div className="font-bold text-emerald-700">
                            Correct answer: {ev.correct_answer}
                          </div>
                        )}
                        <p className="text-slate-600">{ev.explanation}</p>
                      </div>
                    </div>
                  </div>
                ))}
              </div>

              <div className="flex flex-wrap gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => void loadQuiz(selectedTopicId, selectedDifficulty, true)}
                  className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl border border-slate-200 px-4 py-2.5 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  <span>Generate New Quiz</span>
                </button>
                {quizResult.next_recommendation && (
                  <button
                    type="button"
                    onClick={() => {
                      const nextRec = quizResult.next_recommendation
                      if (!nextRec) return
                      setSelectedTopicId(nextRec.topic_id)
                      setSelectedDifficulty(nextRec.recommended_difficulty)
                      setActiveTab(
                        nextRec.recommendation_type === 'revise_topic' ? 'notes' : 'flashcards',
                      )
                    }}
                    className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white hover:bg-blue-700"
                  >
                    <span>{quizResult.next_recommendation.recommended_action}</span>
                    <ArrowRight className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            </div>
          ) : quizRes && quizRes.questions[quizIdx] ? (
            <div className="rounded-3xl border border-slate-200 bg-white p-6">
              {(() => {
                const q = quizRes.questions[quizIdx]
                const val = quizAnswers[q.id] ?? ''
                return (
                  <div className="space-y-5">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <StatusBadge variant="purple">{q.question_type}</StatusBadge>
                        <StatusBadge variant="primary">{q.difficulty_level}</StatusBadge>
                      </div>
                      <button
                        type="button"
                        onClick={() => void loadQuiz(selectedTopicId, selectedDifficulty, true)}
                        className="inline-flex items-center gap-1 text-xs font-bold text-[#7C3AED] hover:underline"
                      >
                        <RefreshCw className="h-3 w-3" />
                        <span>New Questions</span>
                      </button>
                    </div>

                    <div>
                      <div className="text-xs font-bold text-slate-400">
                        Question {quizIdx + 1} of {quizRes.questions.length}
                      </div>
                      <h2 className="mt-1 text-lg font-bold text-[#0F172A]">{q.question_text}</h2>
                    </div>

                    {q.question_type === 'FILL_BLANK' || q.options.length === 0 ? (
                      <div>
                        <label
                          htmlFor={`blank-${q.id}`}
                          className="mb-1.5 block text-xs font-bold text-slate-600"
                        >
                          Type your answer:
                        </label>
                        <input
                          id={`blank-${q.id}`}
                          type="text"
                          value={val}
                          onChange={(e) =>
                            setQuizAnswers((prev) => ({ ...prev, [q.id]: e.target.value }))
                          }
                          placeholder="Enter missing keyword or term..."
                          className="w-full rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:bg-white"
                        />
                      </div>
                    ) : (
                      <div className="space-y-2.5">
                        {q.options.map((opt) => {
                          const selected = val === opt
                          return (
                            <button
                              key={opt}
                              type="button"
                              onClick={() =>
                                setQuizAnswers((prev) => ({ ...prev, [q.id]: opt }))
                              }
                              className={`flex w-full items-center justify-between rounded-xl border px-4 py-3 text-left text-xs font-semibold transition ${
                                selected
                                  ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                                  : 'border-slate-200 bg-white text-[#0F172A] hover:bg-slate-50'
                              }`}
                            >
                              <span>{opt}</span>
                              {selected && <CheckCircle2 className="h-4 w-4 shrink-0" />}
                            </button>
                          )
                        })}
                      </div>
                    )}

                    <div className="flex items-center justify-between pt-2">
                      <button
                        type="button"
                        disabled={quizIdx <= 0}
                        onClick={() => setQuizIdx((i) => Math.max(0, i - 1))}
                        className="rounded-xl border border-slate-200 px-4 py-2 text-xs font-bold text-slate-700 disabled:opacity-40"
                      >
                        Previous
                      </button>

                      {quizIdx < quizRes.questions.length - 1 ? (
                        <button
                          type="button"
                          onClick={() =>
                            setQuizIdx((i) => Math.min(quizRes.questions.length - 1, i + 1))
                          }
                          className="inline-flex items-center gap-1 rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white hover:bg-blue-700"
                        >
                          <span>Next Question</span>
                          <ArrowRight className="h-3.5 w-3.5" />
                        </button>
                      ) : (
                        <button
                          type="button"
                          disabled={quizSubmitting}
                          onClick={() => void handleQuizSubmit()}
                          className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-5 py-2.5 text-xs font-bold text-white hover:bg-emerald-700 disabled:opacity-60"
                        >
                          {quizSubmitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                          <span>Submit Assessment</span>
                        </button>
                      )}
                    </div>
                  </div>
                )
              })()}
            </div>
          ) : (
            <EmptyStateCard
              title="No quiz questions found"
              description="Generate a fresh assessment for this topic."
            />
          )}
        </section>
      )}

      {/* TAB 4: AI COACH & PERSONALIZED RECOMMENDATIONS */}
      {activeTab === 'coach' && (
        <div className="grid gap-6 lg:grid-cols-2">
          <section className="rounded-2xl border border-slate-200 bg-white p-6">
            <div className="flex items-center gap-2 text-xs font-bold text-[#7C3AED] uppercase">
              <Bot className="h-4 w-4" />
              <span>AI Concept Explainer ({activeTopic?.subtopic_name})</span>
            </div>
            <p className="mt-1 text-xs text-slate-500">
              Ask questions grounded strictly in the retrieved educational dataset for this topic.
            </p>

            <form onSubmit={handleCoachSubmit} className="mt-4 flex gap-2">
              <input
                type="text"
                value={coachQuestion}
                onChange={(e) => setCoachQuestion(e.target.value)}
                placeholder={`Ask about ${activeTopic?.subtopic_name || 'this topic'}...`}
                className="flex-1 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-xs text-[#0F172A] outline-none focus:border-[#7C3AED] focus:bg-white"
              />
              <button
                type="submit"
                disabled={coachLoading || !coachQuestion.trim()}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#7C3AED] px-4 py-2.5 text-xs font-bold text-white hover:bg-violet-700 disabled:opacity-50"
              >
                {coachLoading ? (
                  <Loader2 className="h-3.5 w-3.5 animate-spin" />
                ) : (
                  <Send className="h-3.5 w-3.5" />
                )}
                <span>Ask</span>
              </button>
            </form>

            {coachReply && (
              <div className="mt-4 rounded-xl border border-violet-200 bg-violet-50/60 p-4 text-xs leading-relaxed text-[#0F172A]">
                {coachReply}
              </div>
            )}
          </section>

          <section className="rounded-2xl border border-slate-200 bg-white p-6">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 text-xs font-bold text-[#2563EB] uppercase">
                <Sparkles className="h-4 w-4" />
                <span>Personalized Study Recommendations</span>
              </div>
              {topicRecs && (
                <StatusBadge variant="primary">Level: {topicRecs.recommended_difficulty}</StatusBadge>
              )}
            </div>

            <div className="mt-4 space-y-2.5">
              {topicRecs && topicRecs.recommendations.length > 0 ? (
                topicRecs.recommendations.map((rec) => (
                  <button
                    key={`${rec.topic_id}-${rec.recommendation_type}`}
                    type="button"
                    onClick={() => {
                      setSelectedTopicId(rec.topic_id)
                      setSelectedDifficulty(rec.recommended_difficulty)
                      setActiveTab(
                        rec.recommendation_type === 'repeat_flashcards'
                          ? 'flashcards'
                          : rec.recommendation_type === 'take_quiz'
                            ? 'quiz'
                            : 'notes',
                      )
                    }}
                    className="w-full rounded-xl border border-slate-200 bg-slate-50 p-3.5 text-left transition hover:border-blue-300 hover:bg-blue-50/40"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-[#0F172A]">
                        {rec.recommended_action}
                      </span>
                      <StatusBadge
                        variant={rec.recommendation_type === 'revise_topic' ? 'purple' : 'neutral'}
                      >
                        {rec.recommended_difficulty}
                      </StatusBadge>
                    </div>
                    <p className="mt-1 text-[11px] text-slate-600">{rec.reason}</p>
                  </button>
                ))
              ) : (
                <p className="text-xs text-slate-500">
                  Review flashcards and complete a topic assessment to receive tailored revision &amp;
                  next-topic paths.
                </p>
              )}
            </div>
          </section>
        </div>
      )}
    </div>
  )
}
