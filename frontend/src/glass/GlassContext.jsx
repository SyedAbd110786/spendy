import { createContext, useContext, useEffect, useMemo, useState } from 'react';

const GlassContext = createContext(true);
const STORAGE_KEY = 'spendy-liquid-glass';

/**
 * Liquid Glass is ON by default (design aria-checked="true"). The toggle
 * persists to localStorage exactly like the design's script, and browsers
 * without backdrop-filter automatically render the solid-surface fallback.
 */
export function GlassProvider({ children }) {
  const [on, setOn] = useState(() => {
    try { return localStorage.getItem(STORAGE_KEY) !== 'off'; } catch (e) { return true; }
  });
  const [supported] = useState(() =>
    typeof CSS !== 'undefined' && (CSS.supports?.('backdrop-filter', 'blur(1px)')
      || CSS.supports?.('-webkit-backdrop-filter', 'blur(1px)'))
  );

  useEffect(() => {
    try { localStorage.setItem(STORAGE_KEY, on ? 'on' : 'off'); } catch (e) { /* private mode */ }
  }, [on]);

  const value = useMemo(() => ({
    on: on && supported,
    toggle: () => setOn((v) => !v),
    supported,
  }), [on, supported]);

  return <GlassContext.Provider value={value}>{children}</GlassContext.Provider>;
}

export function useGlass() {
  return useContext(GlassContext);
}

/** Class list for the page wrapper: glass-on / glass-off / no-bd. */
export function glassClass(on, supported) {
  if (!supported) return 'no-bd';
  return on ? 'glass-on' : 'glass-off';
}
