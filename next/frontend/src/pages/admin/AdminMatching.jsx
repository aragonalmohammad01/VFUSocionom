import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';
import { downloadCsv } from './downloadCsv.js';

const endpoint = '/api/admin/matching';
const json = body => ({ method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });

export default function AdminMatching({ mode }) {
  const [data, setData] = useState(null);
  const [studentEmail, setStudentEmail] = useState('');
  const [placeId, setPlaceId] = useState('');
  const [showPreview, setShowPreview] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal }).then(setData).catch(cause => {
      if (!request.signal.aborted) setError(cause.message);
    });
    return () => request.abort();
  }, []);

  async function change(path, options, success) {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const result = await portalRequest(path, options);
      setData(await portalRequest(endpoint));
      setShowPreview(false);
      setMessage(typeof success === 'function' ? success(result) : success);
      setStudentEmail('');
      setPlaceId('');
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  function confirm() {
    if (!data?.proposal.matches.length || !window.confirm('Bekräfta den föreslagna matchningen?')) return;
    change(`${endpoint}/confirm`, json(data.proposal.matches.map(match =>
      ({ email: match.email, placeId: match.placeId }))), 'Matchningen har sparats. Skicka besked när den ska visas för studenterna.');
  }

  function manual(event) {
    event.preventDefault();
    change(`${endpoint}/manual`, json({ email: studentEmail, placeId: Number(placeId) }),
      'Studenten har placerats. Skicka besked när placeringen ska visas.');
  }

  const allPlaces = data?.units.flatMap(unit => unit.places.map(place => ({ ...place, unitName: unit.name,
    municipality: unit.municipality, regions: unit.regions }))) ?? [];

  return <section className="admin-panel">
    <h2>{mode === 'matched' ? 'Matchade studenter' : 'Matchning'}</h2>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {message && <p role="status" className="admin-success">{message}</p>}
    {!data && !error && <p role="status">Laddar matchning…</p>}
    {data && mode === 'match' && <>
      <h3>Statistik</h3>
      <p>{data.statistics.students - data.statistics.registered} studenter har inte valt studieort. {data.statistics.students - data.statistics.placed} studenter saknar plats. {data.statistics.emptyPlaces} av {data.statistics.places} platser saknar student.</p>
      <ul>{data.statistics.regions.map(region => <li key={region.region}>
        {region.region}: {region.students} studenter och {region.places} platser.
      </li>)}</ul>
      <p>Automatisk matchning tar endast med studenter som har lämnat VFU-val och ännu saknar plats.</p>
      <button type="button" disabled={busy} onClick={() => setShowPreview(true)}>Granska automatisk matchning</button>
      {showPreview && <div className="admin-detail">
        <h3>Förslag till matchning</h3>
        <p>{data.proposal.matches.length} matchningar · {data.proposal.unmatched} studenter utan förslag.</p>
        <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
          <th>Student</th><th>Verksamhet</th><th>Kommun</th><th>Handledare</th><th>Prioritet</th>
        </tr></thead><tbody>{data.proposal.matches.map(match => <tr key={match.email}>
          <td>{match.fullName}</td><td>{match.unitName}</td><td>{match.municipality}</td>
          <td>{match.supervisors || 'Ingen handledare'}</td><td>{match.priority}</td>
        </tr>)}</tbody></table></div>
        <div className="admin-actions">
          <button type="button" disabled={busy || data.proposal.matches.length === 0} onClick={confirm}>Ser bra ut – spara matchning</button>
          <button type="button" className="admin-danger" onClick={() => setShowPreview(false)}>Avbryt</button>
          <button type="button" onClick={() => downloadCsv('matchning.csv',
            ['Student', 'E-post', 'Verksamhet', 'Kommun', 'Handledare', 'Prioritet'],
            data.proposal.matches.map(match => [match.fullName, match.email, match.unitName,
              match.municipality, match.supervisors, match.priority]))}>Ladda ner förslag som CSV</button>
        </div>
      </div>}
      <h3>Manuell matchning</h3>
      <form className="admin-form" onSubmit={manual}>
        <label htmlFor="match-student">Student utan plats</label>
        <select id="match-student" required value={studentEmail} onChange={event => setStudentEmail(event.target.value)}>
          <option value="">Välj student</option>
          {data.unmatchedStudents.map(student => <option key={student.email} value={student.email}>
            {student.fullName} ({student.region})
          </option>)}
        </select>
        <label htmlFor="match-place">Ledig plats</label>
        <select id="match-place" required value={placeId} onChange={event => setPlaceId(event.target.value)}>
          <option value="">Välj plats</option>
          {data.openPlaces.map(place => <option key={place.id} value={place.id}>
            {place.unitName} · {place.municipality} · {place.regions} (plats {place.id})
          </option>)}
        </select>
        <button type="submit" disabled={busy || !studentEmail || !placeId}>Matcha student till plats</button>
      </form>
      <h3>Alla platser</h3>
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
        <th>Plats</th><th>Verksamhet</th><th>Student</th><th>Handledare</th><th>Reserverad</th>
      </tr></thead><tbody>{allPlaces.map(place => <tr key={place.id}>
        <td>{place.id}</td><td>{place.unitName} ({place.municipality})</td>
        <td>{place.studentName || 'Ingen student'}</td>
        <td>{place.supervisors.map(person => person.fullName).join(', ') || 'Ingen handledare'}</td>
        <td><input type="checkbox" checked={place.reserved} disabled={busy}
          aria-label={`Reservera plats ${place.id}`}
          onChange={event => change(`/api/admin/places/${place.id}/reserved`,
            { method: 'PUT', headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ reserved: event.target.checked }) }, 'Reserveringen har ändrats.')} /></td>
      </tr>)}</tbody></table></div>
      <p>Matchning skickar inga meddelanden automatiskt. Skicka besked när placeringarna är klara.</p>
      <button type="button" className="admin-danger" disabled={busy || data.placements.every(place => place.published)}
        onClick={() => window.confirm('Skicka besked om alla nya placeringar?') &&
          change(`${endpoint}/notices`, { method: 'POST' }, result =>
            `${result.sent} e-postmeddelanden skickades. ${result.simulated} besked simulerades i utvecklingsläge.`)}>
        Skicka besked till matchade studenter
      </button>
    </>}
    {data && mode === 'matched' && <>
      <p>{data.placements.length} studenter har en plats.</p>
      <button type="button" onClick={() => downloadCsv('matchade-studenter.csv',
        ['Student', 'E-post', 'Verksamhet', 'Kommun', 'Handledare', 'Besked'],
        data.placements.map(place => [place.fullName, place.email, place.unitName,
          place.municipality, place.supervisors, place.published ? 'Skickat' : 'Ej skickat']))}>
        Ladda ner matchningsresultat som CSV
      </button>
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
        <th>Student</th><th>Verksamhet</th><th>Handledare</th><th>Besked</th><th>Åtgärd</th>
      </tr></thead><tbody>{data.placements.map(place => <tr key={place.email}>
        <td>{place.fullName}<br />{place.email}</td>
        <td>{place.unitName} ({place.municipality})</td>
        <td>{place.supervisors || 'Ingen handledare'}</td>
        <td>{place.published ? 'Skickat' : 'Ej skickat'}</td>
        <td><button type="button" className="admin-danger" disabled={busy}
          onClick={() => window.confirm(`Ta bort ${place.fullName} från platsen?`) &&
            change(`${endpoint}/${encodeURIComponent(place.email)}`, { method: 'DELETE' },
              'Studenten har tagits bort från platsen.')}>Ta bort placering</button></td>
      </tr>)}</tbody></table></div>
    </>}
  </section>;
}
