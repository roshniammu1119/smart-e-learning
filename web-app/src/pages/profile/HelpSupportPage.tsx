import { useState } from 'react'
import { ChevronDown, ChevronUp, HelpCircle, Mail } from 'lucide-react'

const FAQS = [
  {
    question: 'How do AI recommendations work?',
    answer:
      'LearnAI scores courses across your saved interests, skill level, active course enrollments, and course quality metrics using the PHP recommendation engine.',
  },
  {
    question: 'How do I update my profile photo permanently?',
    answer:
      'Go to Profile > Edit Picture, choose a JPG, PNG, or WEBP image (up to 5 MB), and click Save Photo. It is uploaded directly to your server profile.',
  },
  {
    question: 'How do I reset my password if forgotten?',
    answer:
      'On Sign In, click Forgot password?, enter your registered email to verify your account, and set a new password.',
  },
  {
    question: 'Are my course progress, notes, and quiz results synced with Android?',
    answer:
      'Yes. This React web app connects directly to the same PHP backend and MySQL database used by the Android application.',
  },
] as const

export function HelpSupportPage() {
  const [openIndex, setOpenIndex] = useState<number | null>(0)

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <section className="rounded-2xl bg-[#2563EB] p-6 text-white">
        <div className="inline-flex items-center gap-1.5 text-xs font-bold text-blue-100 uppercase">
          <HelpCircle className="h-4 w-4" />
          <span>Help &amp; Support</span>
        </div>
        <h1 className="mt-2 text-2xl font-bold">We&apos;re here to help!</h1>
        <p className="mt-1 text-sm text-blue-100">
          Have questions about courses, AI recommendations, or your account?
        </p>
        <a
          href="mailto:support@learnai.app"
          className="mt-4 inline-flex items-center gap-2 rounded-xl bg-blue-700 px-4 py-2.5 text-xs font-bold text-white hover:bg-blue-800"
        >
          <Mail className="h-4 w-4" />
          <span>support@learnai.app</span>
        </a>
      </section>

      <section className="space-y-3">
        <h2 className="text-xs font-bold tracking-wider text-slate-400 uppercase">
          Frequently Asked Questions
        </h2>
        {FAQS.map((faq, idx) => {
          const isOpen = openIndex === idx
          return (
            <div key={faq.question} className="rounded-2xl border border-slate-200 bg-white">
              <button
                type="button"
                onClick={() => setOpenIndex(isOpen ? null : idx)}
                className="flex w-full items-center justify-between p-5 text-left text-sm font-bold text-[#0F172A]"
              >
                <span>{faq.question}</span>
                {isOpen ? (
                  <ChevronUp className="h-4 w-4 text-[#2563EB]" />
                ) : (
                  <ChevronDown className="h-4 w-4 text-slate-400" />
                )}
              </button>
              {isOpen && (
                <div className="border-t border-slate-100 px-5 py-4 text-xs leading-relaxed text-slate-600">
                  {faq.answer}
                </div>
              )}
            </div>
          )
        })}
      </section>
    </div>
  )
}
