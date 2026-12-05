import { create } from 'zustand';

const api = (path: string, method = 'GET') =>
  fetch(`/api/proxy/api/v1/watchlist${path}`, { method, headers: { 'X-Requested-With': 'XMLHttpRequest' } });

interface WatchlistState {
  symbols: string[];
  loaded: boolean;
  load: () => Promise<void>;
  toggle: (symbol: string) => Promise<void>;
  has: (symbol: string) => boolean;
}

/** The user's watchlist, stored on the server so it follows the account across devices.
 *  Toggles are optimistic and roll back if the server rejects them. */
export const useWatchlist = create<WatchlistState>((set, get) => ({
  symbols: [],
  loaded: false,
  load: async () => {
    try {
      const response = await api('');
      if (response.ok) set({ symbols: (await response.json()) as string[], loaded: true });
    } catch {
      /* keep what we have */
    }
  },
  has: (symbol) => get().symbols.includes(symbol),
  toggle: async (symbol) => {
    const before = get().symbols;
    const watching = before.includes(symbol);
    set({ symbols: watching ? before.filter((s) => s !== symbol) : [...before, symbol] });
    try {
      const response = await api(`/${encodeURIComponent(symbol)}`, watching ? 'DELETE' : 'PUT');
      if (!response.ok) throw new Error(String(response.status));
      set({ symbols: (await response.json()) as string[] });
    } catch {
      set({ symbols: before });
    }
  },
}));
