import { PRIORITY, STATUS } from '../labels.js';

const LEVELS = Object.keys(PRIORITY);

export function StatusBadge({ status }) {
  return <span className={`status status-${status.toLowerCase()}`}>{STATUS[status]}</span>;
}

/** More filled steps mean more urgent, so the level does not depend on colour. */
export function PriorityBadge({ priority }) {
  const level = LEVELS.indexOf(priority);
  return (
    <span className={`priority priority-${priority.toLowerCase()}`}>
      <span className="steps" aria-hidden="true">
        {LEVELS.map((name, index) => <i key={name} className={index <= level ? 'on' : undefined} />)}
      </span>
      {PRIORITY[priority]}
    </span>
  );
}
