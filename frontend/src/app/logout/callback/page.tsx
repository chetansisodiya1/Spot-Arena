import Link from 'next/link';

function CheckIcon(): React.ReactElement {
  return (
    <svg
      viewBox="0 0 24 24"
      className="h-7 w-7"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.5"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M20 6 9 17l-5-5" />
    </svg>
  );
}

export default function LogoutCallback(): React.ReactElement {
  return (
    <main className="flex min-h-screen items-center justify-center bg-gradient-to-b from-surface/80 via-surface/60 to-surface/80 min-h-screen overflow-hidden">
      <div className="relative max-w-md w-full max-h-[80vh] overflow-hidden">
        {/* Abstract background elements */}
        <div className="absolute inset-0 overflow-hidden">
          <div className="absolute top-0 left-0 w-full h-1/2 bg-[var(--brand)] opacity-5 rotate-6 -translate-x-1/2 -translate-y-1/2 rounded-full blur-lg"></div>
          <div className="absolute bottom-0 right-0 w-full h-1/2 bg-[var(--down)] opacity-5 rotate-6 -translate-x-1/2 -translate-y-1/2 rounded-full blur-lg"></div>
        </div>

        <div className="relative mx-auto w-full max-w-screen-sm">
          <div className="bg-white/80 backdrop-blur-xl border2 border-border/50 rounded-2xl p-6 sm:p-8 shadow-2xl overflow-hidden">
            <div className="text-center">
              <span className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-up/10 text-up">
                <CheckIcon />
              </span>
              <p className="mt-4 text-xs font-semibold uppercase tracking-[0.2em] text-[var(--brand)]">PaperMarket</p>
              <h1 className="mt-2 text-xl font-display font-semibold leading-tight tracking-tight">Signed out</h1>
              <p className="mt-2 text-base text-[var(--muted)] leading-relaxed">
                Your PaperMarket session has been cleared. Sign in again to keep trading.
              </p>
            </div>

            <div className="mt-6 space-y-3">
              <Link
                href="/login"
                className="flex h-14 w-full items-center justify-center rounded-full bg-rail text-sm font-semibold text-white transition-colors hover:bg-black focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand"
              >
                Sign in again
              </Link>

              <p className="text-center text-xs text-[var(--muted)]">
                <Link href="/" className="underline underline-offset-2">Back to home</Link>
              </p>
            </div>
          </div>
        </div>
      </div>
    </main>
  );
}
