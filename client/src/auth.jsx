import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, setSessionExpiredHandler, tokenStore } from './api.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(() => Boolean(tokenStore.get()));

  const signOut = useCallback(() => {
    tokenStore.clear();
    setUser(null);
  }, []);

  useEffect(() => {
    setSessionExpiredHandler(signOut);
  }, [signOut]);

  // After a page refresh the token is still there, so load the user again.
  useEffect(() => {
    if (!tokenStore.get()) return;
    api.me().then(setUser).catch(signOut).finally(() => setChecking(false));
  }, [signOut]);

  const signIn = useCallback(async (credentials) => {
    const { accessToken } = await api.login(credentials);
    tokenStore.set(accessToken);
    setUser(await api.me());
  }, []);

  const value = useMemo(
    () => ({
      user,
      checking,
      signIn,
      signOut,
      isStaff: user?.role === 'AGENT' || user?.role === 'ADMIN',
      isAdmin: user?.role === 'ADMIN',
    }),
    [user, checking, signIn, signOut],
  );

  return <AuthContext value={value}>{children}</AuthContext>;
}

export function useAuth() {
  return useContext(AuthContext);
}
