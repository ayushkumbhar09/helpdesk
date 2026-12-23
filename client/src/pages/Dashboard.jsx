import { api } from '../api.js';
import BarList from '../components/BarList.jsx';
import { ErrorMessage } from '../components/Feedback.jsx';
import { PRIORITY, STATUS } from '../labels.js';
import { useLoad } from '../useLoad.js';

const ACTIVE = ['OPEN', 'IN_PROGRESS', 'WAITING_ON_USER'];

function resolutionTime(hours) {
  if (hours === null) return { value: 'None yet', note: 'No ticket has been resolved' };
  if (hours < 1) return { value: 'Under 1 hour', note: 'From raised to resolved, on average' };
  return { value: `${hours} ${hours === 1 ? 'hour' : 'hours'}`, note: 'From raised to resolved, on average' };
}

export default function Dashboard() {
  const { data, error, reload } = useLoad(api.dashboard);

  if (error) return <ErrorMessage error={error} onRetry={reload} />;
  if (!data) return <p className="page-message">Loading dashboard…</p>;

  const active = ACTIVE.reduce((total, status) => total + data.ticketsByStatus[status], 0);
  const time = resolutionTime(data.averageResolutionHours);

  return (
    <>
      <h1>Dashboard</h1>
      <dl className="figures">
        <Figure label="Active tickets" value={active} note="Open, in progress or waiting" />
        <Figure
          label="Nobody assigned"
          value={data.unassignedActive}
          note={data.unassignedActive > 0 ? 'Someone needs to pick these up' : 'Every active ticket has an owner'}
          attention={data.unassignedActive > 0}
        />
        <Figure label="Time to resolve" value={time.value} note={time.note} />
        <Figure
          label="AI suggestions used"
          value={data.aiReviewed > 0 ? `${data.aiUsed} of ${data.aiReviewed}` : 'None yet'}
          note="Accepted or edited by an agent"
        />
      </dl>
      <div className="panels">
        <BarList
          title="All tickets by status"
          rows={Object.entries(data.ticketsByStatus).map(([status, count]) => (
            { label: STATUS[status], count, to: `/tickets?status=${status}` }
          ))}
        />
        <BarList
          title="Active tickets by priority"
          rows={Object.entries(data.activeByPriority).reverse().map(([priority, count]) => (
            { label: PRIORITY[priority], count }
          ))}
        />
        <BarList
          title="Active tickets by category"
          rows={data.activeByCategory.map(({ category, total }) => ({ label: category, count: total }))}
        />
      </div>
    </>
  );
}

function Figure({ label, value, note, attention }) {
  return (
    <div className={attention ? 'figure attention' : 'figure'}>
      <dt>{label}</dt>
      <dd>
        <strong>{value}</strong>
        <span>{note}</span>
      </dd>
    </div>
  );
}
