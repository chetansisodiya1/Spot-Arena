import type { Metadata, Viewport } from 'next';
import ErrorBoundary from '@/components/ErrorBoundary';
import { DM_Mono, DM_Sans, Space_Grotesk } from 'next/font/google';
import './globals.css';

// Self-hosted at build time: no render-blocking request to Google Fonts on page load.
const sans = DM_Sans({ subsets: ['latin'], axes: ['opsz'], variable: '--font-sans', display: 'swap' });
const mono = DM_Mono({ subsets: ['latin'], weight: ['400', '500'], variable: '--font-mono', display: 'swap' });
const brand = Space_Grotesk({ subsets: ['latin'], weight: ['700'], variable: '--font-brand', display: 'swap' });

export const metadata: Metadata = {
  title: 'Spot Arena — live crypto, fake money',
  description: 'Practice crypto trading with live prices and fake money.',
  manifest: '/manifest.webmanifest',
  icons: {
    icon: [{ url: '/icon.svg', type: 'image/svg+xml' }],
    shortcut: '/icon.svg',
    apple: '/icon.svg',
  },
  appleWebApp: { capable: true, title: 'Spot Arena', statusBarStyle: 'black-translucent' },
};

export const viewport: Viewport = {
  themeColor: '#e5e5e5',
  // Lets the app draw under the iPhone notch and home bar; safe-area insets keep content clear.
  viewportFit: 'cover',
};

// Runs before paint so the stored (or system) theme is applied without a flash.
const THEME_BOOT = `try{var t=localStorage.getItem('sa-theme');if(t!=='light'&&t!=='dark'){t='light'}document.documentElement.dataset.theme=t;if(localStorage.getItem('sa-compact')==='1')document.documentElement.classList.add('compact')}catch(e){document.documentElement.dataset.theme='light'}`;

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={`${sans.variable} ${mono.variable} ${brand.variable}`} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: THEME_BOOT }} />
      </head>
      <body>
        <ErrorBoundary>{children}</ErrorBoundary>
        <script
          dangerouslySetInnerHTML={{
            __html: `if('serviceWorker' in navigator){window.addEventListener('load',()=>navigator.serviceWorker.register('/sw.js').catch(()=>{}))}`,
          }}
        />
      </body>
    </html>
  );
}
