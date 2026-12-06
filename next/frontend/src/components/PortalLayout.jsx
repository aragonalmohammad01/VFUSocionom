import higLogo from '../assets/hig-logo.png';
import vfuLogo from '../assets/vfu-logo.png';
import './PortalLayout.css';

export default function PortalLayout({ title, activePage, children }) {
  return (
    <div className="portal-page">
      <header className="portal-header">
        <div className="portal-container portal-brand">
          <img src={vfuLogo} alt="" width="64" height="64" />
          <div>
            <p className="portal-brand-title">VFU-portal SOCIONOM</p>
            <p className="portal-brand-subtitle">Högskolan i Gävle</p>
          </div>
        </div>
        <nav className="portal-container" aria-label="Huvudnavigation">
          <ul className="portal-nav">
            <li><a href="/" aria-current={activePage === 'home' ? 'page' : undefined}>Hem</a></li>
            <li><a href="/contact/" aria-current={activePage === 'contact' ? 'page' : undefined}>Kontakt</a></li>
            <li><a href="/login/" aria-current={activePage === 'login' ? 'page' : undefined}>Logga in</a></li>
          </ul>
        </nav>
      </header>

      <main className="portal-container portal-content">
        <h1>{title}</h1>
        <hr />
        {children}
      </main>

      <footer className="portal-footer">
        <img src={higLogo} alt="Högskolan i Gävle" width="64" height="64" />
      </footer>
    </div>
  );
}
