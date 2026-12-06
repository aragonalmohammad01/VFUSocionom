import PortalLayout from '../components/PortalLayout.jsx';
import './LandingPage.css';

export default function LandingPage() {
  return (
    <PortalLayout title="Välkommen till VFU-portalen!" activePage="home">
      <div className="landing-content">
        <p>
          Det här är Högskolan i Gävles informationssida och forum för socionomprogrammets
          kurs Verksamhetsförlagd Utbildning (VFU). Här sker placeringsarbetet under
          termin 4 i utbildningen, och de som har behörighet till portalens olika sidor
          är VFU-samordnare på HiG, lokala VFU-samordnare i kommuner tillhörande studieorter,
          samt studenter inom socionomprogrammet.
        </p>
        <p>
          VFU-kursen startar under hösttermin 5, och slutar samtidigt som terminen i januari.
          Aktuella datum uppdateras för varje år, beroende på hur perioderna är planerade.
        </p>
        <p>
          Vid frågor vänd er till sidans administratör Erika Ehn, mail{' '}
          <a href="mailto:eraehn@hig.se">eraehn@hig.se</a> eller telefon 026-648247.
        </p>
      </div>
    </PortalLayout>
  );
}
