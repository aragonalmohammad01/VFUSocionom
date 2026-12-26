import { useEffect, useState } from 'react';
import { portalRequest, withAttachment } from './studentApi.js';
import { letterLimit, normalizePhone, phoneError, validateLetter } from './studentValidation.js';
import ManagedContent from '../../components/ManagedContent.jsx';
import './StudentPage.css';

const endpoint = '/api/student';

function PersonalInformation({ profile, region }) {
  return (
    <dl className="student-details">
      <dt>Namn</dt><dd>{profile.fullName}</dd>
      <dt>E-post</dt><dd>{profile.email}</dd>
      <dt>Födelseår</dt><dd>{profile.birthYear}</dd>
      {region && <>
        <dt>Studieort</dt><dd>{region}</dd>
        <dt>Telefonnummer</dt><dd>{profile.phoneNumber || '–'}</dd>
      </>}
    </dl>
  );
}

function LetterFields({ initialLetter = '', hasAttachment = false }) {
  const [length, setLength] = useState(initialLetter.length);
  return (
    <>
      <label htmlFor="student-letter">Personligt brev</label>
      <p id="student-letter-help">Max ett A4. Presentera dig själv, dina tankar om socionomutbildningen och eventuella intresseområden inom socialt arbete. Ange dina kontaktuppgifter.</p>
      <textarea id="student-letter" name="personalLetter" defaultValue={initialLetter} required
        minLength={2} maxLength={letterLimit} rows={7} aria-describedby="student-letter-help"
        onChange={event => setLength(event.target.value.length)} />
      <p className="student-counter">{length} / {letterLimit}</p>
      {hasAttachment && <a href={`${endpoint}/attachment`}>Hämta bifogat personligt brev (PDF)</a>}
      <label htmlFor="student-pdf">{hasAttachment ? 'Ersätt bilagan' : 'Bifoga personligt brev'}</label>
      <input id="student-pdf" name="attachment" type="file" accept=".pdf,application/pdf" aria-describedby="student-pdf-help" />
      <p id="student-pdf-help">Valfritt. PDF, högst 5 MB.</p>
      {hasAttachment && <label className="student-checkbox"><input type="checkbox" name="removeAttachment" /> Ta bort bilagan</label>}
    </>
  );
}

function Registration({ view, submit, saving }) {
  const [phoneMessage, setPhoneMessage] = useState('');
  const unavailable = !view.dataProcessingNotice || view.regions.length === 0;
  function register(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const phone = fields.get('phone');
    const error = phoneError(phone);
    setPhoneMessage(error);
    if (error) {
      event.currentTarget.elements.phone.focus();
      return;
    }
    submit(() => {
      const attachment = validateLetter(fields);
      if (!window.confirm('Är du färdig med ditt personliga brev?')) return null;
      return portalRequest(`${endpoint}/register`, {
        method: 'POST',
        body: withAttachment('registration', {
          regionId: Number(fields.get('region')),
          phoneNumber: normalizePhone(phone),
          personalLetter: fields.get('personalLetter'),
          acceptedDataProcessing: fields.has('accepted'),
        }, attachment),
      });
    });
  }

  return (
    <section className="student-panel">
      <h1>Registrering</h1>
      <PersonalInformation profile={view.profile} />
      {view.regions.length === 0 && <p>Det finns inga studieorter att välja. Kontakta VFU-ansvarig.</p>}
      {!view.dataProcessingNotice && <p>Information om personuppgifter saknas. Kontakta VFU-ansvarig.</p>}
      <form className="student-form" onSubmit={register}>
        <label htmlFor="study-region">Studieort</label>
        <select id="study-region" name="region" defaultValue="" required disabled={view.regions.length === 0}>
          <option value="" disabled>Välj studieort</option>
          {view.regions.map(region => <option key={region.id} value={region.id}>{region.name}</option>)}
        </select>
        <p>Om du har särskilda skäl för att göra VFU på en annan studieort, kontakta VFU-ansvarig.</p>
        <label htmlFor="student-phone">Telefonnummer</label>
        <input id="student-phone" name="phone" type="tel" autoComplete="tel"
          defaultValue={view.profile.phoneNumber} aria-invalid={Boolean(phoneMessage)}
          aria-describedby={phoneMessage ? 'student-phone-message' : undefined}
          onChange={event => setPhoneMessage(phoneError(event.target.value))} />
        {phoneMessage && <p id="student-phone-message" className="student-message" role="alert">{phoneMessage}</p>}
        <LetterFields />
        {view.dataProcessingNotice && <>
          <p id="student-data-notice">{view.dataProcessingNotice}</p>
          <label className="student-checkbox">
            <input name="accepted" type="checkbox" required aria-describedby="student-data-notice" />
            Jag har läst informationen om hur mina personuppgifter behandlas.
          </label>
        </>}
        <button type="submit" disabled={saving || unavailable}>Skicka in</button>
      </form>
    </section>
  );
}

function RestartApplication({ submit, saving }) {
  function restart() {
    if (window.confirm('Vill du radera ansökan, det personliga brevet och eventuell bilaga och börja om?')) {
      submit(() => portalRequest(`${endpoint}/application`, { method: 'DELETE' }));
    }
  }

  return (
    <div className="student-restart">
      <p>Registrera en ny ansökan om du vill välja en annan studieort.</p>
      <button className="student-danger" type="button" disabled={saving} onClick={restart}>Gör om ansökan</button>
    </div>
  );
}

function Choices({ view, submit, saving }) {
  const [choices, setChoices] = useState([]);
  const required = view.requiredPreferences;
  function sendChoices(event) {
    event.preventDefault();
    submit(() => portalRequest(`${endpoint}/preferences`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ unitIds: choices }),
    }));
  }

  return (
    <section className="student-panel">
      <h1>Tillgängliga platser för studieorten {view.application.region}</h1>
      {required === 0 ? <p>Det finns inga tillgängliga verksamheter för din studieort just nu.</p> : <>
        <div className="student-units">
          {view.units.map(unit => (
            <article key={unit.id}>
              <h2>{unit.name} ({unit.municipality})</h2>
              {unit.description && <p>{unit.description}</p>}
            </article>
          ))}
        </div>
        <h2 className="student-section-heading">Val för VFU-platser</h2>
        <p>Läs platsbeskrivningarna och eventuella krav. Rangordna {required} {required === 1 ? 'verksamhet' : 'verksamheter'}.</p>
        <form className="student-form" onSubmit={sendChoices}>
          {Array.from({ length: Math.min(required, choices.length + 1) }, (_, index) => (
            <div className="student-choice" key={index}>
              <label htmlFor={`choice-${index}`}>Prioritet {index + 1}</label>
              <select id={`choice-${index}`} value={choices[index] ?? ''} required
                onChange={event => {
                  const value = Number(event.target.value);
                  setChoices(previous => value
                    ? [...previous.slice(0, index), value, ...previous.slice(index + 1)]
                    : previous.slice(0, index));
                }}>
                <option value="">Välj verksamhet</option>
                {view.units.filter(unit => choices[index] === unit.id || !choices.includes(unit.id))
                  .map(unit => <option key={unit.id} value={unit.id}>{unit.name} ({unit.municipality})</option>)}
              </select>
            </div>
          ))}
          <button type="submit" disabled={saving || choices.length !== required}>Skicka in</button>
        </form>
      </>}
      {view.editable && <RestartApplication submit={submit} saving={saving} />}
    </section>
  );
}

function Status({ view, submit, saving }) {
  const { application, assignment } = view;
  function saveLetter(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    submit(() => {
      const file = validateLetter(fields);
      if (file && fields.has('removeAttachment')) throw new Error('Välj antingen att ta bort eller ersätta bilagan.');
      return portalRequest(`${endpoint}/letter`, {
        method: 'PUT',
        body: withAttachment('letter', {
          personalLetter: fields.get('personalLetter'),
          removeAttachment: fields.has('removeAttachment'),
        }, file),
      });
    }, 'Det personliga brevet har uppdaterats.');
  }

  return (
    <section className="student-panel">
      <h1>Matchningsstatus</h1>
      {assignment ? <>
        <p><strong>{assignment.name}</strong> ({assignment.municipality})</p>
        {assignment.supervisors.length > 0 ? <ul>
          {assignment.supervisors.map(person => <li key={person.email}>
            {person.fullName} · <a href={`mailto:${person.email}`}>{person.email}</a>
          </li>)}
        </ul> : <p>Ingen handledare har tilldelats ännu.</p>}
      </> : <p>Väntar på matchning</p>}
      <h2 className="student-section-heading">Val för VFU-platser</h2>
      <ol className="student-preferences">
        {view.preferences.map(choice => <li key={choice.priority} value={choice.priority}>
          {choice.name} ({choice.municipality})
        </li>)}
      </ol>
      <h2 className="student-section-heading">Personlig information</h2>
      <PersonalInformation profile={view.profile} region={application.region} />
      {view.editable ? <>
        <form className="student-form" onSubmit={saveLetter}>
          <LetterFields initialLetter={application.personalLetter} hasAttachment={application.hasAttachment} />
          <button type="submit" disabled={saving}>Uppdatera personligt brev</button>
        </form>
        <RestartApplication submit={submit} saving={saving} />
      </> : <>
        <h3>Personligt brev</h3>
        <p className="student-letter">{application.personalLetter}</p>
        {application.hasAttachment && <a href={`${endpoint}/attachment`}>Hämta bifogat personligt brev (PDF)</a>}
        <p>Ansökan är låst för ändringar.</p>
      </>}
    </section>
  );
}

export default function StudentPage() {
  const [view, setView] = useState(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);
  const [version, setVersion] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    portalRequest(`${endpoint}/application`, { signal: request.signal })
      .then(setView)
      .catch(error => {
        if (!request.signal.aborted) setError(error.message);
      });
    return () => request.abort();
  }, []);

  async function submit(action, successMessage = '') {
    setSaving(true);
    setError('');
    setNotice('');
    try {
      const operation = action();
      if (!operation) return;
      await operation;
      try {
        setView(await portalRequest(`${endpoint}/application`));
        setVersion(current => current + 1);
        setNotice(successMessage);
      } catch {
        setView(null);
        setError('Ändringen sparades. Ladda om ansökan för att visa den.');
      }
    } catch (error) {
      setError(error.message);
    } finally {
      setSaving(false);
    }
  }

  const Step = view && { NEW: Registration, CHOOSE_VFU: Choices, STATUS: Status }[view.state];
  return (
    <div className="student-page">
      {error && <>
        <p className="student-message" role="alert">{error}</p>
        <a href="/student/">Ladda om ansökan</a>
      </>}
      {notice && <p className="student-message" role="status">{notice}</p>}
      {view?.state === 'NEW' && <ManagedContent contentKey="student_first" />}
      {view?.state === 'STATUS' && <ManagedContent contentKey="student_status" />}
      {Step && <Step key={version} view={view} submit={submit} saving={saving} />}
      {!view && !error && <p role="status">Laddar ansökan …</p>}
    </div>
  );
}
