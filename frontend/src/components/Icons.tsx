/** Minimal 1.5px-stroke icon set (24px grid) used across the shell. */type IconProps = { size?: number; className?: string };

function Svg({ size = 18, className = '', children }: IconProps & { children: React.ReactNode }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.6}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      {children}
    </svg>
  );
}

export const SearchIcon = (p: IconProps) => (
  <Svg {...p}><circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" /></Svg>
);
export const SunIcon = (p: IconProps) => (
  <Svg {...p}><circle cx="12" cy="12" r="4" /><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" /></Svg>
);
export const MoonIcon = (p: IconProps) => (
  <Svg {...p}><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z" /></Svg>
);
export const DensityIcon = (p: IconProps) => (
  <Svg {...p}><path d="M4 6h16M4 12h16M4 18h16" /></Svg>
);
export const RefreshIcon = (p: IconProps) => (
  <Svg {...p}><path d="M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7" /></Svg>
);
export const LogoutIcon = (p: IconProps) => (
  <Svg {...p}><path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3M10 17l-5-5 5-5M5 12h11" /></Svg>
);
export const ArrowUpRight = (p: IconProps) => (
  <Svg {...p}><path d="M7 17 17 7M8 7h9v9" /></Svg>
);
export const ArrowDownRight = (p: IconProps) => (
  <Svg {...p}><path d="M7 7l10 10M17 8v9H8" /></Svg>
);
export const CloseIcon = (p: IconProps) => (
  <Svg {...p}><path d="M6 6l12 12M18 6 6 18" /></Svg>
);
export const CheckIcon = (p: IconProps) => (
  <Svg {...p}><path d="m5 12 5 5L20 7" /></Svg>
);
export const AlertIcon = (p: IconProps) => (
  <Svg {...p}><path d="M12 8v5M12 16.5v.01" /><circle cx="12" cy="12" r="9" /></Svg>
);
export const InfoIcon = (p: IconProps) => (
  <Svg {...p}><path d="M12 11v5M12 7.5v.01" /><circle cx="12" cy="12" r="9" /></Svg>
);
export const ChevronRight = (p: IconProps) => (
  <Svg {...p}><path d="m9 6 6 6-6 6" /></Svg>
);

export const ChartIcon = (p: IconProps) => (
  <Svg {...p}><path d="M4 19h16M7 15l3-4 3 2 4-6" /></Svg>
);
export const LayersIcon = (p: IconProps) => (
  <Svg {...p}><path d="m12 4 8 4-8 4-8-4 8-4Z" /><path d="m4 12 8 4 8-4M4 16l8 4 8-4" /></Svg>
);
export const ClockIcon = (p: IconProps) => (
  <Svg {...p}><circle cx="12" cy="12" r="8.5" /><path d="M12 7.5V12l3 2" /></Svg>
);
export const SparkIcon = (p: IconProps) => (
  <Svg {...p}><path d="M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5 18 18M6 18l2.5-2.5M15.5 8.5 18 6" /></Svg>
);
export const BotIcon = (p: IconProps) => (
  <Svg {...p}><rect x="4.5" y="8" width="15" height="11" rx="3" /><path d="M12 4v4M9.5 13v1M14.5 13v1" /></Svg>
);
export const CoinsIcon = (p: IconProps) => (
  <Svg {...p}><ellipse cx="9" cy="7" rx="5.5" ry="2.5" /><path d="M3.5 7v5c0 1.4 2.5 2.5 5.5 2.5M3.5 12v5c0 1.4 2.5 2.5 5.5 2.5" /><ellipse cx="15" cy="13" rx="5.5" ry="2.5" /><path d="M9.5 13v5c0 1.4 2.5 2.5 5.5 2.5s5.5-1.1 5.5-2.5v-5" /></Svg>
);
export const WalletIcon = (p: IconProps) => (
  <Svg {...p}><rect x="3.5" y="6" width="17" height="13" rx="2.5" /><path d="M3.5 10h17M16 14.5h1" /></Svg>
);
export const UsersIcon = (p: IconProps) => (
  <Svg {...p}><circle cx="9" cy="9" r="3.2" /><path d="M3.5 19c.6-3 2.8-4.5 5.5-4.5s4.9 1.5 5.5 4.5" /><path d="M15.5 6.2a3 3 0 0 1 0 5.6M17.5 14.8c1.5.6 2.6 2 3 4.2" /></Svg>
);
export const BellIcon = (p: IconProps) => (
  <Svg {...p}><path d="M6.5 16.5V11a5.5 5.5 0 0 1 11 0v5.5l1.5 1.5H5l1.5-1.5Z" /><path d="M10 20.5a2 2 0 0 0 4 0" /></Svg>
);
export const TrophyIcon = (p: IconProps) => (
  <Svg {...p}><path d="M8 4h8v5a4 4 0 0 1-8 0V4Z" /><path d="M8 6H5a3 3 0 0 0 3 4M16 6h3a3 3 0 0 1-3 4M12 13v3M8.5 20h7M10 16h4v4h-4z" /></Svg>
);
export const GlobeIcon = (p: IconProps) => (
  <Svg {...p}><circle cx="12" cy="12" r="8.5" /><path d="M3.5 12h17M12 3.5c2.4 2.6 3.5 5.4 3.5 8.5s-1.1 5.9-3.5 8.5c-2.4-2.6-3.5-5.4-3.5-8.5s1.1-5.9 3.5-8.5Z" /></Svg>
);
export const PieIcon = (p: IconProps) => (
  <Svg {...p}><path d="M12 3.5v8.5h8.5A8.5 8.5 0 1 1 12 3.5Z" /><path d="M15 3.8A8.5 8.5 0 0 1 20.2 9H15V3.8Z" /></Svg>
);
export const StarIcon = ({ filled, ...p }: IconProps & { filled?: boolean }) => (
  <svg width={p.size ?? 16} height={p.size ?? 16} viewBox="0 0 24 24" fill={filled ? 'currentColor' : 'none'} stroke="currentColor" strokeWidth={1.6} strokeLinejoin="round" aria-hidden="true" className={p.className}>
    <path d="m12 3.6 2.6 5.3 5.8.8-4.2 4.1 1 5.8-5.2-2.7-5.2 2.7 1-5.8-4.2-4.1 5.8-.8L12 3.6Z" />
  </svg>
);
export const ConvertIcon = (p: IconProps) => (
  <Svg {...p}><path d="M4 8h13l-3.5-3.5M20 16H7l3.5 3.5" /></Svg>
);
export const QuestIcon = (p: IconProps) => (
  <Svg {...p}><path d="M5 21V4M5 4h11l-2 4 2 4H5" /></Svg>
);
export const MenuIcon = (p: IconProps) => (
  <Svg {...p}><path d="M4 7h16M4 12h16M4 17h10" /></Svg>
);
export const ArrowRight = (p: IconProps) => (
  <Svg {...p}><path d="M5 12h14M13 6l6 6-6 6" /></Svg>
);
export const PlusIcon = (p: IconProps) => (
  <Svg {...p}><path d="M12 5v14M5 12h14" /></Svg>
);

/** Spot Arena brand glyph: a capsule outline with a rising market line. */
export function LogoGlyph({ size = 32, className = '', color = 'currentColor' }: { size?: number; className?: string; color?: string }) {
  return (
    <svg
      width={size}
      height={Math.round(size * 0.66)}
      viewBox="0 0 48 32"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <rect x="2" y="2" width="44" height="28" rx="14" stroke={color} strokeWidth="3" />
      <path d="M11 21l7-6 6 3 9-9" stroke="#e7051b" strokeWidth="3.4" strokeLinecap="round" strokeLinejoin="round" />
      <circle cx="35" cy="8.5" r="3.6" fill="#e7051b" />
    </svg>
  );
}

/** Brand mark tile used across the navigation and app chrome. */
export function LogoMark({ size = 32, tone = 'tile', className = '' }: {
  size?: number;
  mood?: 'happy' | 'excited';
  tone?: 'tile' | 'plain';
  className?: string;
}) {
  if (tone === 'plain') return <LogoGlyph size={size} className={className} />;
  return (
    <span
      className={`flex shrink-0 items-center justify-center rounded-[10px] bg-white text-[#0b0b0c] shadow-[inset_0_0_0_1px_rgba(0,0,0,0.06)] ${className}`}
      style={{ width: size, height: size }}
    >
      <LogoGlyph size={Math.round(size * 0.66)} />
    </span>
  );
}

/** Horizontal brand lockup: glyph + SPOT / ARENA wordmark. */
export function BrandLockup({ size = 46, wordmark = true, className = '' }: {
  size?: number;
  wordmark?: boolean;
  className?: string;
}) {
  return (
    <span className={`inline-flex items-center gap-3 ${className}`}>
      <LogoGlyph size={size} />
      {wordmark && (
        <span className="flex flex-col items-start leading-none">
          <span className="font-display text-[26px] font-extrabold uppercase tracking-[-0.04em]">SPOT</span>
          <span className="mt-0.5 text-[11px] font-bold uppercase tracking-[0.42em] text-muted">ARENA</span>
        </span>
      )}
    </span>
  );
}
