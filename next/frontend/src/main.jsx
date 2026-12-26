import { useEffect } from 'react';
import { createRoot } from 'react-dom/client';
import './styles/global.css';
import PortalLayout from './components/PortalLayout.jsx';
import LandingPage from './pages/LandingPage.jsx';
import RoleHomePage from './pages/RoleHomePage.jsx';
import ActivationPage from './pages/ActivationPage.jsx';

const path = window.location.pathname;
const role = /^\/(admin|student|vfu-samordnare|handledare)(?:\/.*)?$/.exec(path)?.[1];
const initiallyOpenLogin = /^\/login\/?$/.test(path)
  || ['#login', '#logga-in'].includes(window.location.hash);
const activationToken = /^\/activate\/([A-Za-z0-9_-]{43})\/?$/.exec(path)?.[1];

function Portal() {
  useEffect(() => {
    if (path !== '/' && !initiallyOpenLogin) return;

    const request = new AbortController();

    async function checkSession() {
      try {
        const response = await fetch('/api/session', { signal: request.signal });
        if (!response.ok) return;

        const { redirectUrl } = await response.json();
        if (!request.signal.aborted && redirectUrl) window.location.replace(redirectUrl);
      } catch {
        // Startsidan och inloggningen går att öppna även när backend är nere.
      }
    }

    checkSession();
    return () => request.abort();
  }, []);

  return activationToken ? <ActivationPage token={activationToken} /> : role ? <RoleHomePage role={role} /> : (
    <PortalLayout initiallyOpenLogin={initiallyOpenLogin} contentClassName="landing-background">
      <LandingPage />
    </PortalLayout>
  );
}

createRoot(document.getElementById('root')).render(<Portal />);
