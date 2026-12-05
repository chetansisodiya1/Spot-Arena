import type { ReactNode } from 'react';

interface Props {
  chip?: ReactNode;
  title: ReactNode;
  /** Second line, rendered in muted grey for the two-tone headline. */
  subtitle?: ReactNode;
  lead?: ReactNode;
  aside?: ReactNode;
}

export default function PageHeading({ chip, title, subtitle, lead, aside }: Props) {
  return (
    <section className="relative animate-fade-in pt-2 sm:pt-4">
      <div className="pointer-events-none absolute -right-10 -top-24 hidden h-64 w-[55%] halftone sm:block" aria-hidden />
      <div className="relative flex flex-col gap-5 sm:gap-8 lg:flex-row lg:items-end lg:justify-between">
        <div className="min-w-0">
          {/* Phones: the tab bar already says where you are, so the chip goes and the headline shrinks. */}
          {chip && <div className="mb-5 hidden sm:block">{chip}</div>}
          <h1 className="display text-[30px] text-ink sm:text-[52px] xl:text-[60px]">
            {title}
            {subtitle && (
              <>
                <br />
                <span className="text-faint">{subtitle}</span>
              </>
            )}
          </h1>
          {lead && <p className="mt-2.5 max-w-xl text-[14.5px] leading-relaxed text-inksoft sm:mt-5 sm:text-[17px]">{lead}</p>}
        </div>
        {aside}
      </div>
    </section>
  );
}

export function HeadingChip({ children, count }: { children: ReactNode; count?: ReactNode }) {
  return (
    <span className="inline-flex items-center gap-2 rounded-full border border-border bg-panel py-1 pl-1 pr-3 text-[13px] font-medium text-inksoft shadow-pill">
      <span className="flex h-6 w-6 items-center justify-center rounded-full bg-brand/10 text-brand">
        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" aria-hidden><path d="M12 5v14M5 12h14" /></svg>
      </span>
      {children}
      {count !== undefined && <span className="font-bold text-ink">{count}</span>}
    </span>
  );
}

/** goated-style metric tile: large number, quiet label. */
export function StatTile({ value, label, note, tone }: { value: ReactNode; label: string; note?: string; tone?: 'up' | 'down' }) {
  return (
    <div className="panel flex min-h-[112px] flex-col justify-between p-4 sm:min-h-[124px] sm:p-5">
      <div className={`display num text-[21px] leading-none sm:text-[30px] ${tone === 'up' ? 'text-up' : tone === 'down' ? 'text-down' : 'text-ink'}`}>
        {value ?? <span className="skeleton inline-block h-8 w-28" />}
      </div>
      <div className="mt-3">
        <div className="text-[13.5px] font-semibold text-inksoft">{label}</div>
        {note && <div className="mt-1 text-xs text-faint">{note}</div>}
      </div>
    </div>
  );
}
