import type { LucideIcon } from 'lucide-react'

interface MetricCardProps {
  title: string
  value: string | number
  subtitle?: string
  icon: LucideIcon
  color?: string
}

export default function MetricCard({
  title,
  value,
  subtitle,
  icon: Icon,
  color = 'text-cyan-400',
}: MetricCardProps) {

  return (
    <div className="rounded-xl border border-slate-800
                    bg-[#111827] p-5">

      <div className="flex items-center justify-between">
        <span className="text-sm text-slate-400">
          {title}
        </span>

        <Icon size={20} className={color} />
      </div>

      <div className="mt-4 text-3xl font-semibold
                      tabular-nums text-white">
        {value}
      </div>

      {subtitle && (
        <p className="mt-2 text-xs text-slate-500">
          {subtitle}
        </p>
      )}

    </div>
  )
}