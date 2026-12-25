import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { GlassHeader } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular } from '../components/glassStyles.jsx';
import { apiGet, apiPost, apiError } from '../lib/api.js';
import { toPaisa, rupees, initials } from '../lib/format.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { Page } from './Dashboard.jsx';

const METHODS = [
  { id: 'JazzCash', icon: 'smartphone' },
  { id: 'Easypaisa', icon: 'account_balance_wallet' },
  { id: 'SadaPay / Bank Transfer', icon: 'account_balance' },
  { id: 'Cash', icon: 'payments' },
];

/** Settle Up: payer → payee card with amount, payment method, optional note. */
export default function SettleUp() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [group, setGroup] = useState(null);
  const [members, setMembers] = useState([]);
  const [toUserId, setToUserId] = useState(null);
  const [amount, setAmount] = useState('');
  const [method, setMethod] = useState('JazzCash');
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    apiGet(`/groups/${id}`)
      .then((body) => {
        setGroup(body.data);
        const creditors = body.data.members.filter((m) => m.netPaisa < 0);
        const list = creditors.length ? creditors : body.data.members.filter((m) => m.netPaisa !== 0);
        setMembers(list);
        if (list.length) {
          setToUserId(list[0].userId);
          setAmount(rupees(Math.abs(list[0].netPaisa)));
        }
      })
      .catch((err) => setError(apiError(err)));
  }, [id]);

  function pickMember(userId) {
    setToUserId(userId);
    const m = members.find((x) => x.userId === userId);
    if (m) setAmount(rupees(Math.abs(m.netPaisa)));
  }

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
      await apiPost(`/groups/${id}/settlements`, { toUserId, amountPaisa: paisa, method, note: note.trim() || null });
      navigate(`/groups/${id}`, { replace: true });
    } catch (err) {
      setError(apiError(err));
      setBusy(false);
    }
  }

  const payee = members.find((m) => m.userId === toUserId);

  return (
    <Page>
      <GlassHeader variant="contextual" title="Settle Up" backTo={`/groups/${id}`} backLabel="Back to group" />
      <main className="flex-1 px-4 pt-4 pb-10 flex flex-col gap-4">
        {error && (
          <div className="rounded-[10px] bg-error-container px-3 py-2">
            <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
          </div>
        )}

        {/* Payment Summary */}
        <section aria-labelledby="settle-summary-heading">
          <article data-glass-target="summary-card" className={GLASS_CARD_CLASS + ' p-5'}>
            <Specular />
            {payee ? (
              <div className="relative flex items-center gap-3 mb-4">
                <span className="w-10 h-10 rounded-full bg-primary-container flex items-center justify-center font-label text-label-md text-on-primary-container">
                  {initials(user?.displayName || 'Me')}
                </span>
                <span className="material-symbols-outlined text-[20px] text-secondary-text" aria-hidden="true">arrow_forward</span>
                <span className="w-10 h-10 rounded-full bg-surface-container flex items-center justify-center font-label text-label-md text-on-surface">
                  {payee.initials}
                </span>
                <div className="min-w-0 ml-1">
                  <h1 id="settle-summary-heading" className="font-title text-title-md text-on-surface truncate">
                    Paying {payee.displayName}
                  </h1>
                  <p className="font-body text-body-sm text-on-surface-variant">{group?.name}</p>
                </div>
              </div>
            ) : (
              <div className="relative py-4">
                <h1 id="settle-summary-heading" className="font-title text-title-md text-on-surface">Nothing to settle</h1>
                <p className="font-body text-body-sm text-on-surface-variant">Everyone in this group is even.</p>
              </div>
            )}
            <div className="relative flex items-baseline gap-2 pt-3 border-t border-outline-variant/70">
              <span className="font-headline text-headline-md text-on-surface-variant">PKR</span>
              <input id="settle-amount" type="text" inputMode="numeric" value={amount}
                onChange={(e) => setAmount(e.target.value)} aria-label="Settlement amount in PKR"
                className="w-full bg-transparent border-0 p-0 font-display text-display-lg-mobile text-on-surface tabular-nums focus:ring-0 focus:outline-none" />
            </div>
          </article>
        </section>

        {/* Payment Method */}
        <section aria-labelledby="payment-method-heading">
          <h2 id="payment-method-heading" className="font-label text-label-md text-on-surface-variant mb-2 px-1">Payment Method</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4'}>
            <ul className="divide-y divide-outline-variant" role="radiogroup" aria-label="Payment method">
              {METHODS.map((m) => (
                <li key={m.id}>
                  <button type="button" role="radio" aria-checked={method === m.id}
                    onClick={() => setMethod(m.id)}
                    className="pay-method w-full flex items-center justify-between gap-3 py-3.5 text-left">
                    <div className="flex items-center gap-3">
                      <span className={`w-8 h-8 rounded-[10px] flex items-center justify-center ${method === m.id ? 'bg-primary-container text-primary' : 'bg-surface-container text-on-surface-variant'}`}>
                        <span className="material-symbols-outlined text-[18px]" aria-hidden="true">{m.icon}</span>
                      </span>
                      <span className="font-body text-body-md text-on-surface">{m.id}</span>
                    </div>
                    <span className={`material-symbols-outlined text-[20px] ${method === m.id ? 'text-primary' : 'text-secondary-text'}`} aria-hidden="true">
                      {method === m.id ? 'radio_button_checked' : 'radio_button_unchecked'}
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          </article>
        </section>

        {/* Reference Note */}
        <section aria-label="Settlement note">
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' p-4'}>
            <label htmlFor="settle-note" className="block font-label text-label-md text-on-surface-variant mb-1.5">Note (Optional)</label>
            <input id="settle-note" type="text" value={note} onChange={(e) => setNote(e.target.value)}
              placeholder="e.g. Dec mess and Wi-Fi share"
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface placeholder:text-secondary-text focus:border-primary focus:ring-1 focus:ring-primary" />
          </article>
        </section>

        {/* Primary Submit */}
        <div className="pt-2">
          <button type="submit" onClick={submit} disabled={busy || !payee}
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-3.5 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100 disabled:opacity-70">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">check_circle</span>
            <span className="font-label text-label-lg">{busy ? 'Recording…' : 'Record Settlement'}</span>
          </button>
        </div>
      </main>
    </Page>
  );
}
