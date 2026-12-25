import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GlassHeader, BottomNav, Fab } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular, CATEGORY_ICONS } from '../components/glassStyles.jsx';
import { apiGet, apiError } from '../lib/api.js';
import { pkr, shortDate, longMonth } from '../lib/format.js';
import { Page } from './Dashboard.jsx';

/** Expenses tab: month summary, search + category chips (glass pills), all transactions. */
export default function Expenses() {
  const [summary, setSummary] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [categories, setCategories] = useState([]);
  const [activeCategory, setActiveCategory] = useState('all');
  const [query, setQuery] = useState('');
  const [error, setError] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([apiGet('/transactions/summary'), apiGet('/transactions'), apiGet('/categories')])
      .then(([s, t, c]) => {
        setSummary(s.data);
        setTransactions(t.data);
        setCategories(['all', ...c.data.map((x) => x.name)]);
      })
      .catch((err) => setError(apiError(err)));
  }, []);

  const visible = useMemo(() => {
    const q = query.trim().toLowerCase();
    return transactions.filter((t) => {
      const matchesCat = activeCategory === 'all' || t.categoryName === activeCategory;
      const matchesQuery = !q
        || (t.description || '').toLowerCase().includes(q)
        || (t.categoryName || '').toLowerCase().includes(q);
      return matchesCat && matchesQuery;
    });
  }, [transactions, activeCategory, query]);

  return (
    <Page>
      <GlassHeader />
      <main className="flex-1 px-4 pt-4 pb-32 flex flex-col gap-4">
        {/* Monthly Spending Summary */}
        <section aria-labelledby="personal-expenses-heading" className="relative">
          <article data-glass-target="summary-card" className={GLASS_CARD_CLASS + ' p-4'}>
            <Specular />
            <div className="relative flex items-center justify-between gap-3">
              <div>
                <h1 id="personal-expenses-heading" className="font-title text-title-md text-on-surface">Personal Expenses</h1>
                <p className="font-body text-body-sm text-on-surface-variant">
                  {summary ? `${longMonth(summary.month)} · ${summary.count} transaction${summary.count === 1 ? '' : 's'}` : ''}
                </p>
              </div>
              <div className="text-right shrink-0">
                <p className="font-label text-label-sm text-on-surface-variant">Month Total</p>
                <p className="font-headline text-headline-md text-on-surface tabular-nums">
                  {summary ? pkr(summary.totalPaisa) : ''}
                </p>
              </div>
            </div>
          </article>
        </section>

        {/* Search & Category Filter */}
        <section aria-label="Search and filter expenses" className="flex flex-col gap-3">
          <div className="relative">
            <span className="material-symbols-outlined text-[20px] text-secondary-text absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" aria-hidden="true">search</span>
            <input id="expense-search" data-glass-surface="pill" type="search" placeholder="Search by title or category..."
              aria-label="Search personal expenses" value={query} onChange={(e) => setQuery(e.target.value)}
              className="w-full pl-10 pr-4 py-2.5 rounded-md bg-surface border border-outline-variant font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>

          <div id="category-filters" className="flex flex-wrap items-center gap-2" role="group" aria-label="Filter by category">
            {categories.map((c) => (
              <button key={c} type="button" data-glass-surface="pill" data-category={c}
                aria-pressed={activeCategory === c}
                onClick={() => setActiveCategory(c)}
                className={`filter-chip px-3 py-1.5 rounded-full font-label text-label-md transition-colors duration-100 ${
                  activeCategory === c
                    ? 'bg-primary text-on-primary'
                    : 'bg-surface border border-outline-variant text-on-surface-variant hover:bg-surface-container-low'
                }`}>
                <span>{c === 'all' ? 'All' : c}</span>
              </button>
            ))}
          </div>
        </section>

        {/* All Transactions */}
        <section aria-labelledby="transactions-list-heading">
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4 py-2'}>
            <header className="flex items-center justify-between py-2 border-b border-outline-variant">
              <h2 id="transactions-list-heading" className="font-title text-title-md text-on-surface">All Transactions</h2>
              <span id="visible-count" className="font-label text-label-sm text-on-surface-variant tabular-nums">
                {visible.length} item{visible.length === 1 ? '' : 's'}
              </span>
            </header>

            {error && (
              <div className="rounded-[10px] bg-error-container px-3 py-2 my-3">
                <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
              </div>
            )}

            <ul id="expenses-list" className="divide-y divide-outline-variant">
              {visible.map((t) => (
                <li key={t.id}>
                  <button type="button" onClick={() => navigate(`/add-expense?edit=${t.id}`)}
                    className="expense-row w-full flex items-center justify-between gap-3 py-3 text-left">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="w-9 h-9 rounded-[10px] bg-surface-container flex items-center justify-center text-primary shrink-0">
                        <span className="material-symbols-outlined text-[18px]" aria-hidden="true">{CATEGORY_ICONS[t.categoryName] || CATEGORY_ICONS.Other}</span>
                      </div>
                      <div className="min-w-0">
                        <p className="font-label text-label-lg text-on-surface truncate">{t.description}</p>
                        <p className="font-body text-body-sm text-on-surface-variant tabular-nums">{t.categoryName} · {shortDate(t.occurredAt)}</p>
                      </div>
                    </div>
                    <span className="font-label text-label-lg text-on-error-container tabular-nums shrink-0">{pkr(t.amountPaisa)}</span>
                  </button>
                </li>
              ))}
            </ul>

            <div id="empty-state" className="py-8 text-center" hidden={visible.length > 0}>
              <p className="font-label text-label-lg text-on-surface mb-1">No matching expenses</p>
              <p className="font-body text-body-sm text-on-surface-variant">Try another search term or category.</p>
            </div>
          </article>
        </section>
      </main>

      <Fab />
      <BottomNav />
    </Page>
  );
}
