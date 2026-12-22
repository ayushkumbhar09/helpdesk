import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { api } from '../api.js';
import { ErrorMessage, Field } from '../components/Feedback.jsx';
import { useLoad } from '../useLoad.js';

export default function NewTicket() {
  const navigate = useNavigate();
  const categories = useLoad(api.categories);
  const [form, setForm] = useState({ title: '', description: '', categoryId: '' });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const ticket = await api.createTicket({ ...form, categoryId: Number(form.categoryId) });
      navigate(`/tickets/${ticket.id}`);
    } catch (caught) {
      setError(caught);
      setBusy(false);
    }
  }

  return (
    <form className="narrow" onSubmit={submit}>
      <h1>Raise a ticket</h1>
      <ErrorMessage error={categories.error} onRetry={categories.reload} />
      <ErrorMessage error={error} />
      <Field label="What’s the problem?" hint="One line, such as “VPN disconnects every few minutes”." error={error?.fields.title}>
        <input name="title" value={form.title} onChange={update} maxLength={150} required />
      </Field>
      <Field label="Category" error={error?.fields.categoryId}>
        <select name="categoryId" value={form.categoryId} onChange={update} required>
          <option value="">Choose one</option>
          {categories.data?.map((category) => (
            <option key={category.id} value={category.id}>{category.name}: {category.description}</option>
          ))}
        </select>
      </Field>
      <Field label="Details" hint="When did it start, and what have you tried?" error={error?.fields.description}>
        <textarea name="description" rows={7} value={form.description} onChange={update} maxLength={5000} required />
      </Field>
      <div className="actions">
        <button type="submit" className="primary" disabled={busy}>Raise ticket</button>
        <Link to="/tickets">Back to tickets</Link>
      </div>
    </form>
  );
}
