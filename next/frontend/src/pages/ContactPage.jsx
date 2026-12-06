import PortalLayout from '../components/PortalLayout.jsx';
import './ContactPage.css';

export default function ContactPage() {
  return (
    <PortalLayout title="Kontakt" activePage="contact">
      <address className="contact-details">
        <strong>Erika Ehn</strong>
        <a href="mailto:eraehn@hig.se">eraehn@hig.se</a>
        <span>026-648247</span>
      </address>
    </PortalLayout>
  );
}
