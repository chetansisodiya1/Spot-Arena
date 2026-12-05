import { cookies } from 'next/headers';
import { redirect } from 'next/navigation';
import Dashboard from '@/components/Dashboard';
import { SESSION_COOKIE, readSession } from '@/lib/session';

export const dynamic = 'force-dynamic';

/** Shared shell for every app section. The middleware already gates these routes; this server-side
 *  check is defense in depth so the dashboard can never render without a valid session. */
export default async function AppLayout({ children }: { children: React.ReactNode }): Promise<React.ReactElement> {
  const session = await readSession((await cookies()).get(SESSION_COOKIE)?.value);
  if (!session) redirect('/api/auth/login');
  return <Dashboard>{children}</Dashboard>;
}
