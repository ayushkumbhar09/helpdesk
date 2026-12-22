import { Navigate, Route, Routes } from 'react-router';
import { useAuth } from './auth.jsx';
import Layout from './components/Layout.jsx';
import Admin from './pages/Admin.jsx';
import Dashboard from './pages/Dashboard.jsx';
import NewTicket from './pages/NewTicket.jsx';
import SignIn from './pages/SignIn.jsx';
import TicketDetail from './pages/TicketDetail.jsx';
import Tickets from './pages/Tickets.jsx';

export default function App() {
  const { user, checking, isStaff, isAdmin } = useAuth();

  if (checking) return <p className="page-message">Loading your account…</p>;
  if (!user) return <SignIn />;

  // Hiding a page here is a convenience. The server enforces every rule again.
  return (
    <Layout>
      <Routes>
        <Route path="/" element={<Navigate to="/tickets" replace />} />
        <Route path="/tickets" element={<Tickets />} />
        <Route path="/tickets/new" element={<NewTicket />} />
        <Route path="/tickets/:id" element={<TicketDetail />} />
        {isStaff && <Route path="/dashboard" element={<Dashboard />} />}
        {isAdmin && <Route path="/admin" element={<Admin />} />}
        <Route path="*" element={<Navigate to="/tickets" replace />} />
      </Routes>
    </Layout>
  );
}
