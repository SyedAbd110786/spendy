import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { GlassHeader, BottomNav, Fab, Modal } from '../components/Shell.jsx';
import { GLASS_CARD_CLASS, WHITE_CARD_CLASS, Specular } from '../components/glassStyles.jsx';
import { apiGet, apiPut, apiError } from '../lib/api.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { initials } from '../lib/format.js';
import { Page } from './Dashboard.jsx';

/** Profile tab: identity card, preferences, account, sign out. */
export default function Profile() {
  const { user, setUser, logout } = useAuth();
  const navigate = useNavigate();
  const [editOpen, setEditOpen] = useState(false);
  const [pwOpen, setPwOpen] = useState(false);
  const [alerts, setAlerts] = useState(() => localStorage.getItem('spendy-spending-alerts') !== 'off');
  const [reminders, setReminders] = useState(() => localStorage.getItem('spendy-settlement-reminders') !== 'off');

  useEffect(() => {
    apiGet('/me').then((body) => setUser(body.data)).catch(() => { /* keep cached */ });
  }, [setUser]);

  function toggle(key, value, setter) {
    setter(value);
    try { localStorage.setItem(key, value ? 'on' : 'off'); } catch (e) { /* private mode */ }
  }

  async function signOut() {
    await logout();
    navigate('/signin', { replace: true });
  }

  return (
    <Page>
      <GlassHeader />
      <main className="flex-1 px-4 pt-4 pb-32 flex flex-col gap-4">
        {/* Student Identity Card */}
        <section aria-labelledby="profile-identity-heading" className="relative">
          <article data-glass-target="summary-card" className={GLASS_CARD_CLASS + ' p-4 flex items-center gap-3.5'}>
            <Specular />
            <div className="relative w-14 h-14 rounded-full bg-primary-container/85 border border-surface/80 flex items-center justify-center text-on-primary-container font-headline text-headline-md shrink-0">
              {initials(user?.displayName)}
            </div>
            <div className="relative min-w-0 flex-1">
              <h1 id="profile-identity-heading" className="font-title text-title-md text-on-surface truncate">{user?.displayName}</h1>
              <p className="font-body text-body-sm text-on-surface-variant truncate">{user?.email}</p>
              {user?.institution && (
                <p className="font-label text-label-sm text-primary mt-0.5 truncate">{user.institution}</p>
              )}
            </div>
          </article>
        </section>

        {/* Preferences */}
        <section aria-labelledby="preferences-heading">
          <h2 id="preferences-heading" className="font-label text-label-md text-on-surface-variant mb-2 px-1">Preferences</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4'}>
            <ul className="divide-y divide-outline-variant">
              <li className="flex items-center justify-between gap-3 py-3.5">
                <div className="flex items-center gap-3 min-w-0">
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">payments</span>
                  <span className="font-body text-body-md text-on-surface">Default Currency</span>
                </div>
                <span className="font-label text-label-md text-on-surface-variant shrink-0">PKR (Rs)</span>
              </li>
              <li>
                <button type="button" onClick={() => navigate('/expenses')}
                  className="w-full flex items-center justify-between gap-3 py-3.5 hover:opacity-80 transition-opacity duration-100">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">history</span>
                    <span className="font-body text-body-md text-on-surface">Transaction History</span>
                  </div>
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">chevron_right</span>
                </button>
              </li>
              <li className="flex items-center justify-between gap-3 py-3.5">
                <div className="flex items-center gap-3 min-w-0">
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">notifications</span>
                  <span className="font-body text-body-md text-on-surface">Monthly Spending Alerts</span>
                </div>
                <button type="button" role="switch" aria-checked={alerts} aria-label="Toggle Monthly Spending Alerts"
                  onClick={() => toggle('spendy-spending-alerts', !alerts, setAlerts)}
                  className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary ${alerts ? 'bg-primary justify-end' : 'bg-surface-container-high justify-start'}`}>
                  <span className="w-5 h-5 rounded-full bg-on-primary shadow-sm" />
                </button>
              </li>
              <li className="flex items-center justify-between gap-3 py-3.5">
                <div className="flex items-center gap-3 min-w-0">
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">group</span>
                  <span className="font-body text-body-md text-on-surface">Group Settlement Reminders</span>
                </div>
                <button type="button" role="switch" aria-checked={reminders} aria-label="Toggle Group Settlement Reminders"
                  onClick={() => toggle('spendy-settlement-reminders', !reminders, setReminders)}
                  className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary ${reminders ? 'bg-primary justify-end' : 'bg-surface-container-high justify-start'}`}>
                  <span className="w-5 h-5 rounded-full bg-on-primary shadow-sm" />
                </button>
              </li>
            </ul>
          </article>
        </section>

        {/* Account */}
        <section aria-labelledby="account-heading">
          <h2 id="account-heading" className="font-label text-label-md text-on-surface-variant mb-2 px-1">Account</h2>
          <article data-glass-surface="card" className={WHITE_CARD_CLASS + ' px-4'}>
            <ul className="divide-y divide-outline-variant">
              <li>
                <button type="button" onClick={() => setEditOpen(true)}
                  className="w-full flex items-center justify-between gap-3 py-3.5 hover:opacity-80 transition-opacity duration-100">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">person</span>
                    <span className="font-body text-body-md text-on-surface">Edit Profile</span>
                  </div>
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">chevron_right</span>
                </button>
              </li>
              <li>
                <button type="button" onClick={() => setPwOpen(true)}
                  className="w-full flex items-center justify-between gap-3 py-3.5 hover:opacity-80 transition-opacity duration-100">
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">lock</span>
                    <span className="font-body text-body-md text-on-surface">Change Password</span>
                  </div>
                  <span className="material-symbols-outlined text-[20px] text-secondary-text shrink-0" aria-hidden="true">chevron_right</span>
                </button>
              </li>
            </ul>
          </article>
        </section>

        {/* Sign Out */}
        <section aria-label="Session" className="pt-1">
          <button type="button" onClick={signOut} data-glass-surface="card"
            className="w-full inline-flex items-center justify-center gap-2 px-4 py-3 rounded-lg bg-surface text-on-error-container border border-outline-variant shadow-[0_1px_2px_rgba(32,40,36,0.04)] hover:bg-error-container/50 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary transition-colors duration-100">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">logout</span>
            <span className="font-label text-label-lg">Log Out</span>
          </button>
        </section>
      </main>

      <Fab />
      <BottomNav />

      {editOpen && <EditProfileModal user={user} onClose={() => setEditOpen(false)} setUser={setUser} />}
      {pwOpen && <ChangePasswordModal onClose={() => setPwOpen(false)} />}
    </Page>
  );
}

function EditProfileModal({ user, onClose, setUser }) {
  const [displayName, setDisplayName] = useState(user?.displayName || '');
  const [institution, setInstitution] = useState(user?.institution || '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const body = await apiPut('/me', { displayName: displayName.trim(), institution: institution.trim() });
      setUser(body.data);
      onClose();
    } catch (err) {
      setError(apiError(err));
      setBusy(false);
    }
  }

  return (
    <Modal title="Edit Profile" onClose={onClose}>
      {error && (
        <div className="rounded-[10px] bg-error-container px-3 py-2 mb-3">
          <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
        </div>
      )}
      <form onSubmit={submit} className="flex flex-col gap-3">
        <div>
          <label htmlFor="ep-name" className="block font-label text-label-md text-on-surface-variant mb-1.5">Full Name</label>
          <input id="ep-name" type="text" required value={displayName} onChange={(e) => setDisplayName(e.target.value)}
            className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
        </div>
        <div>
          <label htmlFor="ep-inst" className="block font-label text-label-md text-on-surface-variant mb-1.5">Institution</label>
          <input id="ep-inst" type="text" value={institution} onChange={(e) => setInstitution(e.target.value)}
            className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
        </div>
        <button type="submit" disabled={busy}
          className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100 disabled:opacity-70">
          <span className="font-label text-label-lg">{busy ? 'Saving…' : 'Save Profile'}</span>
        </button>
      </form>
    </Modal>
  );
}

function ChangePasswordModal({ onClose }) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await apiPut('/me/password', { currentPassword, newPassword });
      setDone(true);
    } catch (err) {
      const e2 = apiError(err);
      setError(e2.fieldErrors && Object.keys(e2.fieldErrors).length
        ? { ...e2, message: Object.values(e2.fieldErrors)[0] } : e2);
    } finally {
      setBusy(false);
    }
  }

  return (
    <Modal title="Change Password" onClose={onClose}>
      {error && (
        <div className="rounded-[10px] bg-error-container px-3 py-2 mb-3">
          <p className="font-body text-body-sm text-on-error-container">{error.message}</p>
        </div>
      )}
      {done ? (
        <div className="flex flex-col gap-3">
          <div className="rounded-[10px] bg-primary-container px-3 py-2">
            <p className="font-body text-body-sm text-on-primary-container">Password changed — other devices were signed out.</p>
          </div>
          <button type="button" onClick={onClose}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 transition-opacity duration-100">
            <span className="font-label text-label-lg">Done</span>
          </button>
        </div>
      ) : (
        <form onSubmit={submit} className="flex flex-col gap-3">
          <div>
            <label htmlFor="cp-current" className="block font-label text-label-md text-on-surface-variant mb-1.5">Current password</label>
            <input id="cp-current" type="password" required value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)}
              autoComplete="current-password"
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>
          <div>
            <label htmlFor="cp-new" className="block font-label text-label-md text-on-surface-variant mb-1.5">New password</label>
            <input id="cp-new" type="password" required minLength={8} value={newPassword} onChange={(e) => setNewPassword(e.target.value)}
              autoComplete="new-password"
              className="w-full rounded-[10px] border border-outline-variant bg-surface-container-low px-3.5 py-2.5 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary" />
          </div>
          <button type="submit" disabled={busy}
            className="w-full inline-flex items-center justify-center px-4 py-3 rounded-lg bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] transition-opacity duration-100 disabled:opacity-70">
            <span className="font-label text-label-lg">{busy ? 'Saving…' : 'Change Password'}</span>
          </button>
        </form>
      )}
    </Modal>
  );
}
