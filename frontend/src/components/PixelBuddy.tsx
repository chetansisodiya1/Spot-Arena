export interface BuddyPalette {
  main: string;
  dark: string;
  light: string;
}

/** Avatar colourways (`buddy:<id>`); `sky` is the PaperMarket brand buddy. */
export const BUDDY_PALETTES: Record<string, BuddyPalette> = {
  sky: { main: '#2b8fe8', dark: '#1b6fd6', light: '#7fd0ff' },
  grape: { main: '#8b5cf6', dark: '#6d28d9', light: '#c4b5fd' },
  lime: { main: '#65a30d', dark: '#4d7c0f', light: '#bef264' },
  sunset: { main: '#f97316', dark: '#c2410c', light: '#fdba74' },
  rose: { main: '#e11d48', dark: '#9f1239', light: '#fda4af' },
  mint: { main: '#14b8a6', dark: '#0f766e', light: '#99f6e4' },
  gold: { main: '#eab308', dark: '#a16207', light: '#fde68a' },
  ink: { main: '#334155', dark: '#0f172a', light: '#94a3b8' },
  ocean: { main: '#0284c7', dark: '#075985', light: '#7dd3fc' },
  berry: { main: '#c026d3', dark: '#86198f', light: '#f0abfc' },
  forest: { main: '#15803d', dark: '#14532d', light: '#86efac' },
  sand: { main: '#d6a35c', dark: '#a16207', light: '#fde68a' },
};

export type BuddyAccessory = 'none' | 'cap' | 'glasses' | 'crown' | 'headphones' | 'party' | 'beanie' | 'bow';

/** Pixel accessories drawn over the buddy (16×16 grid). */
function Accessory({ kind }: { kind: BuddyAccessory }) {
  const px = (x: number, y: number, w: number, h: number, fill: string) => <rect key={`${x}-${y}-${w}-${h}-${fill}`} x={x} y={y} width={w} height={h} fill={fill} />;
  switch (kind) {
    case 'cap':
      return <g>{[px(3, 1, 10, 2, '#111827'), px(4, 0, 8, 1, '#111827'), px(9, 3, 6, 1, '#111827'), px(7, 1, 2, 1, '#ef4444')]}</g>;
    case 'glasses':
      return <g>{[px(4, 5, 4, 1, '#111827'), px(4, 8, 4, 1, '#111827'), px(4, 5, 1, 4, '#111827'), px(7, 5, 1, 4, '#111827'), px(8, 5, 4, 1, '#111827'), px(8, 8, 4, 1, '#111827'), px(8, 5, 1, 4, '#111827'), px(11, 5, 1, 4, '#111827')]}</g>;
    case 'crown':
      return <g>{[px(4, 1, 8, 2, '#f5c518'), px(4, 0, 1, 1, '#f5c518'), px(7, 0, 2, 1, '#f5c518'), px(11, 0, 1, 1, '#f5c518'), px(7, 1, 2, 1, '#e11d48')]}</g>;
    case 'headphones':
      return <g>{[px(3, 0, 10, 1, '#111827'), px(2, 1, 1, 4, '#111827'), px(13, 1, 1, 4, '#111827'), px(1, 5, 2, 4, '#111827'), px(13, 5, 2, 4, '#111827')]}</g>;
    case 'party':
      return <g>{[px(7, 0, 2, 1, '#f472b6'), px(6, 1, 4, 1, '#f472b6'), px(5, 2, 6, 1, '#f472b6'), px(7, 1, 1, 1, '#fde047'), px(8, 2, 1, 1, '#fde047')]}</g>;
    case 'beanie':
      return <g>{[px(4, 0, 8, 1, '#f59e0b'), px(3, 1, 10, 2, '#f59e0b'), px(2, 3, 12, 1, '#b45309'), px(7, 0, 2, 1, '#fde68a')]}</g>;
    case 'bow':
      return <g>{[px(10, 0, 2, 3, '#ec4899'), px(13, 0, 2, 3, '#ec4899'), px(12, 1, 1, 1, '#9d174d')]}</g>;
    default:
      return null;
  }
}

interface Props {
  size?: number;
  className?: string;
  mood?: 'happy' | 'excited';
  palette?: BuddyPalette;
  accessory?: BuddyAccessory;
}

/** A tiny pixel-art trading buddy, drawn on a 16x16 grid. */
export default function PixelBuddy({ size = 56, className = '', mood = 'happy', palette = BUDDY_PALETTES.sky, accessory = 'none' }: Props) {
  const { main, dark, light } = palette;
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 16 16"
      shapeRendering="crispEdges"
      aria-hidden="true"
      className={className}
    >
      {/* ears */}
      <rect x="2" y="1" width="3" height="3" fill={dark} />
      <rect x="11" y="1" width="3" height="3" fill={dark} />
      <rect x="3" y="2" width="1" height="1" fill="#8ed44b" />
      <rect x="12" y="2" width="1" height="1" fill="#8ed44b" />
      {/* head */}
      <rect x="3" y="3" width="10" height="9" fill={main} />
      <rect x="2" y="4" width="12" height="7" fill={main} />
      <rect x="3" y="4" width="2" height="1" fill={light} />
      <rect x="11" y="10" width="2" height="1" fill={dark} />
      {/* eyes */}
      <rect x="5" y="6" width="2" height="2" fill="#ffffff" />
      <rect x="9" y="6" width="2" height="2" fill="#ffffff" />
      <rect x={mood === 'excited' ? 5 : 6} y="6" width="1" height="1" fill="#173049" />
      <rect x={mood === 'excited' ? 9 : 10} y="6" width="1" height="1" fill="#173049" />
      {/* cheeks */}
      <rect x="4" y="8" width="1" height="1" fill="#ff8b6b" />
      <rect x="11" y="8" width="1" height="1" fill="#ff8b6b" />
      {/* smile */}
      <rect x="7" y="9" width="2" height="1" fill="#173049" />
      {/* body + arms */}
      <rect x="5" y="12" width="6" height="3" fill={main} />
      <rect x="3" y={mood === 'excited' ? '11' : '13'} width="2" height="2" fill={dark} />
      <rect x="11" y={mood === 'excited' ? '11' : '13'} width="2" height="2" fill={dark} />
      <Accessory kind={accessory} />
    </svg>
  );
}
