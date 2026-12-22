import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ErrorMessage, Pager } from '../components/Feedback.jsx';
import { formatDate, PRIORITY, STATUS } from '../labels.js';
import { useLoad } from '../useLoad.js';

export default function Tickets() {
  const { isStaff } = useAuth();
  const [filters, setFilters] = useState({ status: '', priority: '', page: 0 });
  const { data, error, loading, reload } = useLoad(() => api.tickets(filters), [filters]);

  const filter = (event) => setFilters({ ...filters, [event.target.name]: event.target.value, page: 0 });
  const filtered = filters.status || filters.priority;

  return (
    <>
      <div className="page-head">
        <h1>{isStaff ? 'All tickets' : 'Your tickets'}</h1>
        <Link to="/tickets/new" className="button primary">Raise a ticket</Link>
      </div>

      <div className="filters">
        <label>
          Status
          <select name="status" value={filters.status} onChange={filter}>
            <option value="">Any</option>
            {Object.entries(STATUS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <label>
          Priority
          <select name="priority" value={filters.priority} onChange={filter}>
            <option value="">Any</option>
            {Object.entries(PRIORITY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
      </div>

      <ErrorMessage error={error} onRetry={reload} />
      {loading && !data && <p className="page-message">Loading tickets…</p>}
      {data?.items.length === 0 && (
        <p className="empty">
          {filtered ? 'No tickets match these filters.' : 'No tickets yet. Raise one when something needs fixing.'}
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
                <th scope="col">Category</th>
                {isStaff && <th scope="col">Raised by</th>}
                <th scope="col">Assigned to</th>
                <th scope="col">Updated</th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((ticket) => (
                <tr key={ticket.id} className={`priority-${ticket.priority.toLowerCase()}`}>
                  <td className="ticket-title">
                    <Link to={`/tickets/${ticket.id}`}>{ticket.title}</Link>
                    <span className="muted">#{ticket.id}</span>
                  </td>
                  <td><span className={`status status-${ticket.status.toLowerCase()}`}>{STATUS[ticket.status]}</span></td>
                  <td>{PRIORITY[ticket.priority]}</td>
                  <td>{ticket.category}</td>
                  {isStaff && <td className="nowrap">{ticket.requester.fullName}</td>}
                  <td className="nowrap">{ticket.assignee?.fullName ?? <span className="muted">Nobody yet</span>}</td>
                  <td className="nowrap">{formatDate(ticket.updatedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <Pager page={data.page} totalPages={data.totalPages} onChange={(page) => setFilters({ ...filters, page })} />}
    </>
  );
}
