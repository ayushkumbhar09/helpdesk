import { describe, expect, it } from 'vitest';
import { actionLabel, formatDate } from './labels.js';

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
