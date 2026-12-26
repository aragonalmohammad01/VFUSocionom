import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const titles = {
  student_first: 'Studentens förstasida',
  student_status: 'Studentens statussida',
  supervisor_first: 'Handledarens förstasida',
  coordinator_first: 'VFU-samordnarens förstasida',
};

function SupervisorFiles() {
  const [files, setFiles] = useState(null);
  const [file, setFile] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function reload() { setFiles(await portalRequest('/api/content/supervisor-files')); }
  useEffect(() => { reload().catch(cause => setError(cause.message)); }, []);

  async function upload(event) {
    event.preventDefault();
    if (!file) return;
    setBusy(true); setError(''); setMessage('');
    try {
      const body = new FormData();
      body.append('file', file);
      await portalRequest('/api/admin/supervisor-files', { method: 'POST', body });
      await reload();
      setFile(null);
      event.target.reset();
      setMessage('Filen har laddats upp.');
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  async function remove(item) {
    if (!window.confirm(`Ta bort filen ${item.filename}?`)) return;
    setBusy(true); setError(''); setMessage('');
    try {
      await portalRequest(`/api/admin/supervisor-files/${item.id}`, { method: 'DELETE' });
      await reload();
      setMessage('Filen har tagits bort.');
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  return <section className="admin-panel">
    <h3>Filer för handledare</h3>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {message && <p role="status" className="admin-success">{message}</p>}
    <form className="admin-form" onSubmit={upload}>
      <label htmlFor="supervisor-file">Välj fil, högst 10 MB</label>
      <input id="supervisor-file" type="file" required onChange={event => setFile(event.target.files?.[0] ?? null)} />
      <button type="submit" disabled={busy || !file}>Ladda upp fil</button>
    </form>
    <ul className="admin-item-list">{files?.map(item => <li key={item.id}>
      <a href={`/api/content/supervisor-files/${item.id}`}>{item.filename}</a>
      <button type="button" className="admin-danger" disabled={busy} onClick={() => remove(item)}>Ta bort</button>
    </li>)}</ul>
  </section>;
}

export default function AdminContent({ contentKey, mode }) {
  const [body, setBody] = useState('');
  const [savedBody, setSavedBody] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const endpoint = `/api/admin/content/${contentKey}`;

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal }).then(page => {
      setBody(page.body); setSavedBody(page.body);
    }).catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, [endpoint]);

  async function save(event) {
    event.preventDefault();
    setBusy(true); setError(''); setMessage('');
    try {
      await portalRequest(endpoint, { method: 'PUT', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ key: contentKey, body }),
      });
      const page = await portalRequest(endpoint);
      setBody(page.body); setSavedBody(page.body);
      setMessage('Texten har sparats.');
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  return <>
    <section className="admin-panel">
      <h2>{titles[contentKey]}{mode === 'preview' ? ' – förhandsvisning' : ''}</h2>
      {error && <p role="alert" className="admin-error">{error}</p>}
      {message && <p role="status" className="admin-success">{message}</p>}
      {mode === 'edit' ? <form className="admin-form" onSubmit={save}>
        <label htmlFor="content-body">Text och tillåten HTML</label>
        <textarea id="content-body" rows="16" value={body} onChange={event => setBody(event.target.value)} />
        <button type="submit" disabled={busy || body === savedBody}>Spara text</button>
      </form> : <div className="managed-content" dangerouslySetInnerHTML={{ __html: savedBody }} />}
      {!savedBody && mode === 'preview' && <p>Ingen text har sparats ännu.</p>}
    </section>
    {contentKey === 'supervisor_first' && mode === 'edit' && <SupervisorFiles />}
  </>;
}
