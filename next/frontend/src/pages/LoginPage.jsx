import LoginForm from '../components/LoginForm.jsx';
import PortalLayout from '../components/PortalLayout.jsx';
import './LoginPage.css';

const referenceUrl = import.meta.env.VITE_REFERENCE_URL || 'http://127.0.0.1:4567/';

export default function LoginPage() {
  return (
    <PortalLayout title="Logga in" activePage="login">
      <div className="login-page-columns">
        <section className="login-page-info" aria-labelledby="login-roles">
          <h2 id="login-roles">Här kan följande logga in</h2>
          <ul>
            <li><strong>Student</strong><br />Studenter loggar in med sitt datorkonto.</li>
            <li>
              <strong>VFU Samordnare</strong><br />
              Ett registreringsmail skickas till angivna VFU samordnare därefter
              loggar VFU Samordnare in med sin email.
            </li>
            <li><strong>Handledare</strong><br />Handledare loggar in med email och givet lösenord.</li>
          </ul>
        </section>
        <LoginForm referenceLoginUrl={new URL('/login/', referenceUrl).href} />
      </div>
    </PortalLayout>
  );
}
