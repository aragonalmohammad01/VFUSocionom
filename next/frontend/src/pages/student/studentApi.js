export { portalRequest } from '../../api/portalRequest.js';

export function withAttachment(field, data, file) {
  const body = new FormData();
  body.append(field, new Blob([JSON.stringify(data)], { type: 'application/json' }));
  if (file) body.append('attachment', file);
  return body;
}
