import { createRoot } from 'react-dom/client';
import './styles/global.css';
import PortalLayout from './components/PortalLayout.jsx';
import LandingPage from './pages/LandingPage.jsx';

const initiallyOpenLogin = /^\/login\/?$/.test(window.location.pathname)
  || ['#login', '#logga-in'].includes(window.location.hash);

createRoot(document.getElementById('root')).render(
  <PortalLayout initiallyOpenLogin={initiallyOpenLogin} contentClassName="landing-background">
    <LandingPage />
  </PortalLayout>,
);
