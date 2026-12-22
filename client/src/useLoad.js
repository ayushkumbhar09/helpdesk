import { useCallback, useEffect, useState } from 'react';

/** Loads data when the page opens and whenever one of the given values changes. */
export function useLoad(loader, values = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let current = true; // ignore an answer that arrives after a newer request
    setState((previous) => ({ ...previous, error: null, loading: true }));
    loader()
      .then((data) => current && setState({ data, error: null, loading: false }))
      .catch((error) => current && setState({ data: null, error, loading: false }));
    return () => {
      current = false;
    };
    // The caller lists what the loader depends on.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...values, version]);

  const reload = useCallback(() => setVersion((number) => number + 1), []);
  return { ...state, reload };
}
