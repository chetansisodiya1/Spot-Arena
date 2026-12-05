import { defineCloudflareConfig } from '@opennextjs/cloudflare';

// Defaults: no persistent incremental cache. The app is fully dynamic (every signed-in page reads
// the session), and the only cached fetches (landing-page tickers) are cheap to redo.
export default defineCloudflareConfig();
