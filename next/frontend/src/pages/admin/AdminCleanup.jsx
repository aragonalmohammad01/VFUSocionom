import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const endpoint = '/api/admin/cleanup';

export default function AdminCleanup({ mode }) {
  const [students, setStudents] = useState(null);
  const [supervisors, setSupervisors] = useState(null);
  const [units, setUnits] = useState(null);
  const [selected, setSelected] = useState([]);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function reload() {
    if (mode === 'all') {
      const [people, handlers] = await Promise.all([
        portalRequest('/api/admin/students'), portalRequest('/api/admin/supervisors'),
      ]);
      setStudents(people.total);
      setSupervisors(handlers.length);
    } else {
      setUnits(await portalRequest(`${endpoint}/units`));
    }
  }

  useEffect(() => { reload().catch(cause => setError(cause.message)); }, [mode]);

  async function remove(path, options, label) {
    if (!window.confirm(`Är du säker på att du vill ta bort ${label}?`)) return;
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const result = await portalRequest(path, options);
      setSelected([]);
      await reload();
      setMessage(`${result.count} poster har tagits bort.`);
    } catch (cause) { setError(cause.message); }
    finally { setBusy(false); }
  }

  return <section className="admin-panel">
    <h2>{mode === 'all' ? 'Ta bort studenter eller handledare' : 'Ta bort flera verksamheter och platser'}</h2>
    {error && <p role="alert" className="admin-error">{error}</p>}
    {message && <p role="status" className="admin-success">{message}</p>}
    {mode === 'all' ? <>
      <p>Ta bort föregående års studenter och deras ansökningar, eller ta bort alla handledare. Åtgärden kan inte ångras.</p>
      <div className="admin-actions">
        <button type="button" className="admin-danger" disabled={busy || students == null || students === 0}
          onClick={() => remove(`${endpoint}/students`, { method: 'DELETE' }, `alla ${students} studenter och deras ansökningar`)}>
          Ta bort alla studenter ({students ?? '…'})
        </button>
        <button type="button" className="admin-danger" disabled={busy || supervisors == null || supervisors === 0}
          onClick={() => remove(`${endpoint}/supervisors`, { method: 'DELETE' }, `alla ${supervisors} handledare`)}>
          Ta bort alla handledare ({supervisors ?? '…'})
        </button>
      </div>
    </> : <>
      <p>Här visas verksamheter utan studentval, placeringar eller handledare. Markera dem som ska tas bort.</p>
      {!units && !error && <p role="status">Laddar verksamheter…</p>}
      {units?.length === 0 && <p>Det finns inga verksamheter som kan tas bort.</p>}
      <ul className="admin-item-list">{units?.map(unit => <li key={unit.id}>
        <label><input type="checkbox" checked={selected.includes(unit.id)} disabled={busy}
          onChange={event => setSelected(current => event.target.checked
            ? [...current, unit.id] : current.filter(id => id !== unit.id))} />
          {unit.name} · {unit.municipality} · {unit.places.length} platser</label>
      </li>)}</ul>
      <div className="admin-actions">
        <button type="button" className="admin-danger" disabled={busy || selected.length === 0}
          onClick={() => remove(`${endpoint}/units/delete`, {
            method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(selected),
          }, `${selected.length} valda verksamheter och deras platser`)}>
          Ta bort valda verksamheter
        </button>
        <button type="button" className="admin-danger" disabled={busy || !units?.length}
          onClick={() => remove(`${endpoint}/units/unused`, { method: 'DELETE' },
            `alla ${units.length} lediga verksamheter och deras platser`)}>
          Ta bort alla lediga verksamheter
        </button>
      </div>
    </>}
  </section>;
}
