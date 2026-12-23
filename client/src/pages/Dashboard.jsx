import { api } from '../api.js';
import { ErrorMessage } from '../components/Feedback.jsx';
import { STATUS } from '../labels.js';
import { useLoad } from '../useLoad.js';

function describeResolutionTime(hours) {
  if (hours === null) return 'No ticket has been resolved yet.';
  if (hours < 1) return 'Tickets are resolved in under an hour on average.';
  return `Tickets take ${hours} ${hours === 1 ? 'hour' : 'hours'} to resolve on average.`;
}

export default function Dashboard() {
  const { data, error, reload } = useLoad(api.dashboard);

  if (error) return <ErrorMessage error={error} onRetry={reload} />;
  if (!data) return <p className="page-message">Loading dashboard…</p>;

  const counts = Object.entries(data.ticketsByStatus);
  const highest = Math.max(1, ...counts.map(([, count]) => count));
  const { unassignedActive, averageResolutionHours, aiReviewed, aiUsed } = data;

  return (
    <>
      <h1>Dashboard</h1>
      <p className="lead">
        {unassignedActive === 0
          ? 'Every active ticket has someone working on it.'
          : `${unassignedActive} active ${unassignedActive === 1 ? 'ticket has' : 'tickets have'} nobody assigned.`}
        {' '}
        {describeResolutionTime(averageResolutionHours)}
        {aiReviewed > 0 && ` Agents used ${aiUsed} of ${aiReviewed} AI ${aiReviewed === 1 ? 'suggestion' : 'suggestions'}.`}
      </p>
      <h2>Tickets by status</h2>
      <table className="bars">
        <tbody>
          {counts.map(([status, count]) => (
            <tr key={status}>
              <th scope="row">{STATUS[status]}</th>
              <td className="bar-cell">
                <span className={`bar bar-${status.toLowerCase()}`} style={{ width: `${(count / highest) * 100}%` }} />
              </td>
              <td className="count">{count}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}
