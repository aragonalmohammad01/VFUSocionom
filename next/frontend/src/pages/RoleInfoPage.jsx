import { useEffect, useState } from 'react';
import ManagedContent from '../components/ManagedContent.jsx';
import { portalRequest } from '../api/portalRequest.js';
import './admin/AdminPage.css';

export default function RoleInfoPage({ role, email }) {
  const [files, setFiles] = useState(null);
  const [places, setPlaces] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (role !== 'handledare') return;
    const request = new AbortController();
    Promise.all([
      portalRequest('/api/content/supervisor-files', { signal: request.signal }),
      portalRequest('/api/portal/handledare/places', { signal: request.signal }),
    ]).then(([availableFiles, assignedPlaces]) => {
      setFiles(availableFiles);
      setPlaces(assignedPlaces);
    }).catch(cause => { if (!request.signal.aborted) setError(cause.message); });
    return () => request.abort();
  }, [role]);

  return <div className="admin-page">
    <p>{email}</p>
    <ManagedContent contentKey={role === 'handledare' ? 'supervisor_first' : 'coordinator_first'} />
    {role === 'handledare' && <section className="admin-panel">
      <h2>Mina platser och studenter</h2>
      {places?.length === 0 && <p>Du har inga tilldelade platser.</p>}
      <ul className="admin-item-list">{places?.map(place => <li key={place.placeId}>
        <strong>{place.unitName}, {place.municipality} · plats {place.placeId}</strong>
        {place.studentEmail ? <span>Student: {place.studentName} · <a href={`mailto:${place.studentEmail}`}>
          {place.studentEmail}</a>{place.studentPhone && <> · <a href={`tel:${place.studentPhone}`}>
            {place.studentPhone}</a></>}</span> : <span>Ingen student placerad.</span>}
      </li>)}</ul>
    </section>}
    {role === 'handledare' && <section className="admin-panel">
      <h2>Filer</h2>
      <p>Här finns filer som administratören har lagt upp.</p>
      {error && <p role="alert" className="admin-error">{error}</p>}
      <ul className="admin-item-list">{files?.map(file => <li key={file.id}>
        <a href={`/api/content/supervisor-files/${file.id}`}>{file.filename}</a>
      </li>)}</ul>
    </section>}
  </div>;
}
