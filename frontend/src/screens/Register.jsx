import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import { GlassToggle, Modal } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, Specular } from '../components/glassStyles.jsx';

/**
 * Registration mirrors the sign-in design (the uploaded set contains the
 * sign-in screen; registration is required app functionality and reuses its
 * exact card, header and footer language). After registering, the ten
 * recovery codes are shown once.
 */
export default function Register() {
  const { register, errorOf } = useAuth();
  const navigate = useNavigate();
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [institution, setInstitution] = useState('');
  const [password, setPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [codes, setCodes] = useState(null);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const data = await register({
        displayName: displayName.trim(),
        email: email.trim(),
        password,
        institution: institution.trim() || null,
      });
      setCodes(data.recoveryCodes);
    } catch (err) {
      const e2 = errorOf(err);
      setError(e2);
      if (e2.fieldErrors && Object.keys(e2.fieldErrors).length) {
        setError({ ...e2, message: Object.values(e2.fieldErrors)[0] });
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen w-full max-w-[390px] mx-auto px-4 py-8 flex flex-col justify-between relative">
      <header className="flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-[10px] bg-primary flex items-center justify-center text-on-primary">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">account_balance_wallet</span>
          </div>
          <span className="font-headline text-headline-md text-on-surface tracking-tight">SPENDY</span>
        </div>
        <GlassToggle />
      </header>

      <main className="my-auto py-8 flex flex-col gap-6">
        <div className="px-1">
          <h1 className="font-display text-display-lg-mobile text-on-surface mb-1">Create Account</h1>
          <p className="font-body text-body-md text-on-surface-variant">Track campus expenses and hostel splits in PKR.</p>
        </div>

        <article data-glass-target="auth-card" className={GLASS_CARD_CLASS + ' flex flex-col gap-4'}>
          <Specular />
          {error && (
            <div className="relative rounded-[10px] bg-error-container px-3 py-2">
              <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
            </div>
          )}
          <form onSubmit={submit} className="relative flex flex-col gap-4">
            <div>
              <label htmlFor="reg-name" className="block font-label text-label-md text-on-surface-variant mb-1.5">Full Name</label>
              <input id="reg-name" type="text" required value={displayName} onChange={(e) => setDisplayName(e.target.value)}
                autoComplete="name"
                className="w-full rounded-[10px] border border-outline-variant bg-surface/80 px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>
            <div>
              <label htmlFor="reg-email" className="block font-label text-label-md text-on-surface-variant mb-1.5">University Email</label>
              <input id="reg-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
                className="w-full rounded-[10px] border border-outline-variant bg-surface/80 px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>
            <div>
              <label htmlFor="reg-inst" className="block font-label text-label-md text-on-surface-variant mb-1.5">
                Institution <span className="text-secondary-text">(optional)</span>
              </label>
              <input id="reg-inst" type="text" value={institution} onChange={(e) => setInstitution(e.target.value)}
                placeholder="e.g. FAST-NUCES Islamabad"
                className="w-full rounded-[10px] border border-outline-variant bg-surface/80 px-3.5 py-2.5 font-body text-body-md text-on-surface placeholder:text-secondary-text focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>
            <div>
              <label htmlFor="reg-password" className="block font-label text-label-md text-on-surface-variant mb-1.5">Password</label>
              <div className="relative">
                <input id="reg-password" type={showPw ? 'text' : 'password'} required minLength={8} value={password}
                  onChange={(e) => setPassword(e.target.value)} autoComplete="new-password"
                  className="w-full rounded-[10px] border border-outline-variant bg-surface/80 pl-3.5 pr-10 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
                <button type="button" onClick={() => setShowPw(!showPw)} aria-label={showPw ? 'Hide password' : 'Show password'}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-secondary-text hover:text-on-surface">
                  <span className="material-symbols-outlined text-[20px]" aria-hidden="true">{showPw ? 'visibility_off' : 'visibility'}</span>
                </button>
              </div>
            </div>
            <div className="pt-1">
              <button type="submit" disabled={busy}
                className="w-full inline-flex items-center justify-center gap-2 px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100 disabled:opacity-70">
                <span className="font-label text-label-lg">{busy ? 'Creating…' : 'Create Account'}</span>
              </button>
            </div>
          </form>
        </article>
      </main>

      <footer className="text-center py-2">
        <p className="font-body text-body-sm text-on-surface-variant">
          Already have an account?
          <Link to="/signin" className="font-label text-label-md text-primary hover:underline ml-1">Sign In</Link>
        </p>
      </footer>

      {codes && (
        <Modal title="Save your recovery codes">
          <p className="font-body text-body-sm text-on-surface-variant mb-3">
            These ten one-time codes are the only way back into your account if you forget
            your password. They are shown once — copy them now and keep them safe.
          </p>
          <div className="rounded-[10px] bg-surface-container-low border border-outline-variant p-3 mb-3">
            <ul className="grid grid-cols-2 gap-1.5">
              {codes.map((c) => (
                <li key={c} className="font-mono text-mono-sm tracking-widest text-on-surface text-center bg-surface border border-outline-variant rounded-[6px] py-1.5">{c}</li>
              ))}
            </ul>
          </div>
          <button type="button"
            onClick={() => { setCodes(null); navigate('/dashboard', { replace: true }); }}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100">
            <span className="font-label text-label-lg">I Saved My Codes</span>
          </button>
        </Modal>
      )}
    </div>
  );
}
