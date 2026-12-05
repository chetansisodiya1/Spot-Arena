'use client';

import { useId } from 'react';

interface SparklineProps {
  points: number[];
  positive: boolean;
  width?: number;
  height?: number;
  fill?: boolean;
}

export default function Sparkline({ points, positive, width = 72, height = 26, fill = true }: SparklineProps) {
  const gradientId = `spark-${useId().replace(/:/g, '')}`;
  if (points.length < 2) {
    return <svg width={width} height={height} aria-hidden />;
  }

  const min = Math.min(...points);
  const max = Math.max(...points);
  const range = max - min || 1;
  const step = width / (points.length - 1);
  const coordinates = points.map((value, index) => {
    const x = index * step;
    const y = height - ((value - min) / range) * (height - 4) - 2;
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  });
  const line = coordinates.join(' ');
  const area = `0,${height} ${line} ${width},${height}`;
  const color = positive ? 'rgb(var(--up))' : 'rgb(var(--down))';

  return (
    <svg width={width} height={height} viewBox={`0 0 ${width} ${height}`} aria-hidden className="overflow-visible">
      {fill && (
        <>
          <defs>
            <linearGradient id={gradientId} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" style={{ stopColor: color, stopOpacity: 0.18 }} />
              <stop offset="100%" style={{ stopColor: color, stopOpacity: 0 }} />
            </linearGradient>
          </defs>
          <polygon points={area} fill={`url(#${gradientId})`} />
        </>
      )}
      <polyline points={line} fill="none" style={{ stroke: color }} strokeWidth="1.5" strokeLinejoin="round" strokeLinecap="round" />
    </svg>
  );
}
