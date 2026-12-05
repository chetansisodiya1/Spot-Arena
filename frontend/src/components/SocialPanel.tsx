'use client';

import { useState } from 'react';
import { qty } from '@/lib/format';
import type { DashboardView } from '@/hooks/useDashboard';
import CoinIcon from './CoinIcon';

type Props = Pick<DashboardView,
  'friends' | 'transfers' | 'addFriend' | 'setFriendStatus' | 'removeFriend' | 'sendTransfer'
>;

export default function SocialPanel(vm: Props) {
  const [tab, setTab] = useState<'friends' | 'transfers'>('friends');
  const [identifier, setIdentifier] = useState('');
  const [to, setTo] = useState('');
  const [symbol, setSymbol] = useState('USDC');
  const [amount, setAmount] = useState('');
  const [note, setNote] = useState('');
  const accepted = vm.friends.filter((f) => f.status === 'ACCEPTED');
  const pending = vm.friends.filter((f) => f.status === 'PENDING');

  return (
    <div className="panel overflow-hidden">
      <div className="panel-title">
        <h2>Friends & transfers</h2>
        <span className="chip num">{accepted.length} friends</span>
      </div>
      <div className="p-4">
        <div className="mb-4 grid grid-cols-2 gap-2 rounded-xl bg-surface/70 p-1">
          {(['friends', 'transfers'] as const).map((value) => (
            <button key={value} onClick={() => setTab(value)}
              className={`rounded-lg py-2 text-xs font-semibold capitalize transition ${tab === value ? 'bg-panel2 text-ink shadow' : 'text-muted hover:text-ink'}`}>
              {value}
            </button>
          ))}
        </div>

        {tab === 'friends' ? (
          <div className="space-y-4">
            <div className="flex gap-2">
              <input value={identifier} onChange={(e) => setIdentifier(e.target.value)} placeholder="Username, email or user ID" className="input"
                onKeyDown={(e) => { if (e.key === 'Enter' && identifier) { void vm.addFriend(identifier); setIdentifier(''); } }} />
              <button onClick={() => { if (identifier) { void vm.addFriend(identifier); setIdentifier(''); } }} className="btn-primary px-4 ">Add</button>
            </div>

            {pending.length > 0 && (
              <div>
                <div className="mb-2 text-[11px] font-semibold text-muted">Pending</div>
                <div className="space-y-2">
                  {pending.map((friend) => (
                    <div key={friend.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5">
                      <div>
                        <div className="text-sm font-semibold">{friend.displayName ?? friend.username}</div>
                        <div className="text-[11px] text-muted">@{friend.username} · {friend.direction}</div>
                      </div>
                      {friend.direction === 'incoming' ? (
                        <div className="flex gap-1.5">
                          <button onClick={() => void vm.setFriendStatus(friend.id, 'ACCEPTED')} className="rounded-lg bg-up/15 px-2.5 py-1 text-[11px] font-semibold text-up">Accept</button>
                          <button onClick={() => void vm.setFriendStatus(friend.id, 'DECLINED')} className="rounded-lg border border-border px-2.5 py-1 text-[11px] font-semibold text-muted">Decline</button>
                        </div>
                      ) : (
                        <button onClick={() => void vm.removeFriend(friend.id)} className="text-[11px] text-muted hover:text-down">Cancel</button>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            )}

            {accepted.length ? (
              <div className="space-y-2">
                {accepted.map((friend) => (
                  <div key={friend.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5">
                    <div className="flex items-center gap-2.5">
                      <span className="flex h-8 w-8 items-center justify-center rounded-full bg-borderlight text-sm">{ (friend.displayName ?? friend.username).slice(0,1).toUpperCase() }</span>
                      <div>
                        <div className="text-sm font-semibold">{friend.displayName ?? friend.username}</div>
                        <div className="text-[11px] text-muted">@{friend.username}</div>
                      </div>
                    </div>
                    <button onClick={() => { setTo(friend.username); setTab('transfers'); }} className="rounded-lg border border-border px-2.5 py-1 text-[11px] font-medium text-ink transition hover:bg-panel2">Send</button>
                  </div>
                ))}
              </div>
            ) : (
              <p className="rounded-xl border border-dashed border-borderlight py-5 text-center text-xs text-muted">No friends yet. Add someone by username.</p>
            )}
          </div>
        ) : (
          <div className="space-y-4">
            <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-5">
              <input value={to} onChange={(e) => setTo(e.target.value)} placeholder="To @username" className="input" />
              <select value={symbol} onChange={(e) => setSymbol(e.target.value)} className="input">
                {['USDC', 'BTC', 'ETH', 'SOL'].map((s) => <option key={s}>{s}</option>)}
              </select>
              <input value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="Amount" className="input num" inputMode="decimal" />
              <input value={note} onChange={(e) => setNote(e.target.value)} placeholder="Note" className="input" />
              <button onClick={() => { if (to && amount) { void vm.sendTransfer(to, symbol, Number(amount), note); setAmount(''); setNote(''); } }} className="btn-primary ">Send crypto</button>
            </div>
            {vm.transfers.length ? (
              <div className="space-y-2">
                {vm.transfers.map((transfer) => (
                  <div key={transfer.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5">
                    <div className="flex items-center gap-2.5">
                      <CoinIcon symbol={transfer.symbol} size={24} />
                      <div>
                        <div className="text-sm font-semibold">{transfer.direction === 'sent' ? 'To' : 'From'} @{transfer.counterparty}</div>
                        <div className="text-[11px] text-muted">{transfer.note ?? 'No note'} · {new Date(transfer.createdAt).toLocaleString()}</div>
                      </div>
                    </div>
                    <div className={`num text-sm font-semibold ${transfer.direction === 'sent' ? 'text-down' : 'text-up'}`}>
                      {transfer.direction === 'sent' ? '−' : '+'}{qty(transfer.quantity)} {transfer.symbol}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <p className="rounded-xl border border-dashed border-borderlight py-5 text-center text-xs text-muted">No transfers yet.</p>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
