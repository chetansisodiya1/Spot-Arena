import type { Config } from 'tailwindcss';

/** Every color resolves to a CSS variable (RGB channels) so light/dark themes swap at runtime
 *  and opacity modifiers like `bg-up/10` keep working. Values live in globals.css. */
const token = (name: string) => `rgb(var(--${name}) / <alpha-value>)`;

const config: Config = {
  content: ['./src/**/*.{ts,tsx}'],
  darkMode: ['selector', '[data-theme="dark"]'],
  theme: {
    extend: {
      colors: {
        frame: token('frame'),
        surface: token('surface'),
        panel: token('panel'),
        panel2: token('panel2'),
        border: token('border'),
        borderlight: token('borderlight'),
        rail: token('rail'),
        brand: token('brand'),
        up: token('up'),
        down: token('down'),
        accent: token('brand'),
        onaccent: token('onaccent'),
        muted: token('muted'),
        ink: token('ink'),
        inksoft: token('inksoft'),
        faint: token('faint'),
        sky: token('brand'),
        lime: token('up'),
        lavender: token('lavender'),
        coral: token('down'),
        gold: token('gold'),
      },
      fontFamily: {
        sans: ['var(--font-sans)', 'ui-sans-serif', 'system-ui', '-apple-system', 'Segoe UI', 'sans-serif'],
        display: ['var(--font-sans)', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        brand: ['var(--font-brand)', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        mono: ['var(--font-mono)', 'ui-monospace', 'SFMono-Regular', 'Menlo', 'monospace'],
      },
      borderRadius: {
        card: '22px',
        canvas: '28px',
      },
      boxShadow: {
        panel: 'var(--shadow-panel)',
        pill: 'var(--shadow-soft)',
        glow: '0 0 0 1px rgb(var(--brand) / 0.4), 0 10px 30px -12px rgb(var(--brand) / 0.5)',
        up: '0 10px 24px -12px rgb(var(--up) / 0.6)',
        down: '0 10px 24px -12px rgb(var(--down) / 0.6)',
        brand: '0 10px 24px -10px rgb(var(--brand) / 0.65)',
        pop: 'var(--shadow-pop)',
      },
      backgroundImage: {
        'grad-panel': 'none',
        'grad-brand': 'linear-gradient(135deg, rgb(var(--brand)), rgb(var(--brand-deep)))',
        'grad-gold': 'linear-gradient(135deg, rgb(var(--gold)), rgb(var(--gold) / 0.8))',
        'grad-sky': 'linear-gradient(135deg, rgb(var(--brand)), rgb(var(--brand-deep)))',
      },
      keyframes: {
        flashUp: {
          '0%': { backgroundColor: 'rgb(var(--up) / 0.16)' },
          '100%': { backgroundColor: 'transparent' },
        },
        flashDown: {
          '0%': { backgroundColor: 'rgb(var(--down) / 0.16)' },
          '100%': { backgroundColor: 'transparent' },
        },
        fadeIn: {
          from: { opacity: '0', transform: 'translateY(6px)' },
          to: { opacity: '1', transform: 'translateY(0)' },
        },
        slideIn: {
          from: { opacity: '0', transform: 'translateY(8px) scale(0.98)' },
          to: { opacity: '1', transform: 'translateY(0) scale(1)' },
        },
        drawerIn: {
          from: { transform: 'translateX(-104%)' },
          to: { transform: 'translateX(0)' },
        },
        sheetIn: {
          from: { transform: 'translateY(100%)' },
          to: { transform: 'translateY(0)' },
        },
        scaleIn: {
          from: { opacity: '0', transform: 'scale(0.97)' },
          to: { opacity: '1', transform: 'scale(1)' },
        },
        shimmer: {
          '100%': { transform: 'translateX(100%)' },
        },
      },
      animation: {
        'flash-up': 'flashUp 800ms ease-out',
        'flash-down': 'flashDown 800ms ease-out',
        'fade-in': 'fadeIn 320ms cubic-bezier(0.2, 0.8, 0.2, 1) both',
        'slide-in': 'slideIn 260ms cubic-bezier(0.2, 0.8, 0.2, 1) both',
        'drawer-in': 'drawerIn 280ms cubic-bezier(0.2, 0.8, 0.2, 1) both',
        'scale-in': 'scaleIn 200ms cubic-bezier(0.2, 0.8, 0.2, 1) both',
        'sheet-in': 'sheetIn 300ms cubic-bezier(0.2, 0.8, 0.2, 1) both',
        shimmer: 'shimmer 1.6s infinite',
      },
    },
  },
  plugins: [],
};

export default config;
