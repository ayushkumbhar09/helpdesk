import { NavLink } from 'react-router';
import { useAuth } from '../auth.jsx';
import { ROLE } from '../labels.js';

export default function Layout({ children }) {
  const { user, isStaff, isAdmin, signOut } = useAuth();

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/tickets" className="brand">Helpdesk</NavLink>
          <nav aria-label="Main">
            <NavLink to="/tickets">Tickets</NavLink>
            {isStaff && <NavLink to="/dashboard">Dashboard</NavLink>}
            {isAdmin && <NavLink to="/admin">Admin</NavLink>}
          </nav>
          <div className="account">
            <span>{user.fullName} ({ROLE[user.role]})</span>
            <button type="button" className="link-light" onClick={signOut}>Sign out</button>
          </div>
        </div>
      </header>
      <main>{children}</main>
    </>
  );
}
