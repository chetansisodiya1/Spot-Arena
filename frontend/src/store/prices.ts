import { useMemo } from 'react';
import { create } from 'zustand';
import type { DepthView, FeedStatus, Ticker, TradeView } from '@papermarket/shared';

/** Featured markets: the default ticker strip and always-live order books. Every other listed
 *  market comes from the API snapshot (~400 USDT pairs). */
export const SYMBOLS = ['BTC', 'ETH', 'SOL', 'BNB', 'XRP', 'DOGE', 'ADA', 'AVAX'] as const;

export const SYMBOL_NAMES: Record<string, string> = {
  BTC: 'Bitcoin', ETH: 'Ethereum', SOL: 'Solana', BNB: 'BNB',
  XRP: 'XRP', DOGE: 'Dogecoin', ADA: 'Cardano', AVAX: 'Avalanche',
};

/** Events accumulated between flushes. Only the latest tick/depth per symbol matters. */
export interface StreamBatch {
  ticks: Record<string, Ticker>;
  depth: Record<string, DepthView>;
  trades: TradeView[];
}

interface PriceState {
  tickers: Record<string, Ticker>;
  /** Every listed symbol, most-traded first, from the last snapshot. */
  order: string[];
  previousPrices: Record<string, number>;
  history: Record<string, number[]>;
  status: FeedStatus;
  depth: Record<string, DepthView>;
  trades: Record<string, TradeView[]>;
  /** Applies many stream events as a single store update (one re-render per flush). */
  applyBatch: (batch: StreamBatch) => void;
  setStatus: (status: FeedStatus) => void;
  setAll: (tickers: Ticker[]) => void;
}

const MAX_HISTORY = 48;
const MAX_TRADES = 50;

export const usePriceStore = create<PriceState>((set) => ({
  tickers: {},
  order: [],
  previousPrices: {},
  history: {},
  status: { source: 'binance', stale: true, lastTickAt: null },
  depth: {},
  trades: {},
  applyBatch: ({ ticks, depth, trades }) =>
    set((state) => {
      const next: Partial<PriceState> = {};

      const tickList = Object.values(ticks);
      if (tickList.length) {
        const tickers = { ...state.tickers };
        const previousPrices = { ...state.previousPrices };
        const history = { ...state.history };
        for (const ticker of tickList) {
          const previous = state.tickers[ticker.symbol]?.price;
          if (previous !== undefined && previous !== ticker.price) previousPrices[ticker.symbol] = previous;
          const trail = history[ticker.symbol] ?? [];
          if (trail[trail.length - 1] !== ticker.price) history[ticker.symbol] = [...trail, ticker.price].slice(-MAX_HISTORY);
          // Streamed updates are compact (no name/icon): merge into what the snapshot gave us.
          tickers[ticker.symbol] = { ...state.tickers[ticker.symbol], ...ticker };
        }
        Object.assign(next, { tickers, previousPrices, history });
      }

      if (Object.keys(depth).length) next.depth = { ...state.depth, ...depth };

      if (trades.length) {
        const bySymbol = { ...state.trades };
        for (const trade of trades) {
          const list = bySymbol[trade.symbol] ?? [];
          if (list.some((item) => item.id === trade.id)) continue;
          bySymbol[trade.symbol] = [trade, ...list].slice(0, MAX_TRADES);
        }
        next.trades = bySymbol;
      }

      return next;
    }),
  setStatus: (status) => set({ status }),
  setAll: (tickers) =>
    set((state) => ({
      tickers: Object.fromEntries(tickers.map((ticker) => [ticker.symbol, { ...state.tickers[ticker.symbol], ...ticker }])),
      order: tickers.map((ticker) => ticker.symbol),
      history: Object.fromEntries(tickers.map((ticker) => [ticker.symbol, state.history[ticker.symbol] ?? [ticker.price]])),
    })),
}));

/** One market's live ticker. Components subscribe individually so a price change only re-renders them. */
export function useTicker(symbol: string): Ticker | undefined {
  return usePriceStore((s) => s.tickers[symbol]);
}

/** Rows for the ticker strip (featured or favourite markets). Subscribing here keeps price ticks
 *  out of the app shell. */
export function useMarketRows(symbols: readonly string[] = SYMBOLS) {
  const tickers = usePriceStore((s) => s.tickers);
  const previousPrices = usePriceStore((s) => s.previousPrices);
  const history = usePriceStore((s) => s.history);
  const key = symbols.join(',');
  return useMemo(
    () => symbols.map((symbol, index) => ({
      symbol,
      index,
      ticker: tickers[symbol],
      previous: previousPrices[symbol],
      points: history[symbol] ?? [],
    })),
    [tickers, previousPrices, history, key],
  );
}

/** Symbols of every listed market, most-traded first (snapshot order). Stable between snapshots. */
export function useMarketSymbols(): string[] {
  return usePriceStore((s) => s.order);
}
