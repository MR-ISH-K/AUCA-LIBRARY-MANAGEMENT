import useFetch from '../../hooks/useFetch';
import { myBorrowings, myFines } from '../../services/libraryService';
import { fmtDate, fmtDateTime, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import StatCard from '../../components/StatCard';

export default function MyFines() {
  const { data, loading, error, reload } = useFetch(async () => ({ fines: await myFines(), borrowings: await myBorrowings() }));
  const overdue = (data?.borrowings || []).filter((b) => b.overdue);
  const unpaid = (data?.fines || []).filter((f) => f.status === 'UNPAID').reduce((s, f) => s + f.amount, 0);

  return (
    <>
      <PageHeader title="My fines" subtitle="Fines are recorded when a book is returned after its due date. Pay at the library desk." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <div className="stack">
          <div className="stat-grid">
            <StatCard label="Unpaid fines" value={rwf(unpaid)} tone={unpaid ? 'bad' : 'ok'} />
          </div>
          {overdue.length > 0 && (
            <div className="alert alert-warn">
              {overdue.map((b) => (
                <div key={b.id}>"{b.bookTitle}" is {b.daysOverdue} days overdue (due {fmtDate(b.dueDate)}). Fine so far: {rwf(b.estimatedFine)}. It is recorded when you return the book.</div>
              ))}
            </div>
          )}
          <DataTable
            rows={data.fines}
            emptyTitle="No fines"
            emptyText="Return books on time and this page stays empty."
            columns={[
              { key: 'bookTitle', label: 'Book' },
              { key: 'daysOverdue', label: 'Days late' },
              { key: 'amount', label: 'Amount', render: (f) => rwf(f.amount) },
              { key: 'status', label: 'Status', render: (f) => <Badge>{f.status}</Badge> },
              { key: 'createdAt', label: 'Recorded', render: (f) => fmtDateTime(f.createdAt) },
              { key: 'paidAt', label: 'Paid', render: (f) => fmtDateTime(f.paidAt) },
            ]}
          />
        </div>
      )}
    </>
  );
}
