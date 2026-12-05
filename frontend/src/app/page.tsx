import { cookies } from 'next/headers';
import { redirect } from 'next/navigation';
import Landing from '@/components/landing/Landing';
import { COOKIE_SESSION, unseal } from '@/lib/auth';
import { fetchPublicMarkets } from '@/lib/market-public';
import { HOME_ROUTE } from '@/lib/routes';

export const dynamic = 'force-dynamic';

/** Signed-in visitors go to the app; everyone else gets the landing page. */
export default async function Home({
  searchParams,
}: {
  searchParams: Promise<{ authError?: string }>;
}): Promise<React.ReactElement> {
  const session = await unseal<{ expiresAt: number }>((await cookies()).get(COOKIE_SESSION)?.value);
  if (session && session.expiresAt > Date.now()) redirect(HOME_ROUTE);

  const [{ authError }, markets] = await Promise.all([searchParams, fetchPublicMarkets()]);
  return <Landing initialTickers={markets.tickers} marketCount={markets.count} authError={authError ?? null} />;
}
