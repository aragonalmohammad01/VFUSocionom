import { useEffect, useState } from 'react';
import PortalLayout from '../components/PortalLayout.jsx';
import { portalRequest } from '../api/portalRequest.js';
import './admin/AdminPage.css';

export default function ActivationPage({ token }) {
  const [account, setAccount] = useState(null);
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [complete, setComplete] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const endpoint = `/api/activation/${encodeURIComponent(token)}`;

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal }).then(setAccount).catch(cause => {
      if (!request.signal.aborted) setError(cause.message);
    });
    return () => request.abort();
  }, [endpoint]);

  async function activate(event) {
    event.preventDefault();
    if (password !== confirmation) { setError('Lösenorden stämmer inte överens.'); return; }
    setBusy(true);
    setError('');
    try {
      await portalRequest(endpoint, { method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ password }),
      });
      setComplete(true);
      setPassword('');
      setConfirmation('');
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  return <PortalLayout title="Registrera konto" accountAction={false}>
    <div className="admin-page"><section className="admin-panel">
      {error && <p role="alert" className="admin-error">{error}</p>}
      {complete ? <p role="status">Lösenordet är sparat. <a href="/login/">Logga in</a>.</p> : account && <>
        <p>{account.fullName} · {account.email}</p>
        <form className="admin-form" onSubmit={activate}>
          <label htmlFor="new-password">Välj lösenord, 12–128 tecken</label>
          <input id="new-password" type="password" minLength="12" maxLength="128" autoComplete="new-password"
            required value={password} onChange={event => setPassword(event.target.value)} />
          <label htmlFor="confirm-password">Upprepa lösenord</label>
          <input id="confirm-password" type="password" minLength="12" maxLength="128" autoComplete="new-password"
            required value={confirmation} onChange={event => setConfirmation(event.target.value)} />
          <button type="submit" disabled={busy}>Spara lösenord</button>
        </form>
      </>}
    </section></div>
  </PortalLayout>;
}
