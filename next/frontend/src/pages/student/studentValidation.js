export const letterLimit = 10000;
const pdfLimit = 5 * 1024 * 1024;
const phoneFormat = /^(?:[+]?[0-9]+(?:[ -][0-9]+)*)?$/;
const phoneMessage = 'Ange ett telefonnummer med siffror, till exempel 0701234567 eller +46701234567.';

export function normalizePhone(value) {
  return value.replace(/^ +| +$/g, '');
}

export function phoneError(value) {
  const phone = normalizePhone(value);
  return phone.length <= 80 && !/[\r\n]/.test(phone) && phoneFormat.test(phone) ? '' : phoneMessage;
}

export function validateLetter(fields) {
  const letter = fields.get('personalLetter');
  if ([...letter.trim()].length < 2 || letter.length > letterLimit || letter.includes('\0')) {
    throw new Error('Skriv ett personligt brev på mellan 2 och 10 000 tecken.');
  }
  const file = fields.get('attachment');
  if (!file?.name) return null;
  if (file.size === 0 || file.size > pdfLimit || !file.name.toLowerCase().endsWith('.pdf')) {
    throw new Error('Bilagan måste vara en PDF på högst 5 MB.');
  }
  return file;
}
