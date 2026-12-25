import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GlassHeader } from '../components/Shell.jsx';
import { WHITE_CARD_CLASS } from '../components/glassStyles.jsx';
import { apiGet, apiPost, apiError } from '../lib/api.js';
import { initials } from '../lib/format.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { Page } from './Dashboard.jsx';

const TYPES = [
  { id: 'HOSTEL', icon: 'apartment', label: 'Hostel' },
  { id: 'TRIP', icon: 'directions_bus', label: 'Trip' },
  { id: 'STUDY', icon: 'memory', label: 'Study / FYP' },
  { id: 'OTHER', icon: 'group', label: 'Other' },
];

/** New Group: name, type chips, member search over registered users. */
export default function CreateGroup() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const [name, setName] = useState('');
  const [type, setType] = useState('HOSTEL');
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [selected, setSelected] = useState([]); // [{id, displayName, email, initials}]
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const searchTimer = useRef(null);

  useEffect(() => {
    clearTimeout(searchTimer.current);
    if (query.trim().length < 2) {
      setResults([]);
      return;
    }
    searchTimer.current = setTimeout(() => {
      apiGet(`/users/search?q=${encodeURIComponent(query.trim())}`)
        .then((body) => setResults(body.data))
        .catch(() => setResults([]));
    }, 300);
    return () => clearTimeout(searchTimer.current);
  }, [query]);

  function toggleMember(u) {
    setSelected((cur) => (cur.some((x) => x.id === u.id) ? cur.filter((x) => x.id !== u.id) : [...cur, u]));
  }

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await apiPost('/groups', {
        name: name.trim(),
        type,
        memberIds: selected.map((s) => s.id),
      });
      navigate('/groups', { replace: true });
    } catch (err) {
      setError(apiError(err));
      setBusy(false);
    }
  }

  return (
    <Page>
      <GlassHeader variant="contextual" title="New Group" backTo="/groups" backLabel="Back to Groups" />
      <main className="flex-1 px-4 pt-4 pb-10 flex flex-col gap-4">
        {error && (
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        )}

        {/* Group Name & Type */}
        <section aria-labelledby="group-setup-heading">
          <h1 id="group-setup-heading" className="sr-only">Group Details</h1>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4 flex flex-col gap-4'}>
            <form onSubmit={submit} id="group-form" className="flex flex-col gap-4">
              <div>
                <label htmlFor="group-name" className="block font-label text-label-md text-on-surface-variant mb-1.5">Group Name</label>
                <input id="group-name" type="text" required value={name} onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Murree Weekend Trip"
                  className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface placeholder:text-secondary-text focus:border-primary focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <span className="block font-label text-label-md text-on-surface-variant mb-2">Group Type</span>
                <div className="flex flex-wrap gap-2" role="radiogroup" aria-label="Group type">
                  {TYPES.map((t) => (
                    <button key={t.id} type="button" role="radio" aria-checked={type === t.id} data-glass-surface="pill"
                      onClick={() => setType(t.id)}
                      className={`type-chip inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full font-label text-label-md transition-colors duration-100 ${
                        type === t.id
                          ? 'bg-primary text-on-primary'
                          : 'bg-surface-container-low text-on-surface-variant border border-outline-variant hover:border-primary/40'
                      }`}>
                      <span className="material-symbols-outlined text-[16px]" aria-hidden="true">{t.icon}</span>
                      <span>{t.label}</span>
                    </button>
                  ))}
                </div>
              </div>
            </form>
          </article>
        </section>

        {/* Add Members */}
        <section aria-labelledby="add-members-heading">
          <h2 id="add-members-heading" className="font-label text-label-md text-on-surface-variant mb-2 px-1">Add Members</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4 flex flex-col gap-3'}>
            <div className="relative">
              <span className="material-symbols-outlined text-[20px] text-secondary-text absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" aria-hidden="true">person_search</span>
              <input type="search" aria-label="Search classmates by name or email"
                placeholder="Search name or email…" value={query} onChange={(e) => setQuery(e.target.value)}
                className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low pl-10 pr-3.5 py-2.5 font-body text-body-md text-on-surface placeholder:text-secondary-text focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>

            <ul className="divide-y divide-outline-variant">
              <li className="flex items-center justify-between gap-3 py-2.5">
                <div className="flex items-center gap-3 min-w-0">
                  <span className="w-8 h-8 rounded-full bg-primary-container flex items-center justify-center font-label text-label-sm text-on-primary-container shrink-0">
                    {initials(user?.displayName)}
                  </span>
                  <div className="min-w-0">
                    <p className="font-label text-label-lg text-on-surface truncate">{user?.displayName} (You)</p>
                    <p className="font-body text-body-sm text-on-surface-variant truncate">{user?.email}</p>
                  </div>
                </div>
                <span className="font-label text-label-sm text-primary shrink-0">Owner</span>
              </li>

              {selected.map((u) => (
                <li key={u.id} className="flex items-center justify-between gap-3 py-2.5">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="w-8 h-8 rounded-full bg-surface-container flex items-center justify-center font-label text-label-sm text-on-surface-variant shrink-0">{u.initials}</span>
                    <div className="min-w-0">
                      <p className="font-label text-label-lg text-on-surface truncate">{u.displayName}</p>
                      <p className="font-body text-body-sm text-on-surface-variant truncate">{u.email}</p>
                    </div>
                  </div>
                  <button type="button" aria-pressed="true" onClick={() => toggleMember(u)}
                    className="px-3 py-1 rounded-full bg-primary-container text-on-primary-container font-label text-label-sm">
                    <span>Added</span>
                  </button>
                </li>
              ))}

              {results.filter((r) => !selected.some((s) => s.id === r.id)).map((u) => (
                <li key={u.id} className="flex items-center justify-between gap-3 py-2.5">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="w-8 h-8 rounded-full bg-surface-container flex items-center justify-center font-label text-label-sm text-on-surface-variant shrink-0">{u.initials}</span>
                    <div className="min-w-0">
                      <p className="font-label text-label-lg text-on-surface truncate">{u.displayName}</p>
                      <p className="font-body text-body-sm text-on-surface-variant truncate">{u.email}</p>
                    </div>
                  </div>
                  <button type="button" aria-pressed="false" onClick={() => toggleMember(u)}
                    className="px-3 py-1 rounded-full bg-surface-container-low text-on-surface-variant border border-outline-variant font-label text-label-sm">
                    <span>Add</span>
                  </button>
                </li>
              ))}
            </ul>
            {query.trim().length >= 2 && results.length === 0 && selected.length === 0 && (
              <p className="font-body text-body-sm text-on-surface-variant text-center py-2">
                No registered users match “{query.trim()}”. They need an account before you can add them.
              </p>
            )}
          </article>
        </section>

        {/* Primary Submit */}
        <div className="pt-2">
          <button type="submit" form="group-form" disabled={busy}
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-3.5 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100 disabled:opacity-70">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">group_add</span>
            <span className="font-label text-label-lg">{busy ? 'Creating…' : 'Create Group'}</span>
          </button>
        </div>
      </main>
    </Page>
  );
}
