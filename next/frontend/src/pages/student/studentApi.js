export async function portalRequest(path, options) {
  const response = await fetch(path, options).catch(error => {
    if (options?.signal?.aborted) throw error;
    throw new Error('Det gick inte att nå portalen. Försök igen.');
  });
  if (response.status === 401) {
    window.location.replace('/login/');
    throw new Error('Logga in igen.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    const fallback = response.status === 413
      ? 'Bilagan får vara högst 5 MB.'
      : 'Det gick inte att slutföra åtgärden. Försök igen.';
    throw new Error(problem?.detail || fallback);
  }
  return response.status === 204 ? undefined : response.json();
}

export function withAttachment(field, data, file) {
  const body = new FormData();
  body.append(field, new Blob([JSON.stringify(data)], { type: 'application/json' }));
  if (file) body.append('attachment', file);
  return body;
}
