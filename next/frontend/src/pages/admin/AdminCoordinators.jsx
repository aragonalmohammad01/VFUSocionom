import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const endpoint = '/api/admin/coordinators';

export default function AdminCoordinators({ mode }) {
  const [coordinators, setCoordinators] = useState(null);
  const [regions, setRegions] = useState([]);
  const [form, setForm] = useState({ fullName: '', email: '', phoneNumber: '', regionId: '' });
  const [search, setSearch] = useState('');
  const [invitation, setInvitation] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const request = new AbortController();
    Promise.all([portalRequest(endpoint, { signal: request.signal }),
      portalRequest('/api/admin/regions', { signal: request.signal })])
      .then(([people, places]) => { setCoordinators(people); setRegions(places); })
      .catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, []);

  async function add(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setInvitation(null);
    try {
      const result = await portalRequest(endpoint, { method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...form, regionId: Number(form.regionId) }),
      });
      setInvitation(result);
      setForm({ fullName: '', email: '', phoneNumber: '', regionId: '' });
      setCoordinators(await portalRequest(endpoint));
    } catch (cause) {
      setError(cause.message);
    } finally { setBusy(false); }
  }

  async function resend(person) {
    setBusy(true);
    setError('');
    setInvitation(null);
    try {
      setInvitation(await portalRequest(`${endpoint}/${encodeURIComponent(person.email)}/invitation`, { method: 'POST' }));
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  async function remove(person) {
    if (!window.confirm(`Ta bort VFU-samordnaren ${person.fullName}?`)) return;
    setBusy(true);
    setError('');
    try {
      await portalRequest(`${endpoint}/${encodeURIComponent(person.email)}`, { method: 'DELETE' });
      setCoordinators(await portalRequest(endpoint));
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  const filtered = coordinators?.filter(person =>
    [person.fullName, person.email, person.region].some(value =>
      value.toLocaleLowerCase('sv-SE').includes(search.toLocaleLowerCase('sv-SE')))) ?? [];

  return <section className="admin-panel">
    <h2>{mode === 'add' ? 'Lägg till VFU-samordnare' : 'Visa VFU-samordnare'}</h2>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {invitation && <p role="status" className="admin-success">
      {invitation.mailSent ? `Registreringslänk skickad till ${invitation.email}.` : <>
        Registreringslänk för {invitation.email}: <a href={invitation.registrationLink}>{invitation.registrationLink}</a>
      </>}
    </p>}
    {mode === 'add' ? <form className="admin-form" onSubmit={add}>
      <label htmlFor="coordinator-name">Namn</label>
      <input id="coordinator-name" required maxLength="255" value={form.fullName}
        onChange={event => setForm(current => ({ ...current, fullName: event.target.value }))} />
      <label htmlFor="coordinator-email">E-postadress</label>
      <input id="coordinator-email" type="email" required value={form.email}
        onChange={event => setForm(current => ({ ...current, email: event.target.value }))} />
      <label htmlFor="coordinator-phone">Telefonnummer</label>
      <input id="coordinator-phone" value={form.phoneNumber}
        onChange={event => setForm(current => ({ ...current, phoneNumber: event.target.value }))} />
      <label htmlFor="coordinator-region">Studieort</label>
      <select id="coordinator-region" required value={form.regionId}
        onChange={event => setForm(current => ({ ...current, regionId: event.target.value }))}>
        <option value="">Välj studieort</option>
        {regions.map(region => <option key={region.id} value={region.id}>{region.name}</option>)}
      </select>
      <button type="submit" disabled={busy}>Lägg till samordnare</button>
    </form> : <>
      <p>{coordinators?.length ?? 0} samordnare totalt · {coordinators?.filter(person => !person.activated).length ?? 0} har inte valt lösenord.</p>
      <label className="admin-form" htmlFor="coordinator-search">Sök på namn, e-post eller studieort
        <input id="coordinator-search" type="search" value={search} onChange={event => setSearch(event.target.value)} />
      </label>
      <ul className="admin-item-list">{filtered.map(person => <li key={person.email}>
        <details><summary>{person.fullName} · {person.region}</summary>
          <p>E-post: <a href={`mailto:${person.email}`}>{person.email}</a></p>
          <p>Telefon: {person.phoneNumber || 'Ej angivet'}</p>
          <p>{person.activated ? 'Lösenord valt' : 'Väntar på registrering'}</p>
          <div className="admin-actions">
            {!person.activated && <button type="button" disabled={busy} onClick={() => resend(person)}>Ny registreringslänk</button>}
            <button type="button" className="admin-danger" disabled={busy} onClick={() => remove(person)}>Ta bort</button>
          </div>
        </details>
      </li>)}</ul>
    </>}
  </section>;
}
