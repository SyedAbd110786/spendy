/** Exact glass style strings from the uploaded design markup. */

export const GLASS_PILL_STYLE = {
  background:
    'linear-gradient(160deg, rgba(255,255,255,0.26) 0%, rgba(255,255,255,0.06) 42%, rgba(255,255,255,0.03) 65%, rgba(255,255,255,0.20) 100%)',
  backdropFilter: 'blur(10px) saturate(165%)',
  WebkitBackdropFilter: 'blur(10px) saturate(165%)',
};

export const GLASS_NAV_STYLE = {
  background:
    'linear-gradient(160deg, rgba(255,255,255,0.24) 0%, rgba(255,255,255,0.05) 42%, rgba(255,255,255,0.03) 65%, rgba(255,255,255,0.18) 100%)',
  backdropFilter: 'blur(10px) saturate(165%)',
  WebkitBackdropFilter: 'blur(10px) saturate(165%)',
};

export const HEADER_CLASS =
  'relative overflow-hidden rounded-full px-3.5 py-2 flex items-center justify-between ' +
  'border border-surface/90 ring-1 ring-on-surface/5 backdrop-blur-md backdrop-saturate-150 ' +
  'shadow-[0_10px_28px_rgba(32,40,36,0.09),0_2px_6px_rgba(32,40,36,0.04),inset_0_1.5px_1px_rgba(255,255,255,0.95),inset_0_6px_12px_rgba(255,255,255,0.28),inset_0_-2px_3px_rgba(255,255,255,0.72),inset_1.5px_0_3px_rgba(255,255,255,0.65),inset_-1.5px_0_3px_rgba(255,255,255,0.55)]';

export const NAV_CLASS =
  'pointer-events-auto relative overflow-hidden rounded-full border border-surface/90 ring-1 ring-on-surface/5 backdrop-blur-md backdrop-saturate-150 p-1.5 ' +
  'shadow-[0_12px_32px_rgba(32,40,36,0.10),0_3px_8px_rgba(32,40,36,0.05),inset_0_1.5px_1px_rgba(255,255,255,0.95),inset_0_6px_12px_rgba(255,255,255,0.28),inset_0_-2px_3px_rgba(255,255,255,0.72),inset_1.5px_0_3px_rgba(255,255,255,0.65),inset_-1.5px_0_3px_rgba(255,255,255,0.55)]';

export const GLASS_CARD_CLASS =
  'relative overflow-hidden rounded-xl border border-surface/90 ring-1 ring-on-surface/5 backdrop-blur-md backdrop-saturate-150 ' +
  'shadow-[0_10px_28px_rgba(32,40,36,0.09),0_2px_6px_rgba(32,40,36,0.04),inset_0_1.5px_1px_rgba(255,255,255,0.95),inset_0_6px_12px_rgba(255,255,255,0.28),inset_0_-2px_3px_rgba(255,255,255,0.72),inset_1.5px_0_3px_rgba(255,255,255,0.65),inset_-1.5px_0_3px_rgba(255,255,255,0.55)]';

export const WHITE_CARD_CLASS =
  'bg-surface rounded-lg border border-outline-variant shadow-[0_1px_2px_rgba(32,40,36,0.04)]';

export const PRIMARY_BUTTON_CLASS =
  'inline-flex items-center justify-center gap-2 px-4 py-3 rounded-lg bg-primary text-on-primary ' +
  'shadow-[0_4px_12px_rgba(23,107,87,0.24)] hover:opacity-95 active:scale-[0.98] ' +
  'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 transition-opacity duration-100';

/** Specular highlight rows that sit on top edge / bottom edge of a glass surface. */
export function Specular({ variant = 'card' }) {
  const spec =
    variant === 'nav'
      ? ['inset-x-6 top-0 h-[1.5px] opacity-95', 'inset-x-10 top-px h-2.5 bg-surface/20', 'inset-x-8 bottom-0 h-px opacity-85']
      : variant === 'header'
        ? ['inset-x-5 top-0 h-px opacity-95', 'inset-x-10 top-px h-2.5 bg-surface/20', 'inset-x-8 bottom-0 h-px opacity-85']
        : ['inset-x-3 top-0 h-px opacity-95', 'inset-x-8 top-px h-3 bg-surface/20', 'inset-x-6 bottom-0 h-px opacity-85'];
  return (
    <>
      <div data-glass-specular aria-hidden="true"
        className={`pointer-events-none absolute ${spec[0]} rounded-full bg-surface`} />
      <div data-glass-specular aria-hidden="true"
        className={`pointer-events-none absolute ${spec[1]} rounded-full blur-sm`} />
      <div data-glass-specular aria-hidden="true"
        className={`pointer-events-none absolute ${spec[2]} rounded-full bg-surface`} />
    </>
  );
}

export const CATEGORY_ICONS = {
  Food: 'restaurant',
  Transport: 'directions_car',
  Academics: 'menu_book',
  Utilities: 'bolt',
  Other: 'receipt_long',
};

export const GROUP_TYPE_ICONS = {
  HOSTEL: 'apartment',
  TRIP: 'directions_bus',
  STUDY: 'memory',
  OTHER: 'group',
};
