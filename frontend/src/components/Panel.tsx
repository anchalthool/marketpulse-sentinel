import type { ReactNode } from 'react'

interface PanelProps {
  title: string
  children: ReactNode
  className?: string
}

export default function Panel({
  title,
  children,
  className = '',
}: PanelProps) {
  return (
    <section
      className={`rounded-xl border border-slate-800
                  bg-[#111827] p-6 ${className}`}
    >
      <h2 className="mb-5 font-semibold text-white">
        {title}
      </h2>

      {children}
    </section>
  )
}