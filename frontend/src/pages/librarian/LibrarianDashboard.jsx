import { Link } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import useFetch from '../../hooks/useFetch';
import { getStats } from '../../services/adminService';
import { rwf } from '../../utils/format';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import StatCard from '../../components/StatCard';

export default function LibrarianDashboard() {
  const { user } = useAuth();
  const { data: s, loading, error, reload } = useFetch(getStats);

  return (
    <>
      <PageHeader title={`Good to see you, ${user.fullName.split(' ')[0]}`} subtitle="What needs attention at the desk today." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : s && (
        <>
          <div className="stat-grid">
            <StatCard label="Pending requests" value={s.pendingRequests} tone={s.pendingRequests ? 'warn' : ''} />
            <StatCard label="Overdue books" value={s.overdueBooks} tone={s.overdueBooks ? 'bad' : ''} />
            <StatCard label="Currently borrowed" value={s.currentlyBorrowed} />
            <StatCard label="Outstanding fines" value={rwf(s.outstandingFines)} tone={s.outstandingFines ? 'bad' : 'ok'} />
            <StatCard label="Copies available" value={`${s.availableCopies} / ${s.totalCopies}`} />
          </div>
          <div className="card">
            <h2>Quick actions</h2>
            <div className="btn-row">
              <Link className="btn" to="/librarian/requests">Review requests</Link>
              <Link className="btn btn-ghost" to="/librarian/returns">Record a return</Link>
              <Link className="btn btn-ghost" to="/librarian/books/new">Add a book</Link>
              <Link className="btn btn-ghost" to="/librarian/fines">Fine payments</Link>
            </div>
          </div>
        </>
      )}
    </>
  );
}
