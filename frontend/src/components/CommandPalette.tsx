'use client';

import { useEffect, useMemo, useState } from 'react';
import { SearchIcon } from './Icons';

export interface PaletteItem {
  id: string;
  label: string;
  group: string;
  hint?: string;
  run: () => void;
}

export const OPEN_PALETTE_EVENT = 'pm:palette';

export function openPalette(): void {
  window.dispatchEvent(new Event(OPEN_PALETTE_EVENT));
}

export default function CommandPalette({ items }: { items: PaletteItem[] }) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [cursor, setCursor] = useState(0);

  useEffect(() => {
    function onKey(event: KeyboardEvent): void {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setOpen((current) => !current);
      }
      if (event.key === 'Escape') setOpen(false);
    }
    const onOpen = () => setOpen(true);
    window.addEventListener('keydown', onKey);
    window.addEventListener(OPEN_PALETTE_EVENT, onOpen);
    return () => {
      window.removeEventListener('keydown', onKey);
      window.removeEventListener(OPEN_PALETTE_EVENT, onOpen);
    };
  }, []);

  useEffect(() => {
    if (!open) {
      setQuery('');
      setCursor(0);
    }
  }, [open]);

  const results = useMemo(() => {
    const q = query.trim().toLowerCase();
    return q ? items.filter((item) => `${item.label} ${item.group}`.toLowerCase().includes(q)) : items;
  }, [items, query]);

  if (!open) return null;

  function choose(item: PaletteItem | undefined): void {
    if (!item) return;
    item.run();
    setOpen(false);
  }

  let lastGroup = '';

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center bg-surface/60 p-4 pt-[14vh] backdrop-blur-sm animate-fade-in"
      onClick={() => setOpen(false)}
    >
      <div
        role="dialog"
        aria-label="Command palette"
        className="w-full max-w-lg animate-scale-in overflow-hidden rounded-2xl border border-border bg-panel shadow-pop"
        onClick={(event) => event.stopPropagation()}
      >
        <div className="flex items-center gap-3 border-b border-border px-4">
          <SearchIcon size={16} className="text-faint" />
          <input
            autoFocus
            value={query}
            onChange={(event) => { setQuery(event.target.value); setCursor(0); }}
            onKeyDown={(event) => {
              if (event.key === 'ArrowDown') { event.preventDefault(); setCursor((c) => Math.min(c + 1, results.length - 1)); }
              if (event.key === 'ArrowUp') { event.preventDefault(); setCursor((c) => Math.max(c - 1, 0)); }
              if (event.key === 'Enter') choose(results[cursor]);
            }}
            placeholder="Search markets, sections, actions…"
            className="h-12 w-full bg-transparent text-sm text-ink outline-none placeholder:text-faint focus-visible:outline-none"
          />
        </div>
        <div className="max-h-80 overflow-auto p-1.5">
          {results.map((item, index) => {
            const header = item.group !== lastGroup ? item.group : null;
            lastGroup = item.group;
            return (
              <div key={item.id}>
                {header && <div className="px-3 pb-1 pt-2.5 text-[11px] font-medium text-faint">{header}</div>}
                <button
                  onMouseEnter={() => setCursor(index)}
                  onClick={() => choose(item)}
                  className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-sm transition-colors ${
                    index === cursor ? 'bg-panel2 text-ink' : 'text-inksoft'
                  }`}
                >
                  {item.label}
                  {item.hint && <span className="text-xs text-faint">{item.hint}</span>}
                </button>
              </div>
            );
          })}
          {!results.length && <p className="py-8 text-center text-sm text-faint">No results</p>}
        </div>
        <div className="flex gap-4 border-t border-border px-4 py-2.5 text-[11px] text-faint">
          <span>↑↓ navigate</span>
          <span>↵ select</span>
          <span>esc close</span>
        </div>
      </div>
    </div>
  );
}
