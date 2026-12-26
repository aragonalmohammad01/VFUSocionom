import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';
import { downloadCsv } from './downloadCsv.js';

const endpoint = '/api/admin/supervisors';

export default function AdminSupervisors() {
  const [supervisors, setSupervisors] = useState(null);
  const [search, setSearch] = useState('');
  const [invitations, setInvitations] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal }).then(setSupervisors).catch(cause => {
      if (!request.signal.aborted) setError(cause.message);
    });
    return () => request.abort();
  }, []);

  async function send(path) {
    setBusy(true);
    setError('');
    setInvitations([]);
    try {
      const result = await portalRequest(path, { method: 'POST' });
      setInvitations(Array.isArray(result) ? result : [result]);
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  const filtered = supervisors?.filter(person =>
    [person.fullName, person.email, person.phoneNumber].some(value =>
      value.toLocaleLowerCase('sv-SE').includes(search.toLocaleLowerCase('sv-SE')))) ?? [];

  return <section className="admin-panel">
    <h2>Visa handledare</h2>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {invitations.length > 0 && <div role="status" className="admin-success">
      <p>{invitations.length} registreringsinbjudningar har skapats.</p>
      {invitations.filter(item => item.registrationLink).map(item => <p key={item.email}>
        {item.email}: <a href={item.registrationLink}>{item.registrationLink}</a>
      </p>)}
    </div>}
    <label className="admin-form" htmlFor="supervisor-search">Sök på namn, e-post eller telefon
      <input id="supervisor-search" type="search" value={search} onChange={event => setSearch(event.target.value)} />
    </label>
    <div className="admin-actions">
      <button type="button" disabled={!supervisors}
        onClick={() => downloadCsv('handledare.csv', ['Namn', 'E-post', 'Telefon'],
          supervisors.map(person => [person.fullName, person.email, person.phoneNumber]))}>
        Ladda ner handledare som CSV
      </button>
      <button type="button" disabled={busy || !supervisors}
        onClick={() => window.confirm('Skicka registreringslänkar till alla handledare utan lösenord?') &&
          send(`${endpoint}/invitations`)}>Skicka registreringslänkar</button>
    </div>
    {!supervisors && !error && <p role="status">Laddar handledare…</p>}
    <ul className="admin-item-list">{filtered.map(person => <li key={person.email}>
      <span>{person.fullName} · <a href={`mailto:${person.email}`}>{person.email}</a> · {person.phoneNumber || 'Telefon saknas'} · {person.activated ? 'Aktiverad' : 'Inte aktiverad'}</span>
      {!person.activated && <button type="button" disabled={busy}
        onClick={() => send(`${endpoint}/${encodeURIComponent(person.email)}/invitation`)}>
        Ny registreringslänk
      </button>}
    </li>)}</ul>
  </section>;
}
