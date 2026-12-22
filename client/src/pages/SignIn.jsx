import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ErrorMessage, Field } from '../components/Feedback.jsx';

export default function SignIn() {
  const { signIn } = useAuth();
  const [registering, setRegistering] = useState(false);
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      if (registering) await api.register(form);
      await signIn({ email: form.email, password: form.password });
    } catch (caught) {
      setError(caught);
      setBusy(false);
    }
  }

  return (
    <div className="sign-in">
      <section className="sign-in-intro">
        <p className="brand">Helpdesk</p>
        <h1>Something not working? Raise a ticket and follow it until it’s fixed.</h1>
      </section>
      <form className="sign-in-form" onSubmit={submit}>
        <h2>{registering ? 'Create your account' : 'Sign in'}</h2>
        <ErrorMessage error={error} />
        {registering && (
          <Field label="Full name" error={error?.fields.fullName}>
            <input name="fullName" value={form.fullName} onChange={update} autoComplete="name" maxLength={100} required />
          </Field>
        )}
        <Field label="Email" error={error?.fields.email}>
          <input name="email" type="email" value={form.email} onChange={update} autoComplete="username" required />
        </Field>
        <Field
          label="Password"
          hint={registering ? 'Use at least 12 characters.' : undefined}
          error={error?.fields.password}
        >
          <input
            name="password"
            type="password"
            value={form.password}
            onChange={update}
            autoComplete={registering ? 'new-password' : 'current-password'}
            minLength={registering ? 12 : undefined}
            maxLength={72}
            required
          />
        </Field>
        <button type="submit" className="primary" disabled={busy}>
          {registering ? 'Create account' : 'Sign in'}
        </button>
        <button
          type="button"
          className="link"
          onClick={() => {
            setRegistering(!registering);
            setError(null);
          }}
        >
          {registering ? 'I already have an account' : 'Create an account'}
        </button>
      </form>
    </div>
  );
}
