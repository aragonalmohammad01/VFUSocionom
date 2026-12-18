import assert from 'node:assert/strict';
import test from 'node:test';
import { normalizePhone, phoneError, validateLetter } from './studentValidation.js';

test('accepts optional, local and international telephone numbers', () => {
  for (const phone of ['', '0701234567', '+46701234567', '+46 70-123 45 67']) {
    assert.equal(phoneError(phone), '');
  }
  assert.equal(normalizePhone('  0701234567  '), '0701234567');
});

test('rejects pasted letters, symbols, line breaks and overlong numbers', () => {
  for (const phone of ['070ab34567', '070/1234567', '++46701234567', '070\n1234567',
    '0701234567\n', '0701234567\u2028', '0'.repeat(81)]) {
    assert.match(phoneError(phone), /Ange ett telefonnummer/);
  }
});

test('requires a letter and accepts only a nonempty PDF within the size limit', () => {
  const fields = new FormData();
  fields.set('personalLetter', ' ');
  assert.throws(() => validateLetter(fields), /personligt brev på mellan/);
  fields.set('personalLetter', 'Ett syntetiskt brev');
  fields.set('attachment', new File(['text'], 'text.txt'));
  assert.throws(() => validateLetter(fields), /PDF/);
  fields.set('attachment', new File([], 'empty.pdf'));
  assert.throws(() => validateLetter(fields), /PDF/);
  fields.set('attachment', new File([new Uint8Array(5 * 1024 * 1024 + 1)], 'big.pdf'));
  assert.throws(() => validateLetter(fields), /PDF/);
  fields.set('attachment', new File(['%PDF-1.7'], 'letter.pdf'));
  assert.equal(validateLetter(fields).name, 'letter.pdf');
});
