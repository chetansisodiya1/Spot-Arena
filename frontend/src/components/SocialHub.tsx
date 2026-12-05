'use client';

import { useState } from 'react';
import type { DashboardView } from '@/hooks/useDashboard';
import type { HubTab } from '@/lib/hub-tabs';
import SocialPanel from './SocialPanel';


type Props = DashboardView & { tabs: HubTab[] };

export default function SocialHub({ tabs, ...vm }: Props) {
  const [tab, setTab] = useState<HubTab>(tabs[0]);
  const [symbol, setSymbol] = useState('BTC');
  const [condition, setCondition] = useState('ABOVE');
  const [target, setTarget] = useState('70000');
  const [leaderId, setLeaderId] = useState('');
  const [allocation, setAllocation] = useState('100');

  return (
    <div className="space-y-4">
      <div className="no-scrollbar inline-flex max-w-full gap-1 overflow-x-auto rounded-xl bg-panel2 p-1">
        {tabs.map((name) => (
          <button key={name} onClick={() => setTab(name)}
            className={`relative flex items-center gap-1.5 whitespace-nowrap rounded-lg px-3.5 py-1.5 text-xs font-medium transition ${tab === name ? 'bg-panel text-ink shadow-pill' : 'text-muted hover:text-ink'}`}>
            {name}
            {name === 'Alerts' && vm.notifications.some((n) => !n.read) && <span className="h-1.5 w-1.5 rounded-full bg-down" />}
          </button>
        ))}
      </div>

      {tab === 'Friends' && <SocialPanel {...vm} />}

      {tab === 'Activity' && (
        <div className="panel p-5">
          <h2 className="mb-3 text-sm font-semibold tracking-tight text-ink">Community activity</h2>
          {vm.activity.length ? (
            <div className="space-y-2">
              {vm.activity.map((item) => (
                <div key={item.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5 text-xs">
                  <span><span className="font-semibold">@{item.username}</span> <span className="text-muted">{item.type.toLowerCase()}</span></span>
                  <span className="text-faint">{new Date(item.createdAt).toLocaleString()}</span>
                </div>
              ))}
            </div>
          ) : <p className="text-xs text-muted">No activity yet.</p>}
        </div>
      )}

      {tab === 'Alerts' && (
        <div className="panel p-5">
          <div className="mb-4 grid gap-2 sm:grid-cols-4">
            <select value={symbol} onChange={(e) => setSymbol(e.target.value)} className="input">
              {['BTC', 'ETH', 'SOL', 'BNB'].map((s) => <option key={s}>{s}</option>)}
            </select>
            <select value={condition} onChange={(e) => setCondition(e.target.value)} className="input">
              <option value="ABOVE">Above</option>
              <option value="BELOW">Below</option>
              <option value="PCT_CHANGE">% change</option>
            </select>
            <input className="input num" value={target} onChange={(e) => setTarget(e.target.value)} placeholder="Target" inputMode="decimal" />
            <button onClick={() => void vm.createAlert(symbol, condition, Number(target))} className="btn-primary ">Create alert</button>
          </div>
          {vm.alerts.length ? vm.alerts.map((alert) => (
            <div key={alert.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5 text-xs">
              <span><span className="font-semibold">{alert.symbol}</span> {alert.condition.toLowerCase()} {alert.targetValue} · {alert.status}</span>
              {alert.status === 'ACTIVE' && <button onClick={() => void vm.cancelAlert(alert.id)} className="text-muted hover:text-down">Cancel</button>}
            </div>
          )) : <p className="text-xs text-muted">No alerts yet.</p>}
          {vm.notifications.length > 0 && (
            <div className="mt-4 border-t border-border pt-3">
              <div className="mb-2 text-[11px] font-semibold text-muted">Notifications</div>
              {vm.notifications.slice(0, 6).map((item) => (
                <div key={item.id} className="flex justify-between py-1 text-xs">
                  <span className={item.read ? 'text-faint' : 'text-ink'}>{item.title}</span>
                  <span className="text-faint">{new Date(item.createdAt).toLocaleTimeString()}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {tab === 'Copy' && (
        <div className="panel p-5">
          <div className="mb-4 grid gap-2 sm:grid-cols-3">
            <input className="input" value={leaderId} onChange={(e) => setLeaderId(e.target.value)} placeholder="Trader user ID" />
            <input className="input num" value={allocation} onChange={(e) => setAllocation(e.target.value)} placeholder="Allocation $" inputMode="decimal" />
            <button onClick={() => void vm.followTrader(leaderId, Number(allocation))} className="btn-primary ">Copy trader</button>
          </div>
          {vm.copyRelationships.length ? vm.copyRelationships.map((copy) => (
            <div key={copy.id} className="flex items-center justify-between rounded-xl bg-panel2/60 px-3 py-2.5 text-xs">
              <span>{copy.leaderName} · ${copy.allocation} · {copy.status}</span>
              {copy.status === 'ACTIVE' && <button onClick={() => void vm.stopCopy(copy.id)} className="text-muted hover:text-down">Stop</button>}
            </div>
          )) : <p className="text-xs text-muted">Not copying anyone yet.</p>}
        </div>
      )}

      {tab === 'Badges' && (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {vm.badges.map((badge) => (
            <div key={badge.id} className={`panel p-4 ${badge.earnedAt ? 'border-accent/40' : 'opacity-50'}`}>
              <div className="text-2xl">{badge.icon}</div>
              <div className="mt-2 font-semibold">{badge.name}</div>
              <div className="text-[11px] text-muted">{badge.description}</div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
