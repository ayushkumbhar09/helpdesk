import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import AiPanel from '../components/AiPanel.jsx';
import { StatusBadge } from '../components/Badges.jsx';
import { ErrorMessage, Field } from '../components/Feedback.jsx';
import { Avatar, Person } from '../components/Person.jsx';
import StatusTrack from '../components/StatusTrack.jsx';
import { actionLabel, formatDate, PRIORITY, STATUS } from '../labels.js';
import { useLoad } from '../useLoad.js';

export default function TicketDetail() {
  const { id } = useParams();
  const { isStaff } = useAuth();
  const ticket = useLoad(() => api.ticket(id), [id]);
  const comments = useLoad(() => api.comments(id), [id]);
  const history = useLoad(() => (isStaff ? api.history(id) : Promise.resolve([])), [id, isStaff]);
  const agents = useLoad(() => (isStaff ? api.agents() : Promise.resolve([])), [isStaff]);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function change(action) {
    setBusy(true);
    setError(null);
    try {
      await action();
    } catch (caught) {
      setError(caught);
    }
    // Reload after a failure too: someone else may have changed the ticket.
    ticket.reload();
    history.reload();
    setBusy(false);
  }

  if (ticket.error) {
    return (
      <>
        <ErrorMessage error={ticket.error} onRetry={ticket.reload} />
        <Link to="/tickets">Back to tickets</Link>
      </>
    );
  }
  if (!ticket.data) return <p className="page-message">Loading ticket…</p>;

  const { title, description, status, priority, category, requester, assignee } = ticket.data;
  const finished = status === 'CLOSED' || status === 'CANCELLED';

  return (
    <article>
      <p className="back"><Link to="/tickets">Back to tickets</Link></p>
      <header className="stub">
        <p className="stub-number"><span>Ticket</span><strong>#{id}</strong></p>
        <div className="stub-body">
          <h1>{title}</h1>
          <StatusTrack status={status} />
        </div>
      </header>
      <ErrorMessage error={error} />

      <div className="detail">
        <div>
          <Message
            author={requester}
            head={<><strong>{requester.fullName}</strong> raised this on {formatDate(ticket.data.createdAt)}</>}
            body={description}
          />
          {isStaff && !finished && (
            <AiPanel
              ticketId={id}
              onUsed={() => {
                ticket.reload();
                comments.reload();
              }}
            />
          )}
          <h2>Conversation</h2>
          <ErrorMessage error={comments.error} onRetry={comments.reload} />
          {comments.data?.length === 0 && <p className="empty">No replies yet.</p>}
          {comments.data?.map((comment) => (
            <Message
              key={comment.id}
              author={comment.author}
              kind={comment.internalNote ? 'note' : comment.author.id === requester.id ? '' : 'answer'}
              head={(
                <>
                  <strong>{comment.author.fullName}</strong> on {formatDate(comment.createdAt)}
                  {comment.internalNote && <span className="note-label">Internal note, hidden from the user</span>}
                </>
              )}
              body={comment.body}
            />
          ))}
          {!finished && <CommentForm ticketId={id} canWriteNotes={isStaff} onAdded={comments.reload} />}
        </div>

        <aside className="panel">
          <StatusBadge status={status} />
          {ticket.data.allowedNextStatuses.length > 0 && (
            <div className="status-actions">
              {ticket.data.allowedNextStatuses.map((next) => (
                <button
                  key={next}
                  type="button"
                  className={next === 'CANCELLED' ? 'danger' : 'primary'}
                  disabled={busy}
                  onClick={() => change(() => api.changeStatus(id, next))}
                >
                  {actionLabel(status, next)}
                </button>
              ))}
            </div>
          )}

          {isStaff && !finished ? (
            <>
              <Field label="Assigned to">
                <select
                  value={assignee?.id ?? ''}
                  disabled={busy}
                  onChange={(event) => change(() => api.assign(id, Number(event.target.value)))}
                >
                  <option value="" disabled>Nobody yet</option>
                  {agents.data?.map((agent) => <option key={agent.id} value={agent.id}>{agent.fullName}</option>)}
                </select>
              </Field>
              <Field label="Priority">
                <select
                  value={priority}
                  disabled={busy}
                  onChange={(event) => change(() => api.changePriority(id, event.target.value))}
                >
                  {Object.entries(PRIORITY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                </select>
              </Field>
            </>
          ) : (
            <dl>
              <dt>Assigned to</dt>
              <dd><Person person={assignee} /></dd>
              <dt>Priority</dt>
              <dd>{PRIORITY[priority]}</dd>
            </dl>
          )}
          <dl>
            <dt>Raised by</dt>
            <dd><Person person={requester} /></dd>
            <dt>Category</dt>
            <dd>{category}</dd>
            {ticket.data.resolvedAt && (
              <>
                <dt>Resolved</dt>
                <dd>{formatDate(ticket.data.resolvedAt)}</dd>
              </>
            )}
          </dl>

          {isStaff && history.data?.length > 0 && (
            <>
              <h2>History</h2>
              <ul className="history">
                {history.data.map((entry) => (
                  <li key={`${entry.toStatus}-${entry.changedAt}`}>
                    <strong>{STATUS[entry.toStatus]}</strong>
                    <span className="muted">{entry.changedBy.fullName}, {formatDate(entry.changedAt)}</span>
                  </li>
                ))}
              </ul>
            </>
          )}
        </aside>
      </div>
    </article>
  );
}

function Message({ author, kind = '', head, body }) {
  return (
    <section className={`message ${kind}`}>
      <Avatar name={author.fullName} />
      <div className="bubble">
        <p className="message-head">{head}</p>
        <p className="body-text">{body}</p>
      </div>
    </section>
  );
}

function CommentForm({ ticketId, canWriteNotes, onAdded }) {
  const [body, setBody] = useState('');
  const [internalNote, setInternalNote] = useState(false);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await api.addComment(ticketId, { body, internalNote });
      setBody('');
      setInternalNote(false);
      onAdded();
    } catch (caught) {
      setError(caught);
    }
    setBusy(false);
  }

  return (
    <form className="reply" onSubmit={submit}>
      <ErrorMessage error={error} />
      <Field label={internalNote ? 'Internal note' : 'Reply'} error={error?.fields.body}>
        <textarea rows={4} value={body} onChange={(event) => setBody(event.target.value)} maxLength={5000} required />
      </Field>
      <div className="actions">
        <button type="submit" className="primary" disabled={busy}>{internalNote ? 'Add note' : 'Send reply'}</button>
        {canWriteNotes && (
          <label className="check">
            <input type="checkbox" checked={internalNote} onChange={(event) => setInternalNote(event.target.checked)} />
            Only agents can see this
          </label>
        )}
      </div>
    </form>
  );
}
