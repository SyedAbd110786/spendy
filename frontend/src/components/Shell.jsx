import { NavLink, useNavigate } from 'react-router-dom';
import { useGlass } from '../glass/GlassContext.jsx';
import { useAuth } from '../auth/AuthContext.jsx';
import { GLASS_PILL_STYLE, GLASS_NAV_STYLE, HEADER_CLASS, NAV_CLASS, Specular } from './glassStyles.jsx';
import { initials } from '../lib/format.js';

/** The Liquid Glass switch used in every header (design markup, verbatim classes). */
export function GlassToggle() {
  const glass = useGlass();
  const on = glass.on;
  return (
    <button type="button" role="switch" aria-checked={on} aria-label="Toggle Liquid Glass theme"
      onClick={glass.toggle}
      className="inline-flex items-center gap-2 rounded-full py-1 pl-1 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary">
      <span className="font-label text-label-sm text-on-surface">Liquid Glass</span>
      <span className={`w-10 h-6 rounded-full p-0.5 flex items-center shadow-inner transition-colors duration-100 ${on ? 'bg-primary justify-end' : 'bg-surface-container-high ring-1 ring-inset ring-outline-variant justify-start'}`}>
        <span className={`w-5 h-5 rounded-full shadow-sm transition-transform duration-100 ${on ? 'bg-on-primary' : 'bg-on-surface-variant'}`} />
      </span>
    </button>
  );
}

/**
 * Floating liquid-glass header. variant "brand": logo + title + toggle +
 * avatar. variant "contextual": back arrow + title + toggle.
 */
export function GlassHeader({ variant = 'brand', title, backTo, backLabel }) {
  const navigate = useNavigate();
  const { user } = useAuth();
  const brand = (
    <div className="relative flex items-center gap-2.5 min-w-0">
      <div className="w-8 h-8 rounded-[10px] bg-primary flex items-center justify-center text-on-primary shrink-0">
        <span className="material-symbols-outlined text-[18px]" aria-hidden="true">account_balance_wallet</span>
      </div>
      <span className="font-headline text-headline-md text-on-surface tracking-tight">SPENDY</span>
    </div>
  );

  return (
    <div className="sticky top-0 z-20 px-4 pt-3 pb-1">
      <header data-glass-target="header" className={HEADER_CLASS} style={GLASS_PILL_STYLE}>
        <Specular variant="header" />
        {variant === 'brand' ? (
          <>
            {brand}
            <div className="relative flex items-center gap-2">
              <GlassToggle />
              <button type="button" onClick={() => navigate('/profile')}
                aria-label="Profile settings"
                className="w-9 h-9 rounded-full bg-surface/25 border border-surface/85 ring-1 ring-on-surface/5 flex items-center justify-center text-on-primary-container font-label text-label-md hover:bg-primary-container/60 transition-colors duration-100">
                {initials(user?.displayName)}
              </button>
            </div>
          </>
        ) : (
          <>
            <div className="relative flex items-center gap-2 min-w-0">
              <button type="button" onClick={() => navigate(backTo || -1)} aria-label={backLabel || 'Back'}
                className="w-9 h-9 rounded-full bg-surface/35 border border-surface/85 ring-1 ring-on-surface/5 flex items-center justify-center text-on-surface hover:bg-surface/60 transition-colors duration-100 shrink-0">
                <span className="material-symbols-outlined text-[20px]" aria-hidden="true">arrow_back</span>
              </button>
              <span className="font-title text-title-md text-on-surface truncate">{title}</span>
            </div>
            <div className="relative flex items-center shrink-0">
              <GlassToggle />
            </div>
          </>
        )}
      </header>
    </div>
  );
}

/** Floating liquid-glass bottom navigation (Home, Expenses, Groups, Profile). */
export function BottomNav() {
  const tabs = [
    { to: '/dashboard', icon: 'home', label: 'Home' },
    { to: '/expenses', icon: 'receipt_long', label: 'Expenses' },
    { to: '/groups', icon: 'group', label: 'Groups' },
    { to: '/profile', icon: 'person', label: 'Profile' },
  ];
  return (
    <div className="fixed bottom-4 left-0 right-0 max-w-[390px] mx-auto px-4 z-30 pointer-events-none">
      <nav data-glass-target="bottom-nav" aria-label="Primary navigation" className={NAV_CLASS} style={GLASS_NAV_STYLE}>
        <Specular variant="nav" />
        <ul className="relative grid grid-cols-4 items-center gap-1">
          {tabs.map((t) => (
            <li key={t.to}>
              <NavLink to={t.to} aria-label={t.label} end={t.to === '/groups'}
                className={({ isActive }) =>
                  'flex flex-col items-center justify-center gap-0.5 py-1.5 rounded-full transition-colors duration-100 ' +
                  (isActive
                    ? 'bg-surface/35 text-primary border border-surface/85 shadow-[inset_0_1.5px_1px_rgba(255,255,255,0.9),0_1px_4px_rgba(32,40,36,0.06)]'
                    : 'text-on-surface hover:bg-surface/25')}>
                {({ isActive }) => (
                  <>
                    <span className="material-symbols-outlined text-[22px]" aria-hidden="true"
                      style={isActive ? { fontVariationSettings: "'FILL' 1" } : undefined}>
                      {t.icon}
                    </span>
                    <span className="font-label text-label-sm">{t.label}</span>
                  </>
                )}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
    </div>
  );
}

/** Floating Add Expense quick action (fixed above the bottom nav). */
export function Fab({ to = '/add-expense' }) {
  const navigate = useNavigate();
  return (
    <div className="fixed bottom-24 left-0 right-0 max-w-[390px] mx-auto px-4 flex justify-end pointer-events-none z-30">
      <button type="button" onClick={() => navigate(to)}
        className="pointer-events-auto inline-flex items-center justify-center gap-2 px-4 py-3 rounded-full bg-primary text-on-primary shadow-[0_4px_12px_rgba(23,107,87,0.28)] hover:opacity-95 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100">
        <span className="material-symbols-outlined text-[20px]" aria-hidden="true">add</span>
        <span className="font-label text-label-lg">Add Expense</span>
      </button>
    </div>
  );
}

/** Modal sheet used for recovery codes / edit profile / change password / forgot password. */
export function Modal({ title, children, onClose }) {
  return (
    <div className="fixed inset-0 z-40 flex items-center justify-center px-4" role="dialog" aria-modal="true" aria-label={title}>
      <div className="absolute inset-0 bg-neutral-10/40 backdrop-blur-[2px]" onClick={onClose} />
      <div data-glass-target="auth-card"
        className="relative w-full max-w-[358px] rounded-xl overflow-hidden p-5 border border-surface/90 ring-1 ring-on-surface/5 backdrop-blur-md backdrop-saturate-150"
        style={GLASS_PILL_STYLE}>
        <Specular />
        <div className="relative">
          <div className="flex items-center justify-between mb-3">
            <h2 className="font-title text-title-md text-on-surface">{title}</h2>
            <button type="button" onClick={onClose} aria-label="Close"
              className="w-8 h-8 rounded-full bg-surface/40 border border-outline-variant flex items-center justify-center text-on-surface hover:bg-surface-container">
              <span className="material-symbols-outlined text-[18px]" aria-hidden="true">close</span>
            </button>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
