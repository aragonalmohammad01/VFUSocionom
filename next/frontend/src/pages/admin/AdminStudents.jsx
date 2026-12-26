import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const endpoint = '/api/admin/students';

export default function AdminStudents({ mode }) {
  const [overview, setOverview] = useState(null);
  const [selected, setSelected] = useState(null);
  const [search, setSearch] = useState('');
  const [form, setForm] = useState({ fullName: '', email: '', birthYear: '' });
  const [created, setCreated] = useState(null);
  const [csvFile, setCsvFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [importResult, setImportResult] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal }).then(setOverview).catch(cause => {
      if (!request.signal.aborted) setError(cause.message);
    });
    return () => request.abort();
  }, []);

  async function add(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setCreated(null);
    try {
      const result = await portalRequest(endpoint, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...form, birthYear: Number(form.birthYear) }),
      });
      setCreated(result);
      setForm({ fullName: '', email: '', birthYear: '' });
      setOverview(await portalRequest(endpoint));
    } catch (cause) {
      setError(cause.message);
    } finally {
      setBusy(false);
    }
  }

  async function open(student) {
    setSelected(null);
    setError('');
    try {
      setSelected(await portalRequest(`${endpoint}/${encodeURIComponent(student.email)}`));
    } catch (cause) {
      setError(cause.message);
    }
  }

  async function previewCsv(event) {
    event.preventDefault();
    if (!csvFile) return;
    setBusy(true);
    setError('');
    setPreview(null);
    setImportResult(null);
    try {
      const body = new FormData();
      body.append('file', csvFile);
      setPreview(await portalRequest(`${endpoint}/csv/preview`, { method: 'POST', body }));
    } catch (cause) {
      setError(cause.message);
    } finally {
      setBusy(false);
    }
  }

  async function importCsv() {
    if (!preview) return;
    setBusy(true);
    setError('');
    try {
      setImportResult(await portalRequest(`${endpoint}/csv/import`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(preview),
      }));
      setPreview(null);
      setCsvFile(null);
      setOverview(await portalRequest(endpoint));
    } catch (cause) {
      setError(cause.message);
    } finally {
      setBusy(false);
    }
  }

  async function remove() {
    if (!selected || !window.confirm(`Ta bort studenten ${selected.fullName} och studentens ansökan?`)) return;
    setBusy(true);
    setError('');
    try {
      await portalRequest(`${endpoint}/${encodeURIComponent(selected.email)}`, { method: 'DELETE' });
      setSelected(null);
      setOverview(await portalRequest(endpoint));
    } catch (cause) {
      setError(cause.message);
    } finally {
      setBusy(false);
    }
  }

  const filtered = overview?.students.filter(student =>
    [student.fullName, student.email, student.phoneNumber, String(student.birthYear)]
      .some(value => value.toLocaleLowerCase('sv-SE').includes(search.toLocaleLowerCase('sv-SE')))) ?? [];

  return (
    <section className="admin-panel">
      <h2>{mode === 'add' ? 'Lägg till studenter' : 'Visa studenter'}</h2>
      {error && <p role="alert" className="admin-error">{error}</p>}
      {mode === 'add' && <>
        <p>Registrera en student i taget eller granska en CSV-fil innan studenterna läggs till. Ett nytt lösenord skapas för varje student.</p>
        <form className="admin-form" onSubmit={add}>
          <label htmlFor="student-name">Namn</label>
          <input id="student-name" required maxLength="255" value={form.fullName}
            onChange={event => setForm(current => ({ ...current, fullName: event.target.value }))} />
          <label htmlFor="student-email">E-postadress</label>
          <input id="student-email" type="email" required value={form.email}
            onChange={event => setForm(current => ({ ...current, email: event.target.value }))} />
          <label htmlFor="student-year">Födelseår</label>
          <input id="student-year" type="number" min="1000" max="9999" required value={form.birthYear}
            onChange={event => setForm(current => ({ ...current, birthYear: event.target.value }))} />
          <button type="submit" disabled={busy}>Lägg till student</button>
        </form>
        {created && <p role="status" className="admin-success">
          Studenten {created.email} är tillagd. {created.mailSent ? 'E-post har skickats.' : <>
            Spara lösenordet och lämna det till studenten: <strong>{created.temporaryPassword}</strong>
          </>}
        </p>}
        <h3>Läs in klasslista från CSV</h3>
        <p>Filen ska ha kolumner för namn, e-post och födelseår.</p>
        <form className="admin-form" onSubmit={previewCsv}>
          <label htmlFor="student-csv">Välj CSV-fil</label>
          <input id="student-csv" type="file" accept=".csv,text/csv" required
            onChange={event => { setCsvFile(event.target.files?.[0] ?? null); setPreview(null); }} />
          <button type="submit" disabled={busy || !csvFile}>Granska fil</button>
        </form>
        {preview && <div className="admin-detail">
          <h4>Granska {preview.length} studenter</h4>
          <div className="admin-table-wrap"><table className="admin-table"><thead><tr>
            <th>Namn</th><th>E-post</th><th>Födelseår</th>
          </tr></thead><tbody>{preview.map((student, index) => <tr key={`${student.email}-${index}`}>
            <td>{student.fullName}</td><td>{student.email}</td><td>{student.birthYear}</td>
          </tr>)}</tbody></table></div>
          <div className="admin-actions">
            <button type="button" disabled={busy} onClick={importCsv}>Ser bra ut – lägg till</button>
            <button type="button" className="admin-danger" disabled={busy} onClick={() => setPreview(null)}>Avbryt</button>
          </div>
        </div>}
        {importResult && <div role="status" className="admin-success">
          <p>{importResult.rows} rader granskades. {importResult.added.length} studenter lades till och {importResult.existing} fanns redan.</p>
          {importResult.added.length > 0 && <><p>{importResult.added.every(student => student.mailSent)
            ? 'E-post har skickats till de nya studenterna.' : 'Spara lösenorden innan du lämnar sidan:'}</p>
            {importResult.added.some(student => student.temporaryPassword) && <ul>
              {importResult.added.filter(student => student.temporaryPassword).map(student => <li key={student.email}>
                {student.email}: <strong>{student.temporaryPassword}</strong>
              </li>)}
            </ul>}</>}
        </div>}
      </>}
      {mode === 'show' && <>
        {overview && <p>{overview.total} studenter totalt · {overview.registered} har registrerat ansökan · {overview.submitted} har lämnat VFU-val.</p>}
        <label className="admin-form" htmlFor="student-search">Sök på namn, e-post, telefon eller födelseår
          <input id="student-search" type="search" value={search} onChange={event => setSearch(event.target.value)} />
        </label>
        {!overview && !error && <p role="status">Laddar studenter…</p>}
        {overview && <>
          <details><summary>Visa alla studenters e-postadresser</summary>
            <p>{overview.students.map(student => student.email).join(', ') || 'Inga studenter.'}</p>
          </details>
          <ul className="admin-item-list">
            {filtered.map(student => <li key={student.email}>
              <button type="button" onClick={() => open(student)}>{student.fullName}</button>
              <span>{student.registered ? 'Registrerad' : 'Inte registrerad'} · {student.submitted ? 'VFU-val lämnade' : 'Inga VFU-val'}</span>
            </li>)}
          </ul>
        </>}
        {selected && <div className="admin-detail">
          <h3>{selected.fullName}</h3>
          <dl>
            <dt>E-post</dt><dd>{selected.email}</dd>
            <dt>Födelseår</dt><dd>{selected.birthYear}</dd>
            <dt>Studieort</dt><dd>{selected.region || 'Ej angiven'}</dd>
            <dt>Telefon</dt><dd>{selected.phoneNumber || 'Ej angivet'}</dd>
            <dt>Placering</dt><dd>{selected.placement || 'Ingen placering'}</dd>
          </dl>
          <h4>VFU-val</h4>
          {selected.choices.length === 0 ? <p>Inga val.</p> : <ol>
            {selected.choices.map(choice => <li key={choice.priority}>{choice.name} ({choice.municipality})</li>)}
          </ol>}
          <h4>Personligt brev</h4>
          <p className="admin-letter">{selected.personalLetter || 'Ej angivet'}</p>
          <button type="button" className="admin-danger" disabled={busy} onClick={remove}>Ta bort student</button>
        </div>}
      </>}
    </section>
  );
}
