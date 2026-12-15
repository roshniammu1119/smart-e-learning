import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { useLocation } from 'react-router-dom'
import {
  AlertCircle,
  Bot,
  Check,
  Copy,
  Loader2,
  RotateCcw,
  Send,
  Sparkles,
  Trash2,
  User,
} from 'lucide-react'
import { ConfirmDialog } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { aiService } from '@/services'
import type { AiChatMessage } from '@/types'
import { extractErrorMessage } from '@/utils'

const QUICK_PROMPTS = [
  'How is a user need different from a feature request in UX design?',
  'Give me best practices for AI prompt engineering',
  'How can I prepare effectively for my practice quiz?',
  'How do I keep a consistent study streak and habit?',
] as const

interface AiAssistantState {
  contextTitle?: string
  initialPrompt?: string
}

function getStorageKey(userId: number): string {
  return `learnai_ai_session_thread_${userId}`
}

function createWelcomeMessage(): AiChatMessage {
  return {
    id: 'welcome',
    sender: 'ai',
    message:
      "Hi! I'm your LearnAI study companion. Ask me about UX design, AI & prompt engineering, practice quizzes, or building a consistent study habit.",
    timestamp: 'Now',
  }
}

function detectTopicTag(promptOrReply: string): string {
  const lower = promptOrReply.toLowerCase()
  if (lower.includes('ux') || lower.includes('design') || lower.includes('empathy')) {
    return 'UX & Design'
  }
  if (lower.includes('ai') || lower.includes('prompt')) {
    return 'AI & Prompts'
  }
  if (lower.includes('quiz') || lower.includes('test')) {
    return 'Quiz Readiness'
  }
  if (lower.includes('streak') || lower.includes('habit')) {
    return 'Study Habits'
  }
  return 'Study Guidance'
}

function splitSentencesForDisplay(text: string): { lead: string; rest: string } {
  const trimmed = text.trim()
  const match = trimmed.match(/^(.+?[.!?])\s+(.+)$/s)
  if (!match) {
    return { lead: trimmed, rest: '' }
  }
  return { lead: match[1], rest: match[2] }
}

function loadSessionMessages(userId: number): AiChatMessage[] {
  if (userId <= 0) return [createWelcomeMessage()]
  try {
    const raw = sessionStorage.getItem(getStorageKey(userId))
    if (!raw) return [createWelcomeMessage()]
    const parsed = JSON.parse(raw) as AiChatMessage[]
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : [createWelcomeMessage()]
  } catch {
    return [createWelcomeMessage()]
  }
}

export function AiAssistantPage() {
  const { session } = useAuth()
  const { showToast } = useToast()
  const location = useLocation()
  const navState = (location.state as AiAssistantState | null) ?? null
  const userId = session?.userId ?? 0

  const [contextTitle] = useState(
    navState?.contextTitle || 'LearnAI Companion · Guided Study Support',
  )
  const [messages, setMessages] = useState<AiChatMessage[]>(() => loadSessionMessages(userId))
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [failedPrompt, setFailedPrompt] = useState<string | null>(null)
  const [copiedId, setCopiedId] = useState<string | null>(null)
  const [confirmClearOpen, setConfirmClearOpen] = useState(false)

  const initialSentRef = useRef(false)
  const bottomRef = useRef<HTMLDivElement | null>(null)
  const copyTimerRef = useRef<number | null>(null)

  useEffect(() => {
    return () => {
      if (copyTimerRef.current !== null) {
        window.clearTimeout(copyTimerRef.current)
      }
    }
  }, [])

  useEffect(() => {
    if (userId <= 0) return
    try {
      sessionStorage.setItem(getStorageKey(userId), JSON.stringify(messages))
    } catch {
      // Ignore sessionStorage quota issues
    }
  }, [messages, userId])

  const sendPrompt = useCallback(
    async (text: string, options?: { skipAppendUser?: boolean }) => {
      const trimmed = text.trim()
      if (!trimmed || userId <= 0) return

      setError(null)
      setFailedPrompt(null)

      if (!options?.skipAppendUser) {
        const userMsg: AiChatMessage = {
          id: `u-${Date.now()}`,
          sender: 'user',
          message: trimmed,
          timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        }
        setMessages((prev) => [...prev, userMsg])
      }

      setSending(true)
      try {
        const res = await aiService.sendChatMessage(userId, trimmed)
        const aiMsg: AiChatMessage = {
          id: `a-${Date.now()}`,
          sender: 'ai',
          message: res.reply,
          timestamp: res.timestamp || 'Just now',
        }
        setMessages((prev) => [...prev, aiMsg])
      } catch (err) {
        setError(extractErrorMessage(err, 'Could not reach the LearnAI companion endpoint.'))
        setFailedPrompt(trimmed)
      } finally {
        setSending(false)
      }
    },
    [userId],
  )

  useEffect(() => {
    if (navState?.initialPrompt && !initialSentRef.current) {
      initialSentRef.current = true
      void sendPrompt(navState.initialPrompt)
    }
  }, [navState?.initialPrompt, sendPrompt])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, sending, error])

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!input.trim() || sending) return
    const msg = input
    setInput('')
    void sendPrompt(msg)
  }

  const handleRetryFailed = () => {
    if (!failedPrompt || sending) return
    void sendPrompt(failedPrompt, { skipAppendUser: true })
  }

  const handleClearThread = () => {
    const initial = [createWelcomeMessage()]
    setMessages(initial)
    setError(null)
    setFailedPrompt(null)
    setConfirmClearOpen(false)
    if (userId > 0) {
      try {
        sessionStorage.removeItem(getStorageKey(userId))
      } catch {
        // Ignore storage failure
      }
    }
    showToast('Cleared active chat view.', 'info')
  }

  const handleCopy = async (id: string, text: string) => {
    try {
      await navigator.clipboard.writeText(text)
      setCopiedId(id)
      showToast('Response copied to clipboard.')
      if (copyTimerRef.current !== null) {
        window.clearTimeout(copyTimerRef.current)
      }
      copyTimerRef.current = window.setTimeout(() => {
        setCopiedId(null)
        copyTimerRef.current = null
      }, 1500)
    } catch {
      showToast('Clipboard access is unavailable in this browser.', 'error')
    }
  }

  return (
    <div className="mx-auto flex h-[calc(100dvh-10.5rem)] min-h-[480px] max-w-4xl flex-col rounded-2xl border border-slate-200 bg-white shadow-xs md:h-[calc(100dvh-5rem)]">
      {/* Header */}
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-5 py-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-[#7C3AED]">
            <Bot className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-base font-bold text-[#0F172A]">Your Learning Companion</h1>
            <p className="text-xs text-slate-500">
              Here to help you understand concepts, not just memorize
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-violet-50 px-3 py-1 text-[11px] font-bold text-[#7C3AED]">
            <Sparkles className="h-3.5 w-3.5" />
            <span>{contextTitle}</span>
          </span>
          {messages.length > 1 && (
            <button
              type="button"
              disabled={sending}
              onClick={() => setConfirmClearOpen(true)}
              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-[11px] font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-50"
            >
              <Trash2 className="h-3 w-3" />
              <span>Clear</span>
            </button>
          )}
        </div>
      </header>

      {/* Messages Thread */}
      <div className="flex-1 space-y-4 overflow-y-auto bg-[#F8F9FE] p-5">
        {messages.map((msg) => {
          const isUser = msg.sender === 'user'
          const topic = detectTopicTag(msg.message)
          const formatted = isUser ? null : splitSentencesForDisplay(msg.message)

          return (
            <div
              key={msg.id}
              className={`flex items-start gap-3 ${isUser ? 'flex-row-reverse' : ''}`}
            >
              <div
                className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-white ${
                  isUser ? 'bg-[#2563EB]' : 'bg-[#7C3AED]'
                }`}
              >
                {isUser ? <User className="h-4 w-4" /> : <Bot className="h-4 w-4" />}
              </div>

              <div
                className={`max-w-[82%] rounded-2xl px-4 py-3 text-xs leading-relaxed shadow-xs ${
                  isUser
                    ? 'bg-[#2563EB] text-white'
                    : 'border border-slate-200 bg-white text-[#0F172A]'
                }`}
              >
                <div className="flex items-center justify-between gap-4">
                  <div className="flex items-center gap-2">
                    <span
                      className={`text-[10px] font-bold uppercase ${
                        isUser ? 'text-blue-100' : 'text-[#7C3AED]'
                      }`}
                    >
                      {isUser ? 'You' : 'LearnAI'} · {msg.timestamp}
                    </span>
                    {!isUser && msg.id !== 'welcome' && (
                      <span className="rounded-md bg-violet-50 px-2 py-0.5 text-[10px] font-semibold text-[#7C3AED]">
                        {topic}
                      </span>
                    )}
                  </div>
                  {!isUser && (
                    <button
                      type="button"
                      onClick={() => void handleCopy(msg.id, msg.message)}
                      aria-label="Copy response"
                      className="text-slate-400 hover:text-slate-600"
                    >
                      {copiedId === msg.id ? (
                        <Check className="h-3.5 w-3.5 text-emerald-600" />
                      ) : (
                        <Copy className="h-3.5 w-3.5" />
                      )}
                    </button>
                  )}
                </div>

                {isUser || !formatted || !formatted.rest ? (
                  <p className="mt-1.5 whitespace-pre-wrap">{msg.message}</p>
                ) : (
                  <div className="mt-2 space-y-2">
                    <p className="font-medium text-[#0F172A]">{formatted.lead}</p>
                    <div className="rounded-xl border border-slate-100 bg-slate-50 px-3 py-2 text-slate-700">
                      {formatted.rest}
                    </div>
                  </div>
                )}
              </div>
            </div>
          )
        })}

        {sending && (
          <div className="flex items-center gap-2 text-xs text-slate-500">
            <Loader2 className="h-4 w-4 animate-spin text-[#7C3AED]" />
            <span>Generating response from LearnAI backend...</span>
          </div>
        )}

        {error && (
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
            {failedPrompt && (
              <button
                type="button"
                disabled={sending}
                onClick={handleRetryFailed}
                className="inline-flex items-center gap-1 rounded-lg bg-red-600 px-3 py-1 text-[11px] font-bold text-white hover:bg-red-700 disabled:opacity-50"
              >
                <RotateCcw className="h-3 w-3" />
                <span>Retry Query</span>
              </button>
            )}
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      {/* Quick Prompts & Composer */}
      <footer className="border-t border-slate-200 bg-white p-4">
        <div className="mb-3 flex flex-wrap gap-2">
          {QUICK_PROMPTS.map((prompt) => (
            <button
              key={prompt}
              type="button"
              disabled={sending}
              onClick={() => void sendPrompt(prompt)}
              className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-[11px] font-semibold text-slate-700 transition hover:border-violet-300 hover:bg-violet-50 hover:text-[#7C3AED] disabled:opacity-50"
            >
              {prompt}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit} className="flex items-center gap-2">
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask a question about UX, AI prompts, quizzes, or study habits..."
            className="flex-1 rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:bg-white"
          />
          <button
            type="submit"
            disabled={!input.trim() || sending}
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-[#2563EB] text-white transition hover:bg-blue-700 disabled:opacity-50"
          >
            <Send className="h-4 w-4" />
          </button>
        </form>
        <p className="mt-2 text-center text-[10px] text-slate-400">
          Prompts &amp; replies persist to MySQL (`POST ai/chat.php`). Thread is cached for this
          browser session; check course materials for authoritative details.
        </p>
      </footer>

      <ConfirmDialog
        open={confirmClearOpen}
        title="Clear chat thread?"
        description="This resets your visible session thread in this browser. Previously saved prompts remain stored in your database."
        confirmLabel="Clear Thread"
        variant="primary"
        onConfirm={handleClearThread}
        onCancel={() => setConfirmClearOpen(false)}
      />
    </div>
  )
}
