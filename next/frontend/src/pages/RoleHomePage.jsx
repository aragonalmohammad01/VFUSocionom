import { useEffect, useState } from 'react';
import PortalLayout from '../components/PortalLayout.jsx';
import StudentPage from './student/StudentPage.jsx';
import AdminPage from './admin/AdminPage.jsx';
import RoleInfoPage from './RoleInfoPage.jsx';

export default function RoleHomePage({ role }) {
  const [home, setHome] = useState(null);
  const [error, setError] = useState('');
  const [loggingOut, setLoggingOut] = useState(false);

  useEffect(() => {
    const request = new AbortController();

    async function loadHome() {
      try {
        const response = await fetch(`/api/portal/${role}`, { signal: request.signal });
        if (response.status === 401 || response.status === 403) {
          window.location.replace('/login/');
          return;
        }
        if (!response.ok) throw new Error('Role home unavailable');
        setHome(await response.json());
      } catch {
        if (!request.signal.aborted) setError('Det gick inte att öppna sidan. Försök igen.');
      }
    }

    loadHome();
    return () => request.abort();
  }, [role]);

  async function logout() {
    setLoggingOut(true);
    setError('');
    try {
      const response = await fetch('/api/logout', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: '{}',
      });
      if (!response.ok) throw new Error('Logout failed');
      const { redirectUrl } = await response.json();
      window.location.replace(redirectUrl);
    } catch {
      setError('Det gick inte att logga ut. Försök igen.');
      setLoggingOut(false);
    }
  }

  const accountAction = home ? (
    <button className="portal-login-link" type="button" onClick={logout} disabled={loggingOut}>
      {loggingOut ? 'Loggar ut…' : 'Logga ut'}
    </button>
  ) : false;

  return (
    <PortalLayout title={role === 'student' ? undefined : home?.title} accountAction={accountAction}>
      {error && <p role="alert">{error}</p>}
      {home && (role === 'student' ? <StudentPage />
        : role === 'admin' ? <AdminPage email={home.email} /> : <RoleInfoPage role={role} email={home.email} />)}
      {!home && !error && <p role="status">Laddar sidan…</p>}
    </PortalLayout>
  );
}
