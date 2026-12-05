import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { VIEW_LABEL, enabledViews, isEnabledView } from '@/lib/routes';

export const dynamicParams = false;

export function generateStaticParams(): { section: string }[] {
  return enabledViews().map((section) => ({ section }));
}

export async function generateMetadata({ params }: { params: Promise<{ section: string }> }): Promise<Metadata> {
  const { section } = await params;
  return { title: isEnabledView(section) ? `${VIEW_LABEL[section]} · PaperMarket` : 'PaperMarket' };
}

/** The shell (app layout) renders the section from the URL; this page only validates the route. */
export default async function SectionPage({ params }: { params: Promise<{ section: string }> }): Promise<null> {
  const { section } = await params;
  if (!isEnabledView(section)) notFound();
  return null;
}
