export const STATUS = {
  OPEN: 'Open',
  IN_PROGRESS: 'In progress',
  WAITING_ON_USER: 'Waiting on user',
  RESOLVED: 'Resolved',
  CLOSED: 'Closed',
  CANCELLED: 'Cancelled',
};

export const PRIORITY = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High', CRITICAL: 'Critical' };

export const ROLE = { USER: 'User', AGENT: 'Agent', ADMIN: 'Admin' };

/** The button for a move depends on where the ticket is now. */
export function actionLabel(from, to) {
  if (to === 'IN_PROGRESS') {
    if (from === 'OPEN') return 'Start work';
    return from === 'RESOLVED' ? 'Reopen' : 'Resume work';
  }
  return {
    WAITING_ON_USER: 'Wait for user',
    RESOLVED: 'Mark resolved',
    CLOSED: 'Close ticket',
    CANCELLED: 'Cancel ticket',
  }[to];
}

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });

export function formatDate(value) {
  return value ? dateTime.format(new Date(value)) : '';
}

const relative = new Intl.RelativeTimeFormat('en', { numeric: 'auto' });
const UNITS = [['day', 86_400], ['hour', 3_600], ['minute', 60]];

/** "2 hours ago" for the last week, then the date. */
export function timeAgo(value, now = Date.now()) {
  const seconds = Math.round((now - new Date(value)) / 1000);
  if (seconds < 60) return 'just now';
  if (seconds >= 7 * 86_400) return formatDate(value);
  const [unit, size] = UNITS.find(([, length]) => seconds >= length);
  return relative.format(-Math.floor(seconds / size), unit);
}
