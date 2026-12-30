import { useState } from 'react';
import { api } from '../api.js';
import Field from '../Field.jsx';
import Strands from '../public/Strands.jsx';

export default function Login({ salon, onSignedIn }) {
  const [error, setError] = useState(null);

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      await api.post('/api/auth/login', new URLSearchParams(new FormData(event.target)));
      await onSignedIn();
    } catch (e) {
      setError(e.status === 401 ? 'Email o password non corrette.' : e.message);
    }
  }

  return (
    <main className="login">
      <Strands />
      <form onSubmit={submit}>
        <p className="wordmark">{salon.name}</p>
        <h1>Entra nella gestione</h1>
        <Field label="Email"><input name="username" type="email" autoComplete="username" required /></Field>
        <Field label="Password"><input name="password" type="password" autoComplete="current-password" required /></Field>
        {error && <p className="alert" role="alert">{error}</p>}
        <button className="primary">Entra</button>
      </form>
    </main>
  );
}
