import { useEffect, useState } from 'react';
import { portalRequest } from './studentApi.js';
import './StudentPage.css';

const endpoint = '/api/admin/student-settings';

export default function StudentSettings() {
  const [max, setMax] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const request = new AbortController();
    portalRequest(endpoint, { signal: request.signal })
      .then(settings => setMax(settings.maxPreferences))
      .catch(error => {
        if (!request.signal.aborted) setError(error.message);
      });
    return () => request.abort();
  }, []);

  async function save(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    setMessage('');
    try {
      await portalRequest(endpoint, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ maxPreferences: Number(max) }),
      });
      setMessage('Inställningen har sparats.');
    } catch (error) {
      setError(error.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="student-page student-panel">
      <h2>VFU-önskemål</h2>
      <form className="student-form" onSubmit={save}>
        <label htmlFor="max-preferences">Maximalt antal önskemål per student</label>
        <input id="max-preferences" type="number" min="1" max="2147483647" step="1" required
          value={max} onChange={event => setMax(event.target.value)} />
        <button type="submit" disabled={saving || max === ''}>Spara</button>
      </form>
      {message && <p role="status">{message}</p>}
      {error && <p role="alert">{error}</p>}
    </section>
  );
}
