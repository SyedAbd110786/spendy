import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { GlassHeader, Fab } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular, CATEGORY_ICONS } from '../components/glassStyles.jsx';
import { apiGet, apiError } from '../lib/api.js';
import { pkr, shortDate } from '../lib/format.js';
import { Page } from './Dashboard.jsx';

/** Group detail: your balance + Settle Up, member balances, shared expenses. */
export default function GroupDetail() {
  const { id } = useParams();
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    apiGet(`/groups/${id}`).then((body) => setData(body.data)).catch((err) => setError(apiError(err)));
  }, [id]);

  if (error) {
    return (
      <Page>
        <GlassHeader variant="contextual" title="Group" backTo="/groups" backLabel="Back to Groups" />
        <main className="px-4 pt-6">
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        </main>
      </Page>
    );
  }

  const balance = data?.myBalancePaisa ?? 0;

  return (
    <Page>
      <GlassHeader variant="contextual" title={data?.name || 'Group'} backTo="/groups" backLabel="Back to Groups" />
      <main className="flex-1 px-4 pt-4 pb-32 flex flex-col gap-4">
        {/* Group Balance Summary */}
        <section aria-labelledby="group-detail-balance-heading" className="relative">
          <article data-glass-target="summary-card" className={GLASS_CARD_CLASS + ' p-4'}>
            <Specular />
            <div className="relative flex items-center justify-between gap-3">
              <div className="min-w-0">
                <h1 id="group-detail-balance-heading" className="font-label text-label-sm text-on-surface-variant mb-1">Your Group Balance</h1>
                <p className={`font-display text-display-lg-mobile tabular-nums ${balance < 0 ? 'text-negative-balance' : 'text-on-surface'}`}>
                  {pkr(Math.abs(balance))}
                </p>
                <p className="font-body text-body-sm text-on-surface-variant mt-0.5">{data?.balanceSubtitle}</p>
              </div>
              <Link to={`/groups/${id}/settle`} data-component-id="button-primary"
                className="inline-flex items-center justify-center gap-1.5 px-4 py-2.5 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100 shrink-0">
                <span className="font-label text-label-md">Settle Up</span>
              </Link>
            </div>
            <p className="relative font-body text-body-sm text-on-surface-variant mt-1">
              {balance < 0 ? 'You owe this amount' : balance > 0 ? 'This amount is owed to you' : 'Everyone is even'}
            </p>
          </article>
        </section>

        {/* Member Balances */}
        <section aria-labelledby="members-heading">
          <h2 id="members-heading" className="font-label text-label-md text-on-surface-variant mb-2 px-1">Members</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4'}>
            <ul className="divide-y divide-outline-variant">
              {(data?.members ?? []).map((m) => (
                <li key={m.userId} className="flex items-center justify-between gap-3 py-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className={`w-8 h-8 rounded-full flex items-center justify-center font-label text-label-sm shrink-0 ${m.role === 'OWNER' ? 'bg-primary-container text-on-primary-container' : 'bg-surface-container text-on-surface-variant'}`}>
                      {m.initials}
                    </span>
                    <div className="min-w-0">
                      <p className="font-label text-label-lg text-on-surface truncate">
                        {m.displayName}{m.role === 'OWNER' ? ' (Owner)' : ''}
                      </p>
                      <p className="font-body text-body-sm text-on-surface-variant truncate">{m.email}</p>
                    </div>
                  </div>
                  {m.netPaisa > 0 ? (
                    <span className="font-label text-label-md text-on-error-container tabular-nums shrink-0">Owe {pkr(m.netPaisa)}</span>
                  ) : m.netPaisa < 0 ? (
                    <span className="font-label text-label-md text-primary tabular-nums shrink-0">Owes {pkr(-m.netPaisa)}</span>
                  ) : (
                    <span className="font-label text-label-sm text-on-surface-variant shrink-0">Settled</span>
                  )}
                </li>
              ))}
            </ul>
          </article>
        </section>

        {/* Shared Group Expenses */}
        <section aria-labelledby="shared-expenses-heading">
          <div className="flex items-center justify-between mb-2 px-1">
            <h2 id="shared-expenses-heading" className="font-label text-label-md text-on-surface-variant">Shared Expenses</h2>
          </div>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4'}>
            <ul className="divide-y divide-outline-variant">
              {(data?.expenses ?? []).map((e) => (
                <li key={e.id} className="flex items-center justify-between gap-3 py-3.5">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-9 h-9 rounded-[10px] bg-primary-container flex items-center justify-center text-primary shrink-0">
                      <span className="material-symbols-outlined text-[18px]" aria-hidden="true">{CATEGORY_ICONS[e.category] || CATEGORY_ICONS.Other}</span>
                    </div>
                    <div className="min-w-0">
                      <p className="font-label text-label-lg text-on-surface truncate">{e.description}</p>
                      <p className="font-body text-body-sm text-on-surface-variant">Paid by {e.paidByName} · {shortDate(e.occurredOn)}</p>
                    </div>
                  </div>
                  <div className="text-right shrink-0">
                    <p className="font-label text-label-lg text-on-surface tabular-nums">{pkr(e.amountPaisa)}</p>
                    {e.settled ? (
                      <p className="font-body text-body-sm text-primary tabular-nums">Settled</p>
                    ) : (
                      <p className="font-body text-body-sm text-on-error-container tabular-nums">Your share {e.mySharePaisa / 100}</p>
                    )}
                  </div>
                </li>
              ))}
              {data && data.expenses.length === 0 && (
                <li className="py-6 text-center">
                  <p className="font-body text-body-sm text-on-surface-variant">No shared expenses yet — add the first one.</p>
                </li>
              )}
            </ul>
          </article>
        </section>
      </main>

      <Fab to={`/add-expense?scope=group&group=${id}`} />
    </Page>
  );
}
