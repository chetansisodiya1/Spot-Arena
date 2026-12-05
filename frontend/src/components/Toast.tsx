'use client';

import { AlertIcon, CheckIcon, CloseIcon, InfoIcon } from './Icons';

export interface ToastMessage {
  id: number;
  kind: 'success' | 'error' | 'info';
  title: string;
  detail?: string;
}

interface ToastProps {
  messages: ToastMessage[];
  onDismiss: (id: number) => void;
}

const icons = {
  success: <CheckIcon size={14} />,
  error: <AlertIcon size={14} />,
  info: <InfoIcon size={14} />,
};

export default function Toasts({ messages, onDismiss }: ToastProps) {
  return (
    // Phones: top of the screen, clear of the tab bar and the Buy/Sell bar. Desktop: bottom right.
    <div className="pointer-events-none fixed left-1/2 top-[calc(env(safe-area-inset-top)+12px)] z-[60] flex w-[min(92vw,360px)] -translate-x-1/2 flex-col gap-2 lg:bottom-6 lg:left-auto lg:right-6 lg:top-auto lg:translate-x-0">
      {messages.map((message) => (
        <div
          key={message.id}
          className="pointer-events-auto flex animate-slide-in items-start gap-3 rounded-2xl border border-border bg-panel/95 p-3.5 shadow-pop backdrop-blur-xl"
        >
          <span
            className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full ${
              message.kind === 'success'
                ? 'bg-up/15 text-up'
                : message.kind === 'error'
                  ? 'bg-down/15 text-down'
                  : 'bg-accent/15 text-accent'
            }`}
          >
            {icons[message.kind]}
          </span>
          <div className="min-w-0 flex-1">
            <div className="text-sm font-medium text-ink">{message.title}</div>
            {message.detail && <div className="mt-0.5 text-xs leading-relaxed text-muted">{message.detail}</div>}
          </div>
          <button
            onClick={() => onDismiss(message.id)}
            className="text-faint transition hover:text-ink"
            aria-label="Dismiss"
          >
            <CloseIcon size={14} />
          </button>
        </div>
      ))}
    </div>
  );
}
