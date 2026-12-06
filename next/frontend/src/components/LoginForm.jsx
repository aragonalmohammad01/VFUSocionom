import './LoginForm.css';

export default function LoginForm({ referenceLoginUrl }) {
  return (
    <form className="login-form" aria-label="Inloggning" action={referenceLoginUrl} method="post">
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

      <label className="login-form-field">
        <span>Lösenord</span>
        <input
          name="password"
          type="password"
          autoComplete="current-password"
          placeholder="Ange lösenord"
          required
        />
      </label>

      <button type="submit">Logga in</button>
    </form>
  );
}
