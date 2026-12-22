import { STATUS } from '../labels.js';

const JOURNEY = ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];

/** Shows how far a ticket has travelled. Waiting is a pause inside "In progress". */
export default function StatusTrack({ status }) {
  if (status === 'CANCELLED') {
    return <p className="track-cancelled">This ticket was cancelled.</p>;
  }
  const waiting = status === 'WAITING_ON_USER';
  const position = JOURNEY.indexOf(waiting ? 'IN_PROGRESS' : status);

  return (
    <ol className="track" aria-label="Progress">
      {JOURNEY.map((step, index) => {
        const state = index < position ? 'done' : index === position ? 'now' : 'next';
        return (
          <li key={step} className={`track-${state}`} aria-current={state === 'now' ? 'step' : undefined}>
            {waiting && step === 'IN_PROGRESS' ? STATUS.WAITING_ON_USER : STATUS[step]}
          </li>
        );
      })}
    </ol>
  );
}
