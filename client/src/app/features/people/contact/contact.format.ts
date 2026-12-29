import type { ContactType } from './contact.types';

// Brings an entered value to the form it is stored in; null when it does not fit the type.
// The server has the same rules in ContactValue and is the one that decides.
export function normalizeContact(type: ContactType, value: string): string | null {
  const text = value.trim();
  switch (type) {
    case 'phone': {
      const compact = compactPhone(text);
      // Such as 102 or an extension inside the organization.
      return /^[0-9]{3,6}$/.test(compact) ? compact : fullPhone(text);
    }
    case 'email': {
      if (!EMAIL.test(text)) return null;
      const at = text.indexOf('@');
      return text.slice(0, at) + text.slice(at).toLowerCase();
    }
    case 'messenger':
      if (/^https?:\/\/[^\s/.]+\.\S+$/.test(text)) return text;
      if (/^(?:t\.me|wa\.me|m\.me|signal\.me)\/\S+$/.test(text)) return `https://${text}`;
      return fullPhone(text) ?? (USERNAME.test(text) ? text : null);
    case 'other':
      return text || null;
  }
}

// Put into an empty phone field for the user to continue.
export const PHONE_PREFIX = '+380 ';

// Drops the prefix when nothing was entered after it, or something that does not continue it: a number that
// starts with 0 or its own country code, or a name.
export function withoutUnusedPrefix(value: string): string {
  return value.replace(/^\s*\+380\s*(?=$|[+0@\p{L}])/u, '');
}

// For showing: Ukrainian phones are split into groups, the rest is shown as it is stored.
export function formatContact(type: ContactType, value: string): string {
  const normalized = normalizeContact(type, value);
  if (normalized === null) return value;
  if (type !== 'phone' && type !== 'messenger') return normalized;
  return normalized.replace(/^\+380(\d{2})(\d{3})(\d{2})(\d{2})$/, '+380 $1 $2 $3 $4');
}

// Opens, calls or writes to the contact; null when there is nothing to link to.
export function contactLink(type: ContactType, value: string): string | null {
  const normalized = normalizeContact(type, value);
  if (normalized === null) return null;
  if (type === 'phone') return `tel:${normalized}`;
  if (type === 'email') return `mailto:${encodeURIComponent(normalized).replace('%40', '@')}`;
  if (type === 'messenger' && /^https?:/.test(normalized)) return normalized;
  return null;
}

const EMAIL =
  /^(?!\.)(?!.*\.\.)[^\s@<>(),;:"[\]\\]*[^\s@<>(),;:"[\]\\.]@(?:[\p{L}\p{N}](?:[\p{L}\p{N}-]*[\p{L}\p{N}])?\.)+\p{L}{2,}$/u;
const USERNAME = /^(?=.*\p{L})@?[\p{L}\p{N}_.:#-]{2,64}$/u;

// Without the spaces, brackets, dots and dashes people put into phone numbers.
function compactPhone(value: string): string {
  return value.replace(/[\s().\-–]/g, '');
}

// With the country code. A number without one is taken for a Ukrainian one.
function fullPhone(value: string): string | null {
  let phone = compactPhone(value);
  if (phone.startsWith('00')) phone = `+${phone.slice(2)}`;
  else if (/^0.{9}$/.test(phone)) phone = `+38${phone}`;
  else if (/^380.{9}$/.test(phone)) phone = `+${phone}`;
  return /^\+380[1-9][0-9]{8}$/.test(phone) || /^\+(?!380)[1-9][0-9]{6,14}$/.test(phone) ? phone : null;
}
