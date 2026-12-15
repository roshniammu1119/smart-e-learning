import { Sparkles } from 'lucide-react'

interface AppLogoProps {
  compact?: boolean
}

export function AppLogo({ compact = false }: AppLogoProps) {
  return (
    <div className="inline-flex items-center gap-2.5">
      <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-white shadow-sm">
        <Sparkles className="h-5 w-5" />
      </div>
      {!compact && (
        <span className="text-lg font-bold tracking-tight text-[#0F172A]">
          Learn<span className="text-[#2563EB]">AI</span>
        </span>
      )}
    </div>
  )
}
