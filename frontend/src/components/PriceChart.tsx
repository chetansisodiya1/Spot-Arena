'use client';

import { memo, useEffect, useRef, useState } from 'react';
import type { DeepPartial, IChartApi, ISeriesApi, ChartOptions, CandlestickSeriesPartialOptions, UTCTimestamp } from 'lightweight-charts';
import type { Candle } from '@papermarket/shared';
import { usePriceStore } from '@/store/prices';
import { compact, money, priceDigits } from '@/lib/format';
import { bollinger, movingAverage } from '@/lib/indicators';
import { tokenColor, useTheme } from '@/lib/theme';
import CoinIcon from './CoinIcon';
import MarketMicrostructure from './MarketMicrostructure';

function chartTheme(): DeepPartial<ChartOptions> {
  const grid = tokenColor('border', 0.6);
  return {
    layout: { background: { color: 'transparent' }, textColor: tokenColor('muted'), fontFamily: typeof document !== 'undefined' ? getComputedStyle(document.body).fontFamily : 'sans-serif', fontSize: 11, attributionLogo: false },
    grid: { vertLines: { visible: false }, horzLines: { color: grid } },
    rightPriceScale: { borderVisible: false, scaleMargins: { top: 0.12, bottom: 0.08 } },
    timeScale: { borderVisible: false, timeVisible: true, secondsVisible: false },
    crosshair: {
      vertLine: { color: tokenColor('muted', 0.4), labelBackgroundColor: tokenColor('ink') },
      horzLine: { color: tokenColor('muted', 0.4), labelBackgroundColor: tokenColor('ink') },
    },
  };
}

function candleTheme(): CandlestickSeriesPartialOptions {
  const up = tokenColor('up');
  const down = tokenColor('down');
  return {
    upColor: up, downColor: down, borderUpColor: up, borderDownColor: down,
    wickUpColor: up, wickDownColor: down, priceLineColor: tokenColor('muted', 0.5),
  };
}

interface Props {
  selected: string;
}

function PriceChart({ selected }: Props) {
  const containerRef = useRef<HTMLDivElement>(null);
  const chartRef = useRef<IChartApi | null>(null);
  const [view, setView] = useState<'chart' | 'book'>('chart');
  const [theme] = useTheme();
  const seriesRef = useRef<ISeriesApi<'Candlestick'> | null>(null);
  const lastTimeRef = useRef(0);
  const ticker = usePriceStore((s) => s.tickers[selected]);
  const [indicators, setIndicators] = useState({ ma: false, bb: false });
  const overlayRefs = useRef<{ ma: unknown[]; bb: unknown[] }>({ ma: [], bb: [] });

  useEffect(() => {
    let cancelled = false;
    let dispose: (() => void) | undefined;

    void (async () => {
      const response = await fetch(`/api/proxy/api/v1/market/candles?symbol=${selected}&interval=1m`);
      if (!response.ok) return;
      const rows = (await response.json()) as Candle[];
      if (cancelled || !rows.length || !containerRef.current) return;

      const { createChart } = await import('lightweight-charts');
      // The component may have unmounted (route change) while the library loaded.
      if (cancelled || !containerRef.current) return;
      const chart = createChart(containerRef.current, {
        ...chartTheme(),
        height: containerRef.current.clientHeight || 392,
        width: containerRef.current.clientWidth,
      });
      chartRef.current = chart;
      // Precision follows the price: cents for BTC, ~4 significant digits for coins like PEPE.
      const digits = priceDigits(rows[rows.length - 1].close);
      const series = chart.addCandlestickSeries({
        ...candleTheme(),
        priceFormat: { type: 'price', precision: digits, minMove: 1 / 10 ** digits },
      });
      series.setData(rows.map((row) => ({
        time: row.time as UTCTimestamp,
        open: row.open, high: row.high, low: row.low, close: row.close,
      })));
      const closes = rows.map((row) => row.close);
      const ma = movingAverage(closes);
      const bb = bollinger(closes);
      const points = rows.map((row, index) => ({ time: row.time as UTCTimestamp, value: ma[index] }))
        .filter((point): point is { time: UTCTimestamp; value: number } => point.value !== null);
      const maSeries = chart.addLineSeries({ color: tokenColor('gold', 0.9), lineWidth: 1, priceLineVisible: false, priceFormat: { type: 'price', precision: digits, minMove: 1 / 10 ** digits } });
      maSeries.setData(points);
      maSeries.applyOptions({ visible: indicators.ma });
      const bbUpper = chart.addLineSeries({ color: tokenColor('accent', 0.6), lineWidth: 1, priceLineVisible: false, priceFormat: { type: 'price', precision: digits, minMove: 1 / 10 ** digits } });
      const bbLower = chart.addLineSeries({ color: tokenColor('accent', 0.6), lineWidth: 1, priceLineVisible: false, priceFormat: { type: 'price', precision: digits, minMove: 1 / 10 ** digits } });
      bbUpper.setData(rows.map((row, index) => ({ time: row.time as UTCTimestamp, value: bb.upper[index] })).filter((p) => p.value !== null) as { time: UTCTimestamp; value: number }[]);
      bbLower.setData(rows.map((row, index) => ({ time: row.time as UTCTimestamp, value: bb.lower[index] })).filter((p) => p.value !== null) as { time: UTCTimestamp; value: number }[]);
      bbUpper.applyOptions({ visible: indicators.bb });
      bbLower.applyOptions({ visible: indicators.bb });
      overlayRefs.current = { ma: [maSeries], bb: [bbUpper, bbLower] };

      lastTimeRef.current = rows[rows.length - 1].time;
      chart.timeScale().fitContent();
      seriesRef.current = series;

      const observer = new ResizeObserver(() =>
        chart.applyOptions({
          width: containerRef.current?.clientWidth ?? 600,
          height: containerRef.current?.clientHeight || 392,
        }),
      );
      observer.observe(containerRef.current);
      dispose = () => {
        observer.disconnect();
        chart.remove();
        seriesRef.current = null;
        chartRef.current = null;
      };
    })();

    return () => {
      cancelled = true;
      dispose?.();
    };
  }, [selected]);

  useEffect(() => {
    chartRef.current?.applyOptions(chartTheme());
    seriesRef.current?.applyOptions(candleTheme());
    type Line = { applyOptions: (o: { color: string }) => void };
    for (const series of overlayRefs.current.ma) (series as Line).applyOptions({ color: tokenColor('gold', 0.9) });
    for (const series of overlayRefs.current.bb) (series as Line).applyOptions({ color: tokenColor('accent', 0.6) });
  }, [theme]);

  useEffect(() => {
    for (const series of overlayRefs.current.ma) (series as { applyOptions: (o: { visible: boolean }) => void }).applyOptions({ visible: indicators.ma });
    for (const series of overlayRefs.current.bb) (series as { applyOptions: (o: { visible: boolean }) => void }).applyOptions({ visible: indicators.bb });
  }, [indicators]);

  useEffect(() => {
    if (!ticker || !seriesRef.current) return;
    const minute = Math.floor(ticker.ts / 60_000) * 60;
    if (minute <= lastTimeRef.current) return;
    lastTimeRef.current = minute;
    seriesRef.current.update({
      time: minute as UTCTimestamp,
      open: ticker.price, high: ticker.price, low: ticker.price, close: ticker.price,
    });
  }, [ticker?.ts, ticker?.price]);

  const up = (ticker?.change24h ?? 0) >= 0;
  const stats = [
    { label: '24h high', value: ticker ? money(ticker.high24h, priceDigits(ticker.high24h)) : '—' },
    { label: '24h low', value: ticker ? money(ticker.low24h, priceDigits(ticker.low24h)) : '—' },
    { label: '24h volume', value: ticker ? `$${compact(ticker.volume24h)}` : '—' },
  ];

  return (
    <div className="panel overflow-hidden">
      <div className="flex flex-wrap items-start justify-between gap-4 px-4 pb-3 pt-4 sm:px-6 sm:pt-6">
        <div className="flex items-center gap-3">
          {/* Phones: the Buy/Sell bar already shows the coin icon. */}
          <span className="hidden sm:block"><CoinIcon symbol={selected} size={44} /></span>
          <div>
            <div className="flex items-baseline gap-2">
              <h2 className="text-[15px] font-semibold text-ink">{ticker?.name ?? selected}</h2>
              <span className="text-xs text-faint">{selected}/USD</span>
            </div>
            <div className="mt-0.5 flex items-baseline gap-2.5">
              <span className="display num text-[26px] text-ink sm:text-[30px]">
                {ticker ? money(ticker.price, priceDigits(ticker.price)) : <span className="skeleton inline-block h-7 w-32" />}
              </span>
              <span className={`num text-sm font-medium ${up ? 'text-up' : 'text-down'}`}>
                {ticker ? `${up ? '+' : ''}${ticker.change24h.toFixed(2)}%` : ''}
              </span>
            </div>
          </div>
        </div>

        <dl className="hidden gap-8 md:flex">
          {stats.map((item) => (
            <div key={item.label} className="text-right">
              <dt className="eyebrow">{item.label}</dt>
              <dd className="num mt-1 text-[15px] font-semibold text-ink">{item.value}</dd>
            </div>
          ))}
        </dl>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border px-3 pb-3 pt-1 sm:px-5 sm:pb-4 sm:pt-2">
        <div className="flex gap-1">
          {(['chart', 'book'] as const).map((name) => (
            <button key={name} data-active={view === name} onClick={() => setView(name)} className="tab py-1.5">
              {name === 'chart' ? 'Chart' : 'Order book'}
            </button>
          ))}
        </div>
        {view === 'chart' && (
          <div className="flex items-center gap-1 text-xs font-semibold">
            {([['ma', 'MA 20'], ['bb', 'Bollinger']] as const).map(([key, label]) => (
              <button
                key={key}
                onClick={() => setIndicators((current) => ({ ...current, [key]: !current[key] }))}
                className={`whitespace-nowrap rounded-full border px-3 py-1 transition ${indicators[key] ? 'border-ink bg-ink text-panel' : 'border-border text-muted hover:text-ink'}`}
              >
                {label}
              </button>
            ))}
            <span className="mx-1.5 h-4 w-px bg-border" />
            {['1m', '5m', '1h', '1d'].map((frame) => (
              <button
                key={frame}
                disabled={frame !== '1m'}
                title={frame === '1m' ? undefined : 'Coming soon'}
                className={`rounded-full px-2.5 py-1 transition disabled:cursor-not-allowed ${frame === '1m' ? 'bg-panel2 text-ink' : 'hidden text-faint/70 sm:inline-block'}`}
              >
                {frame}
              </button>
            ))}
          </div>
        )}
      </div>

      <div className={view === 'chart' ? 'block pb-3 pt-4' : 'hidden'}>
        <div ref={containerRef} className="h-[300px] w-full sm:h-[392px]" />
      </div>
      {view === 'book' && <MarketMicrostructure symbol={selected} />}
    </div>
  );
}

export default memo(PriceChart);
