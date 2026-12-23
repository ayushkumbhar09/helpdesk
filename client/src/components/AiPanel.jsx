import { useState } from 'react';
import { api } from '../api.js';
import { PRIORITY } from '../labels.js';
import { useLoad } from '../useLoad.js';
import { ErrorMessage, Field } from './Feedback.jsx';

/** Asks the model for a proposal. Nothing on the ticket changes until the agent uses it. */
export default function AiPanel({ ticketId, onUsed }) {
  const status = useLoad(() => api.aiStatus(ticketId), [ticketId]);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function suggest() {
    setBusy(true);
    setError(null);
    try {
      await api.suggest(ticketId);
      status.reload();
    } catch (caught) {
      setError(caught);
    }
    setBusy(false);
  }

  if (!status.data) return <ErrorMessage error={status.error} onRetry={status.reload} />;
  const { enabled, pending } = status.data;
  if (!enabled && !pending) return null;

  return (
    <section className="ai" aria-label="AI suggestion">
      <ErrorMessage error={error} />
      {pending ? (
        <Suggestion
          key={pending.id}
          suggestion={pending}
          onDone={(used) => {
            status.reload();
            if (used) onUsed();
          }}
        />
      ) : (
        <div className="ai-ask">
          <p>Get a suggested category, priority and reply. You decide what to use.</p>
          <button type="button" onClick={suggest} disabled={busy}>
            {busy ? 'Reading the ticket…' : 'Suggest with AI'}
          </button>
        </div>
      )}
    </section>
  );
}

function Suggestion({ suggestion, onDone }) {
  const categories = useLoad(api.categories);
  const [form, setForm] = useState({
    categoryId: suggestion.categoryId ?? '',
    priority: suggestion.priority ?? 'MEDIUM',
    reply: suggestion.reply ?? '',
  });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function decide(action, used) {
    setBusy(true);
    setError(null);
    try {
      await action();
      onDone(used);
    } catch (caught) {
      setError(caught);
      setBusy(false);
    }
  }

  function accept(event) {
    event.preventDefault();
    decide(() => api.acceptSuggestion(suggestion.id, { ...form, categoryId: Number(form.categoryId) }), true);
  }

  return (
    <form onSubmit={accept}>
      <h2>AI suggestion</h2>
      <p className="hint">Written by {suggestion.modelName}. It can be wrong, so check it before you use it.</p>
      <ErrorMessage error={categories.error} onRetry={categories.reload} />
      <ErrorMessage error={error} />
      <div className="ai-fields">
        <Field label="Suggested category">
          <select name="categoryId" value={form.categoryId} onChange={update} required>
            <option value="" disabled>Choose one</option>
            {categories.data?.map((category) => (
              <option key={category.id} value={category.id}>{category.name}</option>
            ))}
          </select>
        </Field>
        <Field label="Suggested priority">
          <select name="priority" value={form.priority} onChange={update}>
            {Object.entries(PRIORITY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Field>
      </div>
      <Field label="Draft reply" hint="Clear this if you don’t want to send a reply.">
        <textarea name="reply" rows={5} value={form.reply} onChange={update} maxLength={5000} />
      </Field>
      <div className="actions">
        <button type="submit" className="primary" disabled={busy}>
          {form.reply.trim() ? 'Apply and send reply' : 'Apply'}
        </button>
        <button type="button" disabled={busy} onClick={() => decide(() => api.rejectSuggestion(suggestion.id), false)}>
          Dismiss
        </button>
      </div>
    </form>
  );
}
