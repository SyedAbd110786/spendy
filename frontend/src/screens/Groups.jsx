import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GlassHeader, BottomNav, Fab } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular } from '../components/glassStyles.jsx';
import { apiGet, apiError } from '../lib/api.js';
import { pkr, initials } from '../lib/format.js';
import { Page } from './Dashboard.jsx';

/** Groups tab: you-owe / owed-to-you summary, your groups with member stacks. */
export default function Groups() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    apiGet('/groups').then((body) => setData(body.data)).catch((err) => setError(apiError(err)));
  }, []);

  return (
    <Page>
      <GlassHeader />
      <main className="flex-1 px-4 pt-4 pb-32 flex flex-col gap-4">
        {/* Group Balance Summary */}
        <section aria-labelledby="group-balance-heading" className="relative">
          <h1 id="group-balance-heading" className="sr-only">Group Balances</h1>
          <article data-glass-target="summary-card" className={GLASS_CARD_CLASS + ' p-4'}>
            <Specular />
            <div className="relative grid grid-cols-2 divide-x divide-outline-variant/70">
              <div className="pr-4">
                <p className="font-label text-label-sm text-on-surface-variant mb-1">You Owe</p>
                <p className="font-headline text-headline-md text-on-error-container tabular-nums">
                  {data ? pkr(data.youOwePaisa) : 'PKR 0'}
                </p>
              </div>
              <div className="pl-4">
                <p className="font-label text-label-sm text-on-surface-variant mb-1">Owed to You</p>
                <p className="font-headline text-headline-md text-primary tabular-nums">
                  {data ? pkr(data.owedToYouPaisa) : 'PKR 0'}
                </p>
              </div>
            </div>
          </article>
        </section>

        {/* Section Header + Create Group Action */}
        <div className="flex items-center justify-between pt-1">
          <div>
            <h2 className="font-title text-title-md text-on-surface">Your Groups</h2>
            <p className="font-body text-body-sm text-on-surface-variant">
              {data ? `${data.activeCount} active group${data.activeCount === 1 ? '' : 's'}` : ''}
            </p>
          </div>
          <button type="button" data-glass-surface="pill" onClick={() => navigate('/groups/new')}
            className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2 rounded-[10px] bg-surface text-primary border border-outline-variant shadow-[0_1px_2px_rgba(32,40,36,0.04)] hover:bg-surface-container-low active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-100">
            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">group_add</span>
            <span className="font-label text-label-md">New Group</span>
          </button>
        </div>

        {error && (
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        )}

        {/* Groups List */}
        <section aria-label="Expense sharing groups" className="flex flex-col gap-3">
          {(data?.groups ?? []).map((g) => (
            <button type="button" key={g.id} data-glass-surface="card" onClick={() => navigate(`/groups/${g.id}`)}
              className="block w-full text-left bg-surface rounded-lg border border-outline-variant p-4 shadow-[0_1px_2px_rgba(32,40,36,0.04)] hover:border-primary/40 transition-colors duration-100">
              <header className="flex items-start justify-between gap-3 mb-3">
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-10 h-10 rounded-[10px] bg-primary-container flex items-center justify-center text-primary shrink-0">
                    <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                      {g.type === 'HOSTEL' ? 'apartment' : g.type === 'TRIP' ? 'directions_bus' : g.type === 'STUDY' ? 'memory' : 'group'}
                    </span>
                  </div>
                  <div className="min-w-0">
                    <h3 className="font-title text-title-md text-on-surface truncate">{g.name}</h3>
                    <p className="font-body text-body-sm text-on-surface-variant">{g.memberCount} members</p>
                  </div>
                </div>
                <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">chevron_right</span>
              </header>

              <div className="pt-3 border-t border-outline-variant flex items-center justify-between gap-3">
                <div className="flex items-center -space-x-2" aria-label="Members">
                  {g.members.map((m, i) => (
                    <span key={m.userId}
                      className={`w-7 h-7 rounded-full border border-surface flex items-center justify-center font-label text-label-sm ${i === 0 ? 'bg-primary-container text-on-primary-container' : 'bg-surface-container text-on-surface-variant'}`}>
                      {m.initials || initials(m.displayName)}
                    </span>
                  ))}
                  {g.extraMemberCount > 0 && (
                    <span className="w-7 h-7 rounded-full bg-surface-container-high border border-surface flex items-center justify-center font-label text-label-sm text-on-surface-variant">
                      +{g.extraMemberCount}
                    </span>
                  )}
                </div>
                <div className="text-right">
                  {g.myNetPaisa < 0 ? (
                    <>
                      <span className="font-label text-label-sm text-on-error-container block">You Owe</span>
                      <span className="font-label text-label-lg text-on-error-container tabular-nums">{pkr(-g.myNetPaisa)}</span>
                    </>
                  ) : g.myNetPaisa > 0 ? (
                    <>
                      <span className="font-label text-label-sm text-primary block">Owed to You</span>
                      <span className="font-label text-label-lg text-primary tabular-nums">{pkr(g.myNetPaisa)}</span>
                    </>
                  ) : (
                    <span className="font-label text-label-sm text-on-surface-variant block">Settled</span>
                  )}
                </div>
              </div>
            </button>
          ))}

          {data && data.groups.length === 0 && (
            <div className={WHITE_CARD_CLASS + ' p-6 text-center'}>
              <p className="font-label text-label-lg text-on-surface mb-1">No groups yet</p>
              <p className="font-body text-body-sm text-on-surface-variant">Create your first group to start splitting shared costs.</p>
            </div>
          )}
        </section>
      </main>

      <Fab />
      <BottomNav />
    </Page>
  );
}
