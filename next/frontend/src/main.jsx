import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';

function App() {
  const [status, setStatus] = useState('Kontrollerar anslutningen…');

  useEffect(() => {
    const request = new AbortController();

    async function checkConnection() {
      try {
        const response = await fetch('/actuator/health', { signal: request.signal });
        const health = await response.json();
        if (health.status === 'DOWN') {
          setStatus('Spring Boot svarar men databasen är inte tillgänglig.');
        } else if (response.ok && health.status === 'UP') {
          setStatus('Spring Boot och PostgreSQL är anslutna.');
        } else {
          setStatus('Statuskontrollen gav ett oväntat svar.');
        }
      } catch {
        if (!request.signal.aborted) {
          setStatus('Kunde inte nå Spring Boot. Kontrollera att backend är startad.');
        }
      }
    }

    checkConnection();
    return () => request.abort();
  }, []);

  return (
    <main>
      <h1>VFU-portalen</h1>
      <p role="status">{status}</p>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
