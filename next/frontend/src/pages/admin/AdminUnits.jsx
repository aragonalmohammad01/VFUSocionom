import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const endpoint = '/api/admin';
const json = (method, body) => ({ method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });

function UnitCard({ unit, candidates, regions, busy, change }) {
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(unit.name);
  const [description, setDescription] = useState(unit.description);
  const [supervisorForms, setSupervisorForms] = useState({});
  const [phones, setPhones] = useState({});
  const [students, setStudents] = useState({});

  return <article className="admin-region">
    <div className="admin-region-heading">
      <h3>{unit.name} <span>({unit.municipality}; {unit.regions})</span></h3>
      <div className="admin-actions">
        <button type="button" onClick={() => setEditing(current => !current)}>{editing ? 'Stäng ändring' : 'Ändra'}</button>
        <button type="button" className="admin-danger" disabled={busy}
          onClick={() => window.confirm(`Ta bort ${unit.name} och alla dess platser?`) &&
            change(`${endpoint}/units/${unit.id}`, { method: 'DELETE' }, 'Verksamheten har tagits bort.')}>Ta bort verksamhet</button>
      </div>
    </div>
    {editing && <form className="admin-form" onSubmit={event => {
      event.preventDefault();
      change(`${endpoint}/units/${unit.id}`, json('PUT', { name, description }), 'Verksamheten har ändrats.',
        () => setEditing(false));
    }}>
      <label htmlFor={`unit-name-${unit.id}`}>Namn</label>
      <input id={`unit-name-${unit.id}`} required value={name} onChange={event => setName(event.target.value)} />
      <label htmlFor={`unit-description-${unit.id}`}>Information</label>
      <textarea id={`unit-description-${unit.id}`} rows="5" value={description}
        onChange={event => setDescription(event.target.value)} />
      <button type="submit" disabled={busy}>Spara ändringar</button>
    </form>}
    <p>{unit.description || 'Ingen information.'}</p>
    <button type="button" disabled={busy}
      onClick={() => change(`${endpoint}/units/${unit.id}/places`, { method: 'POST' }, 'En plats har lagts till.')}>
      Lägg till en plats
    </button>
    <div className="admin-region-list">{unit.places.map(place => {
      const supervisor = supervisorForms[place.id] ?? { fullName: '', email: '', phoneNumber: '' };
      return <details key={place.id} className="admin-detail">
        <summary>Plats {place.id} · {place.studentName || 'Ingen student'} · {place.supervisors.length} handledare
          {place.reserved ? ' · Reserverad' : ''}</summary>
        <div className="admin-actions">
          <label><input type="checkbox" checked={place.reserved} disabled={busy}
            onChange={event => change(`${endpoint}/places/${place.id}/reserved`,
              json('PUT', { reserved: event.target.checked }), 'Platsens reservering har ändrats.')} /> Reserverad</label>
          <button type="button" className="admin-danger" disabled={busy}
            onClick={() => window.confirm(`Ta bort plats ${place.id}?`) &&
              change(`${endpoint}/places/${place.id}`, { method: 'DELETE' }, 'Platsen har tagits bort.')}>
            Ta bort plats
          </button>
        </div>
        <p>Student: {place.studentName ? `${place.studentName} (${place.studentEmail})` : 'Ingen student'}</p>
        {place.studentEmail ? <button type="button" className="admin-danger" disabled={busy}
          onClick={() => window.confirm(`Ta bort ${place.studentName} från plats ${place.id}?`) &&
            change(`${endpoint}/matching/${encodeURIComponent(place.studentEmail)}`, { method: 'DELETE' },
              'Studentens placering har tagits bort.')}>Ta bort student från platsen</button>
          : <form className="admin-inline-form" onSubmit={event => {
            event.preventDefault();
            change(`${endpoint}/matching/manual`, json('POST', { email: students[place.id], placeId: place.id }),
              'Studenten har placerats.', () => setStudents(current => ({ ...current, [place.id]: '' })));
          }}>
            <label htmlFor={`place-student-${place.id}`}>Placera student</label>
            <select id={`place-student-${place.id}`} required value={students[place.id] ?? ''}
              onChange={event => setStudents(current => ({ ...current, [place.id]: event.target.value }))}>
              <option value="">Välj student</option>
              {candidates.filter(student => regions.some(region => region.id === student.regionId &&
                region.municipalities.some(municipality => municipality.id === unit.municipalityId)))
                .map(student => <option key={student.email} value={student.email}>
                  {student.fullName} ({student.email})</option>)}
            </select>
            <button type="submit" disabled={busy || place.reserved}>Placera</button>
          </form>}
        <h4>Handledare</h4>
        {place.supervisors.length === 0 && <p>Ingen handledare.</p>}
        <ul className="admin-item-list">{place.supervisors.map(person => <li key={person.email}>
          <span>{person.fullName} · <a href={`mailto:${person.email}`}>{person.email}</a></span>
          <form className="admin-inline-form" onSubmit={event => {
            event.preventDefault();
            change(`${endpoint}/supervisors/${encodeURIComponent(person.email)}/phone`,
              json('PUT', { phoneNumber: phones[person.email] ?? person.phoneNumber }), 'Telefonnummer uppdaterat.');
          }}>
            <label htmlFor={`phone-${place.id}-${person.email}`}>Telefon</label>
            <input id={`phone-${place.id}-${person.email}`} value={phones[person.email] ?? person.phoneNumber}
              onChange={event => setPhones(current => ({ ...current, [person.email]: event.target.value }))} />
            <button type="submit" disabled={busy}>Spara</button>
          </form>
          <button type="button" className="admin-danger" disabled={busy}
            onClick={() => window.confirm(`Ta bort ${person.fullName} från platsen?`) &&
              change(`${endpoint}/places/${place.id}/supervisors/${encodeURIComponent(person.email)}`,
                { method: 'DELETE' }, 'Handledaren har tagits bort från platsen.')}>
            Ta bort handledare
          </button>
        </li>)}</ul>
        <form className="admin-form" onSubmit={event => {
          event.preventDefault();
          change(`${endpoint}/places/${place.id}/supervisors`, json('POST', supervisor),
            'Handledaren har lagts till.', () => setSupervisorForms(current => ({ ...current, [place.id]: null })));
        }}>
          <h4>Lägg till handledare</h4>
          <label htmlFor={`supervisor-name-${place.id}`}>Namn</label>
          <input id={`supervisor-name-${place.id}`} required value={supervisor.fullName}
            onChange={event => setSupervisorForms(current => ({ ...current, [place.id]: { ...supervisor, fullName: event.target.value } }))} />
          <label htmlFor={`supervisor-email-${place.id}`}>E-post</label>
          <input id={`supervisor-email-${place.id}`} type="email" required value={supervisor.email}
            onChange={event => setSupervisorForms(current => ({ ...current, [place.id]: { ...supervisor, email: event.target.value } }))} />
          <label htmlFor={`supervisor-phone-${place.id}`}>Telefon</label>
          <input id={`supervisor-phone-${place.id}`} value={supervisor.phoneNumber}
            onChange={event => setSupervisorForms(current => ({ ...current, [place.id]: { ...supervisor, phoneNumber: event.target.value } }))} />
          <button type="submit" disabled={busy}>Lägg till handledare</button>
        </form>
      </details>;
    })}</div>
  </article>;
}

export default function AdminUnits() {
  const [units, setUnits] = useState(null);
  const [regions, setRegions] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [search, setSearch] = useState('');
  const [form, setForm] = useState({ name: '', regionId: '', municipalityId: '', slots: '1', description: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [invitation, setInvitation] = useState(null);

  useEffect(() => {
    const request = new AbortController();
    Promise.all([portalRequest(`${endpoint}/units`, { signal: request.signal }),
      portalRequest(`${endpoint}/regions`, { signal: request.signal }),
      portalRequest(`${endpoint}/matching`, { signal: request.signal })])
      .then(([items, places, matching]) => {
        setUnits(items); setRegions(places); setCandidates(matching.unmatchedStudents);
      })
      .catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, []);

  async function change(path, options, success, clear) {
    setBusy(true);
    setError('');
    setMessage('');
    setInvitation(null);
    try {
      const result = await portalRequest(path, options);
      setUnits(await portalRequest(`${endpoint}/units`));
      setCandidates((await portalRequest(`${endpoint}/matching`)).unmatchedStudents);
      clear?.();
      setMessage(success);
      if (result?.registrationLink || result?.mailSent) setInvitation(result);
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  function add(event) {
    event.preventDefault();
    change(`${endpoint}/units`, json('POST', {
      ...form, regionId: Number(form.regionId), municipalityId: Number(form.municipalityId), slots: Number(form.slots),
    }), 'Verksamheten och platserna har lagts till.', () =>
      setForm({ name: '', regionId: '', municipalityId: '', slots: '1', description: '' }));
  }

  const currentRegion = regions.find(region => region.id === Number(form.regionId));
  const supervisorEmails = [...new Set(units?.flatMap(unit => unit.places.flatMap(place =>
    place.supervisors.map(person => person.email))) ?? [])];
  const visibleUnits = units?.filter(unit => [unit.name, unit.municipality, unit.regions]
    .some(value => value.toLocaleLowerCase('sv-SE').includes(search.toLocaleLowerCase('sv-SE'))));

  return <section className="admin-panel">
    <h2>Verksamheter, platser och handledare</h2>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {message && <p role="status" className="admin-success">{message}</p>}
    {invitation?.registrationLink && <p role="status">Registreringslänk: <a href={invitation.registrationLink}>{invitation.registrationLink}</a></p>}
    <form className="admin-form" onSubmit={add}>
      <h3>Lägg till verksamhet</h3>
      <label htmlFor="unit-name">Namn</label>
      <input id="unit-name" required value={form.name}
        onChange={event => setForm(current => ({ ...current, name: event.target.value }))} />
      <label htmlFor="unit-region">Studieort</label>
      <select id="unit-region" required value={form.regionId} onChange={event =>
        setForm(current => ({ ...current, regionId: event.target.value, municipalityId: '' }))}>
        <option value="">Välj studieort</option>
        {regions.map(region => <option key={region.id} value={region.id}>{region.name}</option>)}
      </select>
      <label htmlFor="unit-municipality">Kommun</label>
      <select id="unit-municipality" required value={form.municipalityId}
        onChange={event => setForm(current => ({ ...current, municipalityId: event.target.value }))}>
        <option value="">Välj kommun</option>
        {currentRegion?.municipalities.map(municipality =>
          <option key={municipality.id} value={municipality.id}>{municipality.name}</option>)}
      </select>
      <label htmlFor="unit-slots">Antal platser</label>
      <input id="unit-slots" type="number" min="1" max="50" required value={form.slots}
        onChange={event => setForm(current => ({ ...current, slots: event.target.value }))} />
      <label htmlFor="unit-info">Information</label>
      <textarea id="unit-info" rows="4" value={form.description}
        onChange={event => setForm(current => ({ ...current, description: event.target.value }))} />
      <button type="submit" disabled={busy}>Lägg till verksamhet</button>
    </form>
    <h3>Alla verksamheter</h3>
    <details><summary>Visa alla handledares e-postadresser</summary>
      <p>{supervisorEmails.join('; ') || 'Inga handledare.'}</p>
    </details>
    <label className="admin-form" htmlFor="unit-search">Sök verksamhet, kommun eller studieort
      <input id="unit-search" type="search" value={search}
        onChange={event => setSearch(event.target.value)} />
    </label>
    {!units && !error && <p role="status">Laddar verksamheter…</p>}
    <div className="admin-region-list">{visibleUnits?.map(unit =>
      <UnitCard key={unit.id} unit={unit} candidates={candidates} regions={regions} busy={busy} change={change} />)}</div>
  </section>;
}
