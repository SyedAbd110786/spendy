import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { GlassHeader, BottomNav, Fab } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular, CATEGORY_ICONS } from '../components/glassStyles.jsx';
import { apiGet, apiError } from '../lib/api.js';
import { pkr, shortDate, rupees } from '../lib/format.js';

/** Home: net expense, monthly bar chart, recent transactions, group activity. */
export default function Dashboard() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [selected, setSelected] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    apiGet('/dashboard')
      .then((body) => {
        setData(body.data);
        setSelected(body.data.monthly.findIndex((m) => m.totalPaisa >= 0 && m.label === currentLabel()));
      })
      .catch((err) => setError(apiError(err)));
  }, []);

  const max = useMemo(() => {
    if (!data) return 0;
    return Math.max(1, ...data.monthly.map((m) => m.totalPaisa));
  }, [data]);

  if (error) {
    return (
      <Page>
        <GlassHeader />
        <div className="px-4 pt-6">
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        </div>
        <BottomNav />
      </Page>
    );
  }

  const selectedMonth = data?.monthly[selected];
  const youOwe = data?.groupActivity.filter((g) => g.netPaisa < 0) ?? [];

  return (
    <Page>
      <GlassHeader />
      <main className="flex-1 px-4 pt-4 pb-32 flex flex-col gap-4">
        {/* Net Expense */}
        <section aria-labelledby="net-balance-heading" className="relative">
          <article data-glass-target="net-card" className={GLASS_CARD_CLASS + ' p-5'}>
            <Specular />
            <div className="relative flex items-center justify-between mb-2">
              <h1 id="net-balance-heading" className="font-label text-label-md text-on-surface">Net Expense</h1>
            </div>
            <p className="relative font-display text-display-lg-mobile text-negative-balance tabular-nums">
              {data ? pkr(data.netExpensePaisa) : 'PKR 0'}
            </p>
          </article>
        </section>

        {/* Monthly Expenses */}
        <section aria-labelledby="monthly-expenses-heading">
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4'}>
            <header className="flex items-center justify-between mb-4">
              <div>
                <h2 id="monthly-expenses-heading" className="font-title text-title-md text-on-surface">Monthly Expenses</h2>
                <p id="chart-selected-label" className="font-body text-body-sm text-on-surface-variant tabular-nums">
                  {selectedMonth ? `${selectedMonth.label} ${selectedMonth.year} · PKR ${rupees(selectedMonth.totalPaisa)}` : data?.monthLabel}
                </p>
              </div>
              <span className="font-label text-label-sm text-on-surface-variant">PKR</span>
            </header>

            <div className="flex gap-2 items-end">
              <div className="flex flex-col justify-between h-36 pb-5 text-right shrink-0">
                <span className="font-label text-label-sm text-on-surface-variant tabular-nums">{axisLabel(max)}</span>
                <span className="font-label text-label-sm text-on-surface-variant tabular-nums">{axisLabel(max * 2 / 3)}</span>
                <span className="font-label text-label-sm text-on-surface-variant tabular-nums">{axisLabel(max / 3)}</span>
                <span className="font-label text-label-sm text-on-surface-variant tabular-nums">0</span>
              </div>

              <div className="flex-1 relative">
                <div className="absolute inset-x-0 top-0 bottom-5 flex flex-col justify-between pointer-events-none" aria-hidden="true">
                  <div className="border-b border-outline-variant/60 w-full"></div>
                  <div className="border-b border-outline-variant/60 w-full"></div>
                  <div className="border-b border-outline-variant/60 w-full"></div>
                  <div className="border-b border-outline-variant w-full"></div>
                </div>

                <div id="monthly-bars" className="relative z-10 grid grid-cols-12 gap-1 items-end h-36" role="list"
                  aria-label="Monthly spending from January to December in PKR">
                  {(data?.monthly ?? []).map((m) => {
                    const isSel = selectedMonth && m.month === selectedMonth.month;
                    const pct = Math.round((m.totalPaisa / max) * 100);
                    return (
                      <button type="button" key={m.month} data-month={m.label}
                        aria-pressed={isSel || undefined}
                        onClick={() => setSelected(data.monthly.findIndex((x) => x.month === m.month))}
                        className="month-bar group flex flex-col items-center justify-end h-full gap-1.5 focus-visible:outline-none">
                        <span className={`w-full max-w-3 rounded-t-sm transition-colors duration-100 ${isSel ? 'bg-primary' : 'bg-surface-container-high group-hover:bg-primary/60'}`}
                          style={{ height: `${pct}%` }} />
                        <span className={`font-label text-label-sm ${isSel ? 'font-semibold text-primary' : 'text-on-surface-variant'}`}>
                          {m.label[0]}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>
          </article>
        </section>

        {/* Recent Transactions */}
        <section aria-labelledby="recent-transactions-heading">
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4'}>
            <header className="flex items-center justify-between mb-2">
              <h2 id="recent-transactions-heading" className="font-title text-title-md text-on-surface">Recent Transactions</h2>
              <Link to="/expenses" className="font-label text-label-md text-primary hover:underline">View All</Link>
            </header>
            <ul className="divide-y divide-outline-variant">
              {(data?.recent ?? []).map((t) => (
                <li key={t.id} className="flex items-center justify-between gap-3 py-3">
                  <button type="button" onClick={() => navigate(`/add-expense?edit=${t.id}`)}
                    className="flex items-center gap-3 min-w-0 text-left">
                    <div className="w-9 h-9 rounded-[10px] bg-surface-container flex items-center justify-center text-primary shrink-0">
                      <span className="material-symbols-outlined text-[18px]" aria-hidden="true">{CATEGORY_ICONS[t.category] || CATEGORY_ICONS.Other}</span>
                    </div>
                    <div className="min-w-0">
                      <p className="font-label text-label-lg text-on-surface truncate">{t.description}</p>
                      <p className="font-body text-body-sm text-on-surface-variant tabular-nums">{t.category} · {shortDate(t.occurredOn)}</p>
                    </div>
                  </button>
                  <span className="font-label text-label-lg text-on-surface tabular-nums shrink-0">{pkr(t.amountPaisa)}</span>
                </li>
              ))}
              {data && data.recent.length === 0 && (
                <li className="py-6 text-center">
                  <p className="font-label text-label-lg text-on-surface mb-1">No expenses yet</p>
                  <p className="font-body text-body-sm text-on-surface-variant">Tap Add Expense to record your first one.</p>
                </li>
              )}
            </ul>
          </article>
        </section>

        {/* Group Activity */}
        <section aria-labelledby="group-activity-heading">
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4'}>
            <header className="flex items-center justify-between mb-2">
              <h2 id="group-activity-heading" className="font-title text-title-md text-on-surface">Group Activity</h2>
              <Link to="/groups" className="font-label text-label-md text-primary hover:underline">View Groups</Link>
            </header>
            <ul className="divide-y divide-outline-variant">
              {(data?.groupActivity ?? []).map((g) => (
                <li key={g.id} className="flex items-center justify-between gap-3 py-3">
                  <button type="button" onClick={() => navigate(`/groups/${g.id}`)} className="min-w-0 text-left">
                    <p className="font-label text-label-lg text-on-surface truncate">{g.name}</p>
                    <p className="font-body text-body-sm text-on-surface-variant">{g.memberCount} members</p>
                  </button>
                  <div className="text-right shrink-0">
                    {g.netPaisa < 0 ? (
                      <>
                        <p className="font-label text-label-sm text-on-error-container">You Owe</p>
                        <p className="font-label text-label-lg text-on-error-container tabular-nums">{pkr(-g.netPaisa)}</p>
                      </>
                    ) : g.netPaisa > 0 ? (
                      <>
                        <p className="font-label text-label-sm text-primary">Owed to You</p>
                        <p className="font-label text-label-lg text-primary tabular-nums">{pkr(g.netPaisa)}</p>
                      </>
                    ) : (
                      <p className="font-label text-label-sm text-on-surface-variant">Settled</p>
                    )}
                  </div>
                </li>
              ))}
              {data && data.groupActivity.length === 0 && (
                <li className="py-6 text-center">
                  <p className="font-body text-body-sm text-on-surface-variant">No group activity yet.</p>
                </li>
              )}
            </ul>
          </article>
        </section>
      </main>

      <Fab />
      <BottomNav />
    </Page>
  );
}

export function Page({ children }) {
  return <div className="min-h-screen w-full max-w-[390px] mx-auto flex flex-col relative">{children}</div>;
}

function axisLabel(paisa) {
  if (paisa <= 0) return '0';
  const rupee = Math.round(paisa / 100);
  if (rupee >= 1000) return `${Math.round(rupee / 100) / 10}k`.replace('.0k', 'k');
  return String(rupee);
}

function currentLabel() {
  return new Date().toLocaleDateString('en-US', { month: 'short' });
}
