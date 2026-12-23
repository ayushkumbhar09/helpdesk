import { NavLink } from 'react-router';
import { useAuth } from '../auth.jsx';
import { ROLE } from '../labels.js';
import Icon from './Icon.jsx';
import { Avatar } from './Person.jsx';

export default function Layout({ children }) {
  const { user, isStaff, isAdmin, signOut } = useAuth();

  return (
    <div className="shell">
      <header className="side">
        <p className="brand">Helpdesk</p>
        <nav aria-label="Main">
          <NavLink to="/tickets"><Icon name="tickets" />Tickets</NavLink>
          {isStaff && <NavLink to="/dashboard"><Icon name="dashboard" />Dashboard</NavLink>}
          {isAdmin && <NavLink to="/admin"><Icon name="admin" />Admin</NavLink>}
        </nav>
        <div className="account">
          <Avatar name={user.fullName} />
          <p>
            <strong>{user.fullName}</strong>
            <span>{ROLE[user.role]}</span>
          </p>
          <button type="button" onClick={signOut}><Icon name="signout" /><span>Sign out</span></button>
        </div>
      </header>
      <main>{children}</main>
    </div>
  );
}
