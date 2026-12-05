'use client';

import { useEffect, useState } from 'react';

export type Theme = 'light' | 'dark';

function current(): Theme {
  if (typeof document === 'undefined') return 'light';
  return document.documentElement.dataset.theme === 'dark' ? 'dark' : 'light';
}

/** Reads a design token (RGB channels in globals.css) as a CSS color string. */
export function tokenColor(name: string, alpha = 1): string {
  if (typeof document === 'undefined') return 'transparent';
  const channels = getComputedStyle(document.documentElement).getPropertyValue(`--${name}`).trim();
  // Comma syntax: lightweight-charts parses colors itself and rejects `rgb(r g b / a)`.
  return `rgba(${channels.split(/\s+/).join(', ')}, ${alpha})`;
}

export function applyTheme(next: Theme): void {
  document.documentElement.dataset.theme = next;
  try {
    localStorage.setItem('sa-theme', next);
  } catch {
    /* storage unavailable: theme still applies for this session */
  }
}

/** Tracks the active theme, including changes made from anywhere via setTheme(). */
export function useTheme(): [Theme, (theme: Theme) => void] {
  const [theme, setState] = useState<Theme>('light');

  useEffect(() => {
    setState(current());
    const observer = new MutationObserver(() => setState(current()));
    observer.observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] });
    return () => observer.disconnect();
  }, []);

  return [theme, applyTheme];
}

export function toggleCompact(): void {
  const on = document.documentElement.classList.toggle('compact');
  try {
    localStorage.setItem('sa-compact', on ? '1' : '0');
  } catch {
    /* ignore */
  }
}
