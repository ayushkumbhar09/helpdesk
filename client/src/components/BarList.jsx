import { Link } from 'react-router';

/** Bars that share one scale. Every value is written out, so the chart needs no axis. */
export default function BarList({ title, note, rows }) {
  const highest = Math.max(1, ...rows.map((row) => row.count));

  return (
    <section className="panel">
      <h2>{title}</h2>
      {note && <p className="hint">{note}</p>}
      {rows.length === 0 && <p className="empty">Nothing to show yet.</p>}
      <ul className="bars">
        {rows.map(({ label, count, to }) => {
          const content = (
            <>
              <span className="bar-label">{label}</span>
              <span className="bar-track">
                <span className="bar" style={{ width: `${(count / highest) * 100}%` }} />
              </span>
              <span className="bar-count">{count}</span>
            </>
          );
          return (
            <li key={label}>
              {to ? <Link to={to} title={`See these tickets: ${label}`}>{content}</Link> : <div>{content}</div>}
            </li>
          );
        })}
      </ul>
    </section>
  );
}
