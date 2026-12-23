import { describe, expect, it } from 'vitest';
import { actionLabel, formatDate, timeAgo } from './labels.js';

describe('actionLabel', () => {
  it('names a move by where the ticket is now', () => {
    expect(actionLabel('OPEN', 'IN_PROGRESS')).toBe('Start work');
    expect(actionLabel('WAITING_ON_USER', 'IN_PROGRESS')).toBe('Resume work');
    expect(actionLabel('RESOLVED', 'IN_PROGRESS')).toBe('Reopen');
  });

  it('names the other moves by their target', () => {
    expect(actionLabel('IN_PROGRESS', 'RESOLVED')).toBe('Mark resolved');
    expect(actionLabel('OPEN', 'CANCELLED')).toBe('Cancel ticket');
  });
});

describe('formatDate', () => {
  it('shows nothing when there is no date', () => {
    expect(formatDate(null)).toBe('');
  });
});

describe('timeAgo', () => {
  const now = Date.parse('2026-01-10T12:00:00Z');

  it('uses the largest unit that fits', () => {
    expect(timeAgo('2026-01-10T11:59:30Z', now)).toBe('just now');
    expect(timeAgo('2026-01-10T11:15:00Z', now)).toBe('45 minutes ago');
    expect(timeAgo('2026-01-10T09:30:00Z', now)).toBe('2 hours ago');
    expect(timeAgo('2026-01-09T11:00:00Z', now)).toBe('yesterday');
  });

  it('shows the date after a week', () => {
    expect(timeAgo('2026-01-01T09:00:00Z', now)).toBe(formatDate('2026-01-01T09:00:00Z'));
  });
});
