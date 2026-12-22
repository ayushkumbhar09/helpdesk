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
