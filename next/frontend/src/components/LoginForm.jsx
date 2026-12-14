import { useEffect, useRef, useState } from 'react';
import './LoginForm.css';

export default function LoginForm({ closing }) {
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const activeRequest = useRef(null);

  useEffect(() => () => activeRequest.current?.abort(), [closing]);

  async function handleSubmit(event) {
    event.preventDefault();
    if (closing || activeRequest.current) return;

    const form = event.currentTarget;
    const data = new FormData(form);
    const email = data.get('email');
    if (!email.trim()) {
      setError('Ange ditt StudentID eller din e-postadress.');
      return;
    }

    const request = new AbortController();
    activeRequest.current = request;
    setPending(true);
    setError('');
    let navigating = false;

    try {
      const response = await fetch('/api/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password: data.get('password') }),
        signal: request.signal,
      });

      if (response.status === 401) {
        form.elements.namedItem('password').value = '';
        setPasswordVisible(false);
        setError('Felaktiga inloggningsuppgifter, sorry');
      } else if (response.ok && response.headers.get('content-type')?.includes('application/json')) {
        const { redirectUrl } = await response.json();
        if (!redirectUrl) throw new Error('Missing login destination');
        if (request.signal.aborted) return;
        window.location.assign(redirectUrl);
        navigating = true;
      } else {
        setError('Inloggningen är inte tillgänglig just nu. Försök igen.');
      }
    } catch {
      if (!request.signal.aborted) {
        setError('Inloggningen är inte tillgänglig just nu. Försök igen.');
      }
    } finally {
      if (!navigating && !request.signal.aborted) {
        activeRequest.current = null;
        setPending(false);
      }
    }
  }

  return (
    <form className="login-form" aria-label="Inloggning" method="post" onSubmit={handleSubmit}>
      <label className="login-form-field">
        <span>StudentID / Email</span>
        <input
          name="email"
          type="text"
          autoComplete="username"
          placeholder="StudentID / Email"
          required
        />
      </label>

      <div className="login-form-field">
        <label htmlFor="login-password">Lösenord</label>
        <div className="login-form-password">
          <input
            id="login-password"
            name="password"
            type={passwordVisible ? 'text' : 'password'}
            autoComplete="current-password"
            placeholder="Ange lösenord"
            required
          />
          <button
            className="login-form-toggle"
            type="button"
            aria-label={passwordVisible ? 'Dölj lösenord' : 'Visa lösenord'}
            aria-controls="login-password"
            onClick={() => setPasswordVisible(visible => !visible)}
          >
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor"
              strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6Z" />
              <circle cx="12" cy="12" r="2.5" />
              {passwordVisible && <path d="M3 3l18 18" />}
            </svg>
          </button>
        </div>
      </div>

      {error && <p className="login-form-error" role="alert">{error}</p>}
      <button className="login-form-submit" type="submit" disabled={pending} aria-busy={pending}>
        {pending && <span className="login-form-spinner" aria-hidden="true" />}
        {pending ? 'Loggar in…' : 'Logga in'}
      </button>
    </form>
  );
}
