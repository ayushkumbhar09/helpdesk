const PATHS = {
  tickets: 'M3 7h18v3.5a1.5 1.5 0 0 0 0 3V17H3v-3.5a1.5 1.5 0 0 0 0-3zM14 7v2m0 2v2m0 2v2',
  dashboard: 'M4 20V11m5.3 9V4m5.4 16v-6M20 20V8',
  admin: 'M4 7h9m4 0h3M4 17h3m4 0h9M15 4.5v5M9 14.5v5',
  signout: 'M10 4H5v16h5M14 8l4 4-4 4M18 12H9',
};

export default function Icon({ name }) {
  return (
    <svg className="icon" viewBox="0 0 24 24" aria-hidden="true">
      <path d={PATHS[name]} />
    </svg>
  );
}
