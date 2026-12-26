import { useEffect, useState } from 'react';
import { portalRequest } from '../../api/portalRequest.js';

const endpoint = '/api/admin/regions';
const validName = name => /^\p{L}{2,}$/u.test(name.trim());

export default function AdminRegions() {
  const [regions, setRegions] = useState([]);
  const [regionName, setRegionName] = useState('');
  const [municipalityNames, setMunicipalityNames] = useState({});
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal })
      .then(setRegions)
      .catch(cause => {
        if (!request.signal.aborted) setError(cause.message);
      })
      .finally(() => {
        if (!request.signal.aborted) setLoading(false);
      });
    return () => request.abort();
  }, []);

  async function change(key, path, options, success, clear) {
    setBusy(key);
    setError('');
    setMessage('');
    try {
      await portalRequest(path, options);
      const updated = await portalRequest(endpoint);
      setRegions(updated);
      clear?.();
      setMessage(success);
    } catch (cause) {
      setError(cause.message);
    } finally {
      setBusy('');
    }
  }

  function addRegion(event) {
    event.preventDefault();
    const name = regionName.trim();
    if (!validName(name)) return;
    change('region', endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name }),
    }, `Studieorten ${name} har lagts till.`, () => setRegionName(''));
  }

  function addMunicipality(event, region) {
    event.preventDefault();
    const name = (municipalityNames[region.id] ?? '').trim();
    if (!validName(name)) return;
    change(`municipality-${region.id}`, `${endpoint}/${region.id}/municipalities`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name }),
    }, `Kommunen ${name} har lagts till i ${region.name}.`, () =>
      setMunicipalityNames(current => ({ ...current, [region.id]: '' })));
  }

  function deleteRegion(region) {
    if (!window.confirm(`Ta bort studieorten ${region.name} och dess kommuner?`)) return;
    change(`region-${region.id}`, `${endpoint}/${region.id}`, { method: 'DELETE' },
      `Studieorten ${region.name} har tagits bort.`);
  }

  function deleteMunicipality(region, municipality) {
    if (!window.confirm(`Ta bort kommunen ${municipality.name} från ${region.name}?`)) return;
    change(`municipality-${municipality.id}`, `${endpoint}/${region.id}/municipalities/${municipality.id}`,
      { method: 'DELETE' }, `Kommunen ${municipality.name} har tagits bort från ${region.name}.`);
  }

  return (
    <section id="studieorter" className="admin-panel" aria-labelledby="regions-heading">
      <h2 id="regions-heading">Studieorter och kommuner</h2>
      <p>Studieorter visas för studenter när de registrerar sin ansökan. Kommunerna avgör vilka verksamheter som hör till studieorten.</p>
      <p>En studieort med en ansökan eller en verksamhet kan inte tas bort. En kommun med en verksamhet kan inte tas bort.</p>
      <p>Namn ska innehålla minst två bokstäver och inga mellanslag eller siffror.</p>
      {message && <p role="status" className="admin-success">{message}</p>}
      {error && <p role="alert" className="admin-error">{error}</p>}
      <form className="admin-form" onSubmit={addRegion}>
        <label htmlFor="region-name">Ny studieort</label>
        <div className="admin-form-row">
          <input id="region-name" type="text" maxLength="100" required value={regionName}
            onChange={event => setRegionName(event.target.value)} />
          <button type="submit" disabled={Boolean(busy) || !validName(regionName)}>Lägg till studieort</button>
        </div>
      </form>

      {loading && <p role="status">Laddar studieorter…</p>}
      {!loading && regions.length === 0 && <p>Det finns inga studieorter ännu.</p>}
      <div className="admin-region-list">
        {regions.map(region => (
          <article className="admin-region" key={region.id}>
            <div className="admin-region-heading">
              <h3>{region.name} <span>({region.municipalities.length} kommuner)</span></h3>
              <button type="button" className="admin-danger" disabled={Boolean(busy)}
                onClick={() => deleteRegion(region)}>Ta bort studieort</button>
            </div>
            <form className="admin-form" onSubmit={event => addMunicipality(event, region)}>
              <label htmlFor={`municipality-${region.id}`}>Ny kommun i {region.name}</label>
              <div className="admin-form-row">
                <input id={`municipality-${region.id}`} type="text" maxLength="100" required
                  value={municipalityNames[region.id] ?? ''}
                  onChange={event => setMunicipalityNames(current => ({
                    ...current, [region.id]: event.target.value,
                  }))} />
                <button type="submit" disabled={Boolean(busy) || !validName(municipalityNames[region.id] ?? '')}>
                  Lägg till kommun
                </button>
              </div>
            </form>
            {region.municipalities.length === 0 ? <p>Inga kommuner tillagda.</p> : (
              <ul className="admin-municipalities">
                {region.municipalities.map(municipality => (
                  <li key={municipality.id}>
                    <span>{municipality.name}</span>
                    <button type="button" className="admin-danger" disabled={Boolean(busy)}
                      onClick={() => deleteMunicipality(region, municipality)}>Ta bort</button>
                  </li>
                ))}
              </ul>
            )}
          </article>
        ))}
      </div>
    </section>
  );
}
