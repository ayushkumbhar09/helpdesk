import { Link, useSearchParams } from 'react-router';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { PriorityBadge, StatusBadge } from '../components/Badges.jsx';
import { ErrorMessage, Pager } from '../components/Feedback.jsx';
import { Person } from '../components/Person.jsx';
import { formatDate, PRIORITY, STATUS, timeAgo } from '../labels.js';
import { useLoad } from '../useLoad.js';

const STATUS_CHOICES = [['', 'All'], ...Object.entries(STATUS)];

export default function Tickets() {
  const { isStaff } = useAuth();
  // The filters live in the address, so a filtered list can be shared and the Back button works.
  const [params, setParams] = useSearchParams();
  const status = params.get('status') ?? '';
  const priority = params.get('priority') ?? '';
  const page = Number(params.get('page') ?? 0);
  const { data, error, loading, reload } = useLoad(
    () => api.tickets({ status, priority, page }),
    [status, priority, page],
  );

  function show(change) {
    const wanted = { status, priority, page: '', ...change };
    setParams(Object.fromEntries(Object.entries(wanted).filter(([, value]) => value)));
  }

  return (
    <>
      <div className="page-head">
        <h1>{isStaff ? 'All tickets' : 'Your tickets'}</h1>
        <Link to="/tickets/new" className="button primary">Raise a ticket</Link>
      </div>

      <div className="filters">
        <div className="tabs" role="group" aria-label="Status">
          {STATUS_CHOICES.map(([value, label]) => (
            <button key={value} type="button" aria-pressed={status === value} onClick={() => show({ status: value })}>
              {label}
            </button>
          ))}
        </div>
        <label>
          Priority
          <select value={priority} onChange={(event) => show({ priority: event.target.value })}>
            <option value="">Any</option>
            {Object.entries(PRIORITY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
      </div>

      <ErrorMessage error={error} onRetry={reload} />
      {loading && !data && <p className="page-message">Loading tickets…</p>}
      {data?.items.length === 0 && (
        <p className="panel empty">
          {status || priority
            ? 'No tickets match these filters.'
            : 'No tickets yet. Raise one when something needs fixing.'}
        </p>
      )}
      {data?.items.length > 0 && (
        <div className="table-wrap">
          <table className="tickets">
            <thead>
              <tr>
                <th scope="col">Ticket</th>
                <th scope="col">Status</th>
                <th scope="col">Priority</th>
                {isStaff && <th scope="col">Raised by</th>}
                <th scope="col">Assigned to</th>
                <th scope="col">Updated</th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((ticket) => (
                <tr key={ticket.id}>
                  <td className="ticket-title">
                    <Link to={`/tickets/${ticket.id}`}>{ticket.title}</Link>
                    <span className="muted">#{ticket.id} in {ticket.category}</span>
                  </td>
                  <td><StatusBadge status={ticket.status} /></td>
                  <td><PriorityBadge priority={ticket.priority} /></td>
                  {isStaff && <td className="on-wide"><Person person={ticket.requester} /></td>}
                  <td className="on-wide"><Person person={ticket.assignee} /></td>
                  <td className="nowrap muted" title={formatDate(ticket.updatedAt)}>{timeAgo(ticket.updatedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pager page={data.page} totalPages={data.totalPages} onChange={(next) => show({ page: next })} />}
    </>
  );
}
