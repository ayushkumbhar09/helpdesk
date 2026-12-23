function initials(name) {
  const words = name.trim().split(/\s+/);
  const last = words.length > 1 ? words.at(-1)[0] : '';
  return (words[0][0] + last).toUpperCase();
}

export function Avatar({ name }) {
  return <span className="avatar" aria-hidden="true">{initials(name)}</span>;
}

export function Person({ person }) {
  if (!person) return <span className="muted">Nobody yet</span>;
  return <span className="person"><Avatar name={person.fullName} />{person.fullName}</span>;
}
