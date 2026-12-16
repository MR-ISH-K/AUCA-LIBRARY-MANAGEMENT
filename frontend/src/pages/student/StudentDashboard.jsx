import { Link } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import useFetch from '../../hooks/useFetch';
import { myBorrowings, myFines, myRequests, notifications } from '../../services/libraryService';
import { fmtDate, fmtDateTime, rwf } from '../../utils/format';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import StatCard from '../../components/StatCard';

export default function StudentDashboard() {
  const { user } = useAuth();
  const { data, loading, error, reload } = useFetch(async () => {
    const [borrowings, requests, fines, notes] = await Promise.all([myBorrowings(), myRequests(), myFines(), notifications()]);
    return { borrowings, requests, fines, notes };
  });

  if (loading) return <Loader />;
  if (error) return <ErrorNote message={error} onRetry={reload} />;

  const active = data.borrowings.filter((b) => b.status === 'ACTIVE');
  const overdue = active.filter((b) => b.overdue);
  const pending = data.requests.filter((r) => r.status === 'PENDING').length;
  const unpaid = data.fines.filter((f) => f.status === 'UNPAID').reduce((s, f) => s + f.amount, 0);
  const accruing = overdue.reduce((s, b) => s + b.estimatedFine, 0);
  const unread = data.notes.filter((n) => !n.seen);

  return (
    <>
      <PageHeader title={`Welcome, ${user.fullName.split(' ')[0]}`} subtitle="Here is where your library account stands today.">
        <Link to="/student/books" className="btn">Browse books</Link>
      </PageHeader>

      {overdue.length > 0 && (
        <div className="alert alert-bad" role="alert">
          You have {overdue.length} overdue book{overdue.length > 1 ? 's' : ''}. Return {overdue.length > 1 ? 'them' : 'it'} soon: the fine so far is {rwf(accruing)}.
        </div>
      )}

      <div className="stat-grid">
        <StatCard label="Books borrowed now" value={active.length} />
        <StatCard label="Overdue" value={overdue.length} tone={overdue.length ? 'bad' : ''} />
        <StatCard label="Pending requests" value={pending} tone={pending ? 'warn' : ''} />
        <StatCard label="Unpaid fines" value={rwf(unpaid)} tone={unpaid ? 'bad' : 'ok'} />
      </div>

      <div className="card">
        <h2>Due soon</h2>
        {active.length === 0 ? <p className="muted">You have no books out. <Link to="/student/books">Find something to read.</Link></p> : (
          <div className="table-wrap" style={{ border: 'none' }}>
            <table>
              <thead><tr><th>Book</th><th>Due</th></tr></thead>
              <tbody>
                {[...active].sort((a, b) => a.dueDate.localeCompare(b.dueDate)).slice(0, 5).map((b) => (
                  <tr key={b.id}><td>{b.bookTitle}</td><td>{fmtDate(b.dueDate)} {b.overdue && <span className="badge badge-bad">{b.daysOverdue} days late</span>}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <h2>Notifications {unread.length > 0 && <span className="count-pill">{unread.length} new</span>}</h2>
        {data.notes.length === 0 ? <p className="muted">Nothing yet.</p> : data.notes.slice(0, 4).map((n) => (
          <div key={n.id} className={`notif${n.seen ? '' : ' unread'}`}>
            <span className={`dot${n.seen ? ' read' : ''}`} />
            <div>{n.message}<time>{fmtDateTime(n.createdAt)}</time></div>
          </div>
        ))}
        <p style={{ marginTop: '.75rem', marginBottom: 0 }}><Link to="/student/notifications">All notifications</Link></p>
      </div>
    </>
  );
}
