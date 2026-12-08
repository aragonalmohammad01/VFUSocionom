import './LandingPage.css';

export default function LandingPage() {
  return (
    <div className="landing-content">

      <section className="landing-intro">
        <span className="landing-label">
          SOCIONOMPROGRAMMET · HÖGSKOLAN I GÄVLE
        </span>

        <h1 className="landing-title">Välkommen till VFU-portalen!</h1>

        <p>
          VFU-portalen är en digital mötesplats för verksamhetsförlagd
          utbildning (VFU) inom socionomprogrammet vid Högskolan i Gävle.
          Här samlas information och administration för att underlätta
          planering och samordning av VFU-placeringar.
        </p>
      </section>

      <div className="landing-grid">

        <section className="landing-card">

          <h2>Om VFU</h2>

          <p>
            Verksamhetsförlagd utbildning är en del av
            socionomprogrammet där studenter får möjlighet att
            tillämpa sina teoretiska kunskaper i praktiken.
          </p>
        </section>

        <section className="landing-card">

          <h2>Planering och utbildningsperiod</h2>

          <p>
            Placeringsarbetet genomförs under termin 4.
            VFU-kursen genomförs under höstterminen i termin 5
            och avslutas i januari.
          </p>

          <p>
            Aktuella datum och utbildningsperioder
            uppdateras årligen.
          </p>
        </section>

        <section className="landing-card">

          <h2>Tillgång till portalen</h2>

          <p>Portalen är tillgänglig för:</p>

          <ul>
            <li>Studenter inom socionomprogrammet</li>
            <li>VFU-samordnare vid Högskolan i Gävle</li>
            <li>Lokala VFU-samordnare i berörda kommuner</li>
          </ul>

          <p>
            Logga in för att få tillgång till portalens
            funktioner utifrån din behörighet.
          </p>
        </section>

      </div>

      {/* Kontakt och support */}
      <section className="landing-contact">

        <div className="contact-information">
          <h2>Kontakt och support</h2>

          <p>
            Har du frågor om VFU-portalen?
            Kontakta portalens administratör.
          </p>
        </div>

        <div className="contact-details">
          <h3>Erika Ehn</h3>

          <p>Högskolan i Gävle</p>

          <a href="mailto:eraehn@hig.se">
            eraehn@hig.se
          </a>

          <a href="tel:+4626648247">
            026-64 82 47
          </a>
        </div>

      </section>

    </div>
  );
}
