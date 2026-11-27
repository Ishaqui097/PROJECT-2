const KEYBOARD_MASH_RE = /(asdf|sdfg|dfgh|fghj|ghjk|hjkl|qwer|wert|erty|rtyu|tyui|yuio|uiop|zxcv|xcvb|cvbn|vbnm|jklm|mnbv|lkjh|poiu|rewq)/i;
const REPEATED_CHAR_RE = /(.)\1{2,}/i;
const CONSECUTIVE_CONSONANTS_RE = /[bcdfghjklmnpqrstvwxz]{6,}/i;
const VOWEL_RE = /[aeiouy]/i;

export function hasIllogicalPattern(value) {
  const compact = (value || '').replace(/\s+/g, '');
  if (!compact) return true;
  return KEYBOARD_MASH_RE.test(compact) || REPEATED_CHAR_RE.test(compact);
}

export function isValidPersonName(value) {
  const trimmed = (value || '').trim();
  if (trimmed.length < 2 || trimmed.length > 100) return false;
  if (!/^[A-Za-z][A-Za-z\s'.-]*$/.test(trimmed)) return false;
  const letters = trimmed.replace(/[^A-Za-z]/g, '');
  if (letters.length < 2) return false;
  if (hasIllogicalPattern(trimmed)) return false;

  const words = trimmed.split(/\s+/).filter(Boolean);
  for (const word of words) {
    const clean = word.replace(/[^A-Za-z]/g, '');
    if (clean.length >= 3 && clean !== clean.toUpperCase() && !VOWEL_RE.test(clean)) {
      return false;
    }
    if (CONSECUTIVE_CONSONANTS_RE.test(clean)) {
      return false;
    }
  }
  return true;
}

export function isValidCompanyName(value) {
  const trimmed = (value || '').trim();
  if (trimmed.length < 2 || trimmed.length > 160) return false;
  if (!/^[A-Za-z0-9][A-Za-z0-9\s&.,'()/+-]*$/.test(trimmed)) return false;
  const letters = trimmed.replace(/[^A-Za-z]/g, '');
  if (letters.length < 2) return false;
  if (hasIllogicalPattern(trimmed)) return false;

  const tokens = trimmed.split(/\s+/).filter(Boolean);
  let shortLowerTokens = 0;

  for (const token of tokens) {
    const clean = token.replace(/^[^A-Za-z0-9]+|[^A-Za-z0-9]+$/g, '');
    if (!clean) continue;

    if (/^[A-Za-z]+$/.test(clean)) {
      const isAcronym = clean === clean.toUpperCase() && clean.length <= 6;
      if (clean.length >= 3 && !isAcronym && !VOWEL_RE.test(clean)) {
        return false;
      }
      if (CONSECUTIVE_CONSONANTS_RE.test(clean)) {
        return false;
      }
      if (clean.length <= 2 && clean === clean.toLowerCase()) {
        shortLowerTokens += 1;
      }
    }
  }

  if (tokens.length >= 3 && shortLowerTokens >= 2) {
    return false;
  }

  return true;
}

export function isValidPhone(value) {
  const trimmed = (value || '').trim();
  if (!trimmed || !/^[+\d][\d\s()-]{5,24}$/.test(trimmed)) return false;
  const digits = trimmed.replace(/\D/g, '');
  if (digits.length < 7 || digits.length > 15) return false;
  if (/^(\d)\1+$/.test(digits)) return false;
  if ('0123456789012345'.includes(digits) || '9876543210987654'.includes(digits)) return false;
  return true;
}

export function isValidWebsite(value) {
  const trimmed = (value || '').trim();
  if (!trimmed || /\s/.test(trimmed)) return false;
  try {
    const url = new URL(trimmed);
    if (url.protocol !== 'http:' && url.protocol !== 'https:') return false;
    return /^[a-z0-9-]+(\.[a-z0-9-]+)*\.[a-z]{2,}$/i.test(url.hostname);
  } catch {
    return false;
  }
}

export function isValidOptionalText(value) {
  const trimmed = (value || '').trim();
  if (!trimmed) return true;
  if (trimmed.length < 2) return false;
  const letters = trimmed.replace(/[^A-Za-z]/g, '');
  if (letters.length < 2) return false;
  return !hasIllogicalPattern(trimmed);
}

export function formatUserInitialName(firstName, lastName, fallback = '') {
  const first = (firstName || '').trim();
  const last = (lastName || '').trim();
  if (first && last) {
    return `${first[0].toUpperCase()}. ${last}`;
  }
  if (first) return first;
  if (last) return last;
  return fallback;
}
