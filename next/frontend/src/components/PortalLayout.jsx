import higLogo from '../assets/hig-logo.png';
import vfuLogo from '../assets/vfu-logo.png';
import LoginModal from './LoginModal.jsx';
import './PortalLayout.css';

const portalBrand = {
  name: 'VFU-portal SOCIONOM',
  university: 'Högskolan i Gävle',
  logoSize: 64,
};

export default function PortalLayout({ title, initiallyOpenLogin, contentClassName = '', accountAction, children }) {
  return (
    <div className="portal-page">
      <header className="portal-header">
        <div className="portal-container portal-brand">
          <a className="portal-home-link" href="/" aria-label="Till startsidan">
            <img src={vfuLogo} alt="" width={portalBrand.logoSize} height={portalBrand.logoSize} />
          </a>
          <div>
            <p className="portal-brand-title">{portalBrand.name}</p>
            <p className="portal-brand-subtitle">{portalBrand.university}</p>
          </div>
          {accountAction ?? <LoginModal initiallyOpen={initiallyOpenLogin} />}
        </div>
      </header>

      <main className={`portal-content ${contentClassName}`}>
        <div className="portal-container">
          {title && (
            <>
              <h1>{title}</h1>
              <hr />
            </>
          )}
          {children}
        </div>
      </main>

      <footer className="portal-footer">
        <div className="portal-container portal-footer-brand">
          <img src={higLogo} alt="" width={portalBrand.logoSize} height={portalBrand.logoSize} />
          <div>
            <p className="portal-brand-title">{portalBrand.name}</p>
            <p className="portal-brand-subtitle">{portalBrand.university}</p>
          </div>
        </div>
      </footer>
    </div>
  );
}
