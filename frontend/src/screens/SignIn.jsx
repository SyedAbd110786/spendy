import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import { GlassToggle, Modal } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, Specular } from '../components/glassStyles.jsx';
import { apiPost } from '../lib/api.js';

export default function SignIn() {
  const { login, errorOf } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [forgot, setForgot] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email.trim(), password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(errorOf(err));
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
          <h1 className="font-display text-display-lg-mobile text-on-surface mb-1">Welcome back</h1>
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
              <label htmlFor="auth-email" className="block font-label text-label-md text-on-surface-variant mb-1.5">University Email</label>
              <input id="auth-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
                className="w-full rounded-[10px] border border-outline-variant bg-surface/80 px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
            </div>
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label htmlFor="auth-password" className="font-label text-label-md text-on-surface-variant">Password</label>
                <button type="button" onClick={() => setForgot(true)}
                  className="font-label text-label-sm text-primary hover:underline">Forgot password?</button>
              </div>
              <div className="relative">
                <input id="auth-password" type={showPw ? 'text' : 'password'} required value={password}
                  onChange={(e) => setPassword(e.target.value)} autoComplete="current-password"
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
                <span className="font-label text-label-lg">{busy ? 'Signing In…' : 'Sign In'}</span>
              </button>
            </div>
          </form>
        </article>
      </main>

      <footer className="text-center py-2">
        <p className="font-body text-body-sm text-on-surface-variant">
          New to SPENDY?
          <Link to="/register" className="font-label text-label-md text-primary hover:underline ml-1">Create Account</Link>
        </p>
      </footer>

      {forgot && <ForgotPassword onClose={() => setForgot(false)} />}
    </div>
  );
}

/**
 * Two-step recovery per the backend contract: verify a recovery code (issues
 * a session), then set a new password via /auth/password-reset/confirm. All
 * sessions are revoked afterwards, so the user signs in with the new password.
 */
function ForgotPassword({ onClose }) {
  const { refresh, errorOf } = useAuth();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);

  async function verify(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await apiPost('/auth/recovery/verify', { email: email.trim(), code: code.trim() });
      await refresh();
      setStep(2);
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setBusy(false);
    }
  }

  async function reset(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await apiPost('/auth/password-reset/confirm', { newPassword });
      setDone(true);
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Modal title="Forgot password" onClose={onClose}>
      {error && (
        <div className="rounded-[10px] bg-error-container px-3 py-2 mb-3">
          <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
        </div>
      )}
      {done ? (
        <div className="flex flex-col gap-3">
          <div className="rounded-[10px] bg-primary-container px-3 py-2">
            <p className="font-body text-body-sm text-on-primary-container">
              Password updated. All sessions were signed out — sign in with your new password.
            </p>
          </div>
          <button type="button" onClick={onClose}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100">
            <span className="font-label text-label-lg">Back to Sign In</span>
          </button>
        </div>
      ) : step === 1 ? (
        <form onSubmit={verify} className="flex flex-col gap-3">
          <p className="font-body text-body-sm text-on-surface-variant">
            Enter your email and one of the ten recovery codes you saved when registering.
          </p>
          <div>
            <label htmlFor="fp-email" className="block font-label text-label-md text-on-surface-variant mb-1.5">University Email</label>
            <input id="fp-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>
          <div>
            <label htmlFor="fp-code" className="block font-label text-label-md text-on-surface-variant mb-1.5">Recovery code</label>
            <input id="fp-code" type="text" required value={code} onChange={(e) => setCode(e.target.value.toUpperCase())}
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-mono text-mono-sm tracking-widest text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>
          <button type="submit" disabled={busy}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100 disabled:opacity-70">
            <span className="font-label text-label-lg">{busy ? 'Verifying…' : 'Verify Code'}</span>
          </button>
        </form>
      ) : (
        <form onSubmit={reset} className="flex flex-col gap-3">
          <p className="font-body text-body-sm text-on-surface-variant">Code verified. Choose a new password (at least 8 characters).</p>
          <div>
            <label htmlFor="fp-new" className="block font-label text-label-md text-on-surface-variant mb-1.5">New password</label>
            <input id="fp-new" type="password" required minLength={8} value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)} autoComplete="new-password"
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>
          <button type="submit" disabled={busy}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100 disabled:opacity-70">
            <span className="font-label text-label-lg">{busy ? 'Saving…' : 'Save New Password'}</span>
          </button>
        </form>
      )}
    </Modal>
  );
}
