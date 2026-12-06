import { createRoot } from 'react-dom/client';
import './styles/global.css';
import LandingPage from './pages/LandingPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import ContactPage from './pages/ContactPage.jsx';

const pages = new Map([
  ['/', LandingPage],
  ['/login/', LoginPage],
  ['/contact/', ContactPage],
]);
const pathname = window.location.pathname.replace(/\/?$/, '/');
const Page = pages.get(pathname) ?? LandingPage;

createRoot(document.getElementById('root')).render(<Page />);
