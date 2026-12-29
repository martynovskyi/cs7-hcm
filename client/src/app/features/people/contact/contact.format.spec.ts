import { contactLink, formatContact, normalizeContact, withoutUnusedPrefix } from './contact.format';
import type { ContactType } from './contact.types';

// The same cases are in ContactValueTest on the server.
describe('normalizeContact', () => {
  it.each<[ContactType, string, string]>([
    ['phone', '+380 (44) 000-00-01', '+380440000001'],
    ['phone', '044 000 00 01', '+380440000001'],
    ['phone', '380440000001', '+380440000001'],
    ['phone', '00380440000001', '+380440000001'],
    ['phone', '+48 12 000 00 00', '+48120000000'],
    ['phone', '102', '102'],
    ['phone', '12-34', '1234'],
    ['email', ' Ivan.P+hr@Example.COM ', 'Ivan.P+hr@example.com'],
    ['email', 'ivan@пошта.укр', 'ivan@пошта.укр'],
    ['messenger', '@ivan_p', '@ivan_p'],
    ['messenger', 'ivan.42', 'ivan.42'],
    ['messenger', '044 000 00 01', '+380440000001'],
    ['messenger', 'https://t.me/ivan', 'https://t.me/ivan'],
    ['messenger', 't.me/ivan', 'https://t.me/ivan'],
    ['other', 'вул. Прикладна, 1', 'вул. Прикладна, 1'],
  ])('%s: %s', (type, value, expected) => {
    expect(normalizeContact(type, value)).toBe(expected);
    expect(normalizeContact(type, expected)).toBe(expected);
  });

  it.each<[ContactType, string]>([
    ['phone', '12'],
    ['phone', '44 000 00 01'],
    ['phone', '+380 44 000 00'],
    ['phone', '+380 044 000 00 01'],
    ['phone', '+1234567890123456'],
    ['phone', '044 000 00 0a'],
    ['phone', '044+0000001'],
    ['phone', 'ivan@example.com'],
    ['email', 'ivan'],
    ['email', 'ivan@example'],
    ['email', 'iv an@example.com'],
    ['email', 'a@b@example.com'],
    ['email', '.ivan@example.com'],
    ['email', 'ivan.@example.com'],
    ['email', 'iv..an@example.com'],
    ['email', 'ivan@-example.com'],
    ['email', 'ivan@example..com'],
    ['messenger', '@'],
    ['messenger', '12345'],
    ['messenger', 'ivan petrenko'],
    ['messenger', 'javascript:alert(1)'],
    ['messenger', 'https://localhost'],
    ['other', ' '],
  ])('rejects %s: %s', (type, value) => {
    expect(normalizeContact(type, value)).toBeNull();
  });
});

describe('withoutUnusedPrefix', () => {
  it.each([
    ['+380 ', ''],
    ['+380 044 000 00 01', '044 000 00 01'],
    ['+380 +48120000000', '+48120000000'],
    ['+380 @ivan', '@ivan'],
    ['+380 44 000 00 01', '+380 44 000 00 01'],
    ['+380 (44) 000 00 01', '+380 (44) 000 00 01'],
    ['+48120000000', '+48120000000'],
  ])('%s', (value, expected) => {
    expect(withoutUnusedPrefix(value)).toBe(expected);
  });
});

describe('formatContact', () => {
  it('splits Ukrainian phones into groups, also in messengers', () => {
    expect(formatContact('phone', '+380440000001')).toBe('+380 44 000 00 01');
    expect(formatContact('messenger', '0440000001')).toBe('+380 44 000 00 01');
  });

  it('leaves other values, even wrong ones, as they are', () => {
    expect(formatContact('phone', '+48120000000')).toBe('+48120000000');
    expect(formatContact('phone', 'abc')).toBe('abc');
    expect(formatContact('other', '+380440000001')).toBe('+380440000001');
  });
});

describe('contactLink', () => {
  it('links phones, emails and messenger links', () => {
    expect(contactLink('phone', '+380 (44) 000-00-01')).toBe('tel:+380440000001');
    expect(contactLink('email', 'ivan@example.com')).toBe('mailto:ivan@example.com');
    expect(contactLink('messenger', 't.me/ivan')).toBe('https://t.me/ivan');
    expect(contactLink('messenger', '@ivan')).toBeNull();
    expect(contactLink('other', 'https://example.com')).toBeNull();
  });

  it('does not let an email add headers to the letter', () => {
    expect(contactLink('email', 'a?bcc=b@example.com')).toBe('mailto:a%3Fbcc%3Db@example.com');
  });
});
