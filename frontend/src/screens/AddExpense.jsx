import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { GlassHeader } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular, CATEGORY_ICONS } from '../components/glassStyles.jsx';
import { apiGet, apiPost, apiPut, apiDelete, apiError } from '../lib/api.js';
import { toPaisa, rupees } from '../lib/format.js';
import { Page } from './Dashboard.jsx';

const CATEGORIES = ['Food', 'Transport', 'Academics', 'Utilities', 'Other'];
const METHODS = ['JazzCash', 'Cash', 'SadaPay', 'Easypaisa'];

/**
 * Add Expense: amount card, Personal / Split with Group scope, details and
 * the group split panel. Also serves as the EDIT screen ( ?edit=<id> ) with
 * a quiet delete action — deletion is required app functionality with no
 * dedicated surface in the uploaded design set.
 */
export default function AddExpense() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const editId = params.get('edit');

  const [amount, setAmount] = useState('');
  const [scope, setScope] = useState(params.get('scope') === 'group' && params.get('group') ? 'group' : 'personal');
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('Food');
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [payment, setPayment] = useState('JazzCash');
  const [groupId, setGroupId] = useState(params.get('group') || '');
  const [groups, setGroups] = useState([]);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!editId) {
      apiGet('/groups').then((body) => {
        setGroups(body.data.groups);
        if (!params.get('group') && body.data.groups.length && scope === 'group') {
          setGroupId(body.data.groups[0].id);
        }
      }).catch(() => setGroups([]));
    } else {
      apiGet(`/transactions/${editId}`)
        .then((body) => {
          const t = body.data;
          setAmount(rupees(t.amountPaisa));
          setTitle(t.description);
          setCategory(t.categoryName || 'Other');
          setDate(t.occurredAt);
          setPayment(t.paymentMethod);
          setNote(t.note || '');
        })
        .catch((err) => setError(apiError(err)));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [editId]);

  const selectedGroup = groups.find((g) => g.id === groupId);
  const myShare = useMemo(() => {
    const paisa = toPaisa(amount);
    if (scope !== 'group' || !selectedGroup || !paisa) return null;
    const n = selectedGroup.memberCount;
    return n > 0 ? Math.floor(paisa / n) : null;
  }, [scope, selectedGroup, amount]);

  async function submit(e) {
    e.preventDefault();
    const paisa = toPaisa(amount);
    if (!paisa || paisa <= 0) {
      setError({ message: 'Enter an amount greater than 0' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      if (editId) {
        await apiPut(`/transactions/${editId}`, {
          amountPaisa: paisa,
          categoryId: null,
          occurredAt: date,
          paymentMethod: payment,
          description: title.trim(),
          note: note.trim() || null,
        });
        navigate('/expenses', { replace: true });
        return;
      }
      if (scope === 'group') {
        if (!groupId) {
          setError({ message: 'Select a group to split with' });
          setBusy(false);
          return;
        }
        await apiPost(`/groups/${groupId}/expenses`, {
          amountPaisa: paisa,
          description: title.trim(),
          category,
          occurredOn: date,
          paymentMethod: payment,
        });
        navigate(`/groups/${groupId}`, { replace: true });
      } else {
        await apiPost('/transactions', {
          amountPaisa: paisa,
          occurredAt: date,
          paymentMethod: payment,
          description: title.trim(),
          note: note.trim() || null,
        });
        navigate('/expenses', { replace: true });
      }
    } catch (err) {
      setError(apiError(err));
      setBusy(false);
    }
  }

  async function remove() {
    if (!editId) return;
    setBusy(true);
    setError(null);
    try {
      await apiDelete(`/transactions/${editId}`);
      navigate('/expenses', { replace: true });
    } catch (err) {
      setError(apiError(err));
      setBusy(false);
    }
  }

  return (
    <Page>
      <GlassHeader variant="contextual" title={editId ? 'Edit Expense' : 'Add Expense'}
        backTo={params.get('group') ? `/groups/${params.get('group')}` : '/dashboard'}
        backLabel={params.get('group') ? 'Back to group' : 'Back to Dashboard'} />
      <main className="flex-1 px-4 pt-4 pb-10 flex flex-col gap-4">
        {error && (
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        )}

        {/* Amount Entry */}
        <section aria-labelledby="amount-heading">
          <article data-glass-target="amount-card" className={GLASS_CARD_CLASS + ' p-5'}>
            <Specular />
            <label id="amount-heading" htmlFor="expense-amount" className="relative block font-label text-label-md text-on-surface-variant mb-2">Amount</label>
            <div className="relative flex items-baseline gap-2">
              <span className="font-headline text-headline-md text-on-surface-variant">PKR</span>
              <input id="expense-amount" type="text" inputMode="numeric" value={amount}
                onChange={(e) => setAmount(e.target.value)} aria-label="Expense amount in PKR" placeholder="0"
                className="w-full bg-transparent border-0 p-0 font-display text-display-lg-mobile text-on-surface tabular-nums focus:ring-0 focus:outline-none placeholder:text-outline-variant" />
            </div>
          </article>
        </section>

        {/* Expense Type Switch */}
        {!editId && (
          <section aria-label="Expense scope">
            <div data-glass-surface="card" className="grid grid-cols-2 gap-2 p-1 rounded-lg bg-surface-container border border-outline-variant">
              <button type="button" data-scope="personal" aria-pressed={scope === 'personal'} data-glass-surface="pill"
                onClick={() => setScope('personal')}
                className={`scope-btn py-2 px-3 rounded-[10px] font-label text-label-md transition-colors duration-100 ${scope === 'personal' ? 'bg-surface text-primary shadow-sm' : 'text-on-surface-variant hover:text-on-surface'}`}>
                <span>Personal</span>
              </button>
              <button type="button" data-scope="group" aria-pressed={scope === 'group'} data-glass-surface="pill"
                onClick={() => setScope('group')}
                className={`scope-btn py-2 px-3 rounded-[10px] font-label text-label-md transition-colors duration-100 ${scope === 'group' ? 'bg-surface text-primary shadow-sm' : 'text-on-surface-variant hover:text-on-surface'}`}>
                <span>Split with Group</span>
              </button>
            </div>
          </section>
        )}

        {/* Details */}
        <section aria-labelledby="details-heading">
          <h2 id="details-heading" className="sr-only">Expense Details</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4 flex flex-col gap-4'}>
            <div>
              <label htmlFor="expense-title" className="block font-label text-label-md text-on-surface-variant mb-1.5">Title</label>
              <input id="expense-title" type="text" required value={title} onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g. Careem ride, Mess bill"
                className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface placeholder:text-secondary-text focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>

            <div>
              <span className="block font-label text-label-md text-on-surface-variant mb-2">Category</span>
              <div className="flex flex-wrap gap-2" role="radiogroup" aria-label="Expense category">
                {CATEGORIES.map((c) => (
                  <button key={c} type="button" role="radio" aria-checked={category === c} data-glass-surface="pill"
                    onClick={() => setCategory(c)}
                    className={`cat-chip inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full font-label text-label-md transition-colors duration-100 ${
                      category === c
                        ? 'bg-primary text-on-primary'
                        : 'bg-surface-container-low text-on-surface-variant border border-outline-variant hover:border-primary/40'
                    }`}>
                    <span className="material-symbols-outlined text-[16px]" aria-hidden="true">{CATEGORY_ICONS[c] || CATEGORY_ICONS.Other}</span>
                    <span>{c}</span>
                  </button>
                ))}
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor="expense-date" className="block font-label text-label-md text-on-surface-variant mb-1.5">Date</label>
                <input id="expense-date" type="date" required value={date} onChange={(e) => setDate(e.target.value)}
                  className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3 py-2.5 font-body text-body-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label htmlFor="expense-payment" className="block font-label text-label-md text-on-surface-variant mb-1.5">Paid via</label>
                <select id="expense-payment" value={payment} onChange={(e) => setPayment(e.target.value)}
                  className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
                  {METHODS.map((m) => <option key={m}>{m}</option>)}
                </select>
              </div>
            </div>

            <div>
              <label htmlFor="expense-note" className="block font-label text-label-md text-on-surface-variant mb-1.5">
                Note <span className="text-secondary-text">(optional)</span>
              </label>
              <input id="expense-note" type="text" value={note} onChange={(e) => setNote(e.target.value)}
                className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>
          </article>
        </section>

        {/* Group Split Options */}
        {!editId && scope === 'group' && (
          <section id="group-split-panel" aria-labelledby="group-split-heading">
            <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4 flex flex-col gap-3'}>
              <div className="flex items-center justify-between">
                <h2 id="group-split-heading" className="font-title text-title-md text-on-surface">Group Split</h2>
                <span className="font-label text-label-sm text-primary bg-primary-container px-2.5 py-0.5 rounded-full">Equal Split</span>
              </div>
              <div>
                <label htmlFor="split-group-select" className="block font-label text-label-md text-on-surface-variant mb-1.5">Select Group</label>
                <select id="split-group-select" value={groupId} onChange={(e) => setGroupId(e.target.value)}
                  className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
                  {groups.length === 0 && <option value="">No groups yet</option>}
                  {groups.map((g) => (
                    <option key={g.id} value={g.id}>{g.name} ({g.memberCount} members)</option>
                  ))}
                </select>
              </div>
              <div className="flex items-center justify-between pt-2 border-t border-outline-variant">
                <span className="font-body text-body-sm text-on-surface-variant">
                  Your share (1 of {selectedGroup ? selectedGroup.memberCount : '—'})
                </span>
                <span className="font-label text-label-lg text-on-surface tabular-nums">
                  {myShare != null ? `PKR ${rupees(myShare)}` : 'PKR 0'}
                </span>
              </div>
            </article>
          </section>
        )}

        {/* Primary Submit */}
        <div className="pt-2">
          <button type="submit" onClick={submit} disabled={busy}
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-3.5 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100 disabled:opacity-70">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">check</span>
            <span className="font-label text-label-lg">{busy ? 'Saving…' : 'Save Expense'}</span>
          </button>
        </div>

        {editId && (
          <button type="button" onClick={remove} disabled={busy}
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-3 rounded-lg bg-surface text-on-error-container border border-outline-variant shadow-[0_1px_2px_rgba(32,40,36,0.04)] hover:bg-error-container/50 active:scale-[0.98] transition-colors duration-100">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">delete</span>
            <span className="font-label text-label-lg">Delete Expense</span>
          </button>
        )}
      </main>
    </Page>
  );
}
