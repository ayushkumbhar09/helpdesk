import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ErrorMessage, Field } from '../components/Feedback.jsx';
import StatusTrack from '../components/StatusTrack.jsx';

// Shared accounts for visitors. The server creates them, and the password is public on purpose.
const DEMO_PASSWORD = 'demo-password';
const DEMO_ACCOUNTS = [
  { label: 'Open as a support agent', about: 'Every ticket, AI suggestions and the dashboard', email: 'demo.agent@helpdesk.demo' },
  { label: 'Open as an employee', about: 'Raise a ticket and follow it', email: 'demo.user@helpdesk.demo' },
];

export default function SignIn() {
  const { signIn } = useAuth();
  const [registering, setRegistering] = useState(false);
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [slow, setSlow] = useState(false);

  // The server sleeps when nobody uses it, so wake it while the visitor reads the page.
  useEffect(() => {
    api.categories().catch(() => {});
  }, []);

  useEffect(() => {
    if (!busy) return undefined;
    const timer = setTimeout(() => setSlow(true), 3000);
    return () => {
      clearTimeout(timer);
      setSlow(false);
    };
  }, [busy]);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function run(action) {
    setBusy(true);
    setError(null);
    try {
      await action();
    } catch (caught) {
      setError(caught);
      setBusy(false);
    }
  }

  function submit(event) {
    event.preventDefault();
    run(async () => {
      if (registering) await api.register(form);
      await signIn({ email: form.email, password: form.password });
    });
  }

  return (
    <div className="sign-in">
      <section className="sign-in-intro">
        <p className="brand">Helpdesk</p>
        <div>
          <h1>Raise a ticket and follow it until it’s fixed.</h1>
          <div className="stub sample" aria-hidden="true">
            <p className="stub-number"><span>Ticket</span><strong>#4</strong></p>
            <div className="stub-body">
              <p className="sample-title">VPN disconnects every few minutes</p>
              <StatusTrack status="IN_PROGRESS" />
              <p className="sample-ai"><strong>AI suggests</strong> Network, high priority, and a reply to check</p>
            </div>
          </div>
        </div>
        <div className="demo">
          <p>Just looking? Try the demo without an account.</p>
          <div className="demo-actions">
            {DEMO_ACCOUNTS.map(({ label, about, email }) => (
              <button
                key={email}
                type="button"
                disabled={busy}
                onClick={() => run(() => signIn({ email, password: DEMO_PASSWORD }))}
              >
                <strong>{label}</strong>
                <span>{about}</span>
              </button>
            ))}
          </div>
          {slow && <p role="status">The server is waking up. This can take up to 30 seconds.</p>}
        </div>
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
