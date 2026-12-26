import { useEffect, useState } from 'react';
import { portalRequest } from '../api/portalRequest.js';

export default function ManagedContent({ contentKey }) {
  const [body, setBody] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    const request = new AbortController();
    portalRequest(`/api/content/${contentKey}`, { signal: request.signal })
      .then(page => setBody(page.body))
      .catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, [contentKey]);

  return <>
    {error && <p role="alert">{error}</p>}
    {body && <div className="managed-content" dangerouslySetInnerHTML={{ __html: body }} />}
  </>;
}
