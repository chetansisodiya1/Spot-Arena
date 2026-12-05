import type { NextConfig } from 'next';

const nextConfig: NextConfig = {
  reactStrictMode: true,
  poweredByHeader: false,
  // Lets a second build (e.g. an e2e run) coexist with `next dev` without clobbering .next.
  distDir: process.env.NEXT_DIST_DIR || '.next',
  images: { remotePatterns: [{ protocol: 'https', hostname: 'bin.bnbstatic.com' }] },
  async redirects() {
    // "Positions" was renamed "Portfolio" (exchange convention: portfolio = whole account).
    return [
      { source: '/positions', destination: '/portfolio', permanent: true },
      // Leaderboard only exists when social features are built in.
      { source: '/compete', destination: process.env.NEXT_PUBLIC_SOCIAL_ENABLED === 'true' ? '/leaderboard' : '/trade', permanent: false },
      // Automate and Earn are paused for now.
      { source: '/automate', destination: '/trade', permanent: false },
      { source: '/earn', destination: '/trade', permanent: false },
    ];
  },
};

export default nextConfig;
