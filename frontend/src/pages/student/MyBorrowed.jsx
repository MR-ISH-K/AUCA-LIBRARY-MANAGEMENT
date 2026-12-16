import useFetch from '../../hooks/useFetch';
import { myBorrowings } from '../../services/libraryService';
import { fmtDate, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function MyBorrowed() {
  const { data, loading, error, reload } = useFetch(myBorrowings);
  const active = (data || []).filter((b) => b.status === 'ACTIVE');
  return (
    <>
      <PageHeader title="Borrowed books" subtitle="Books you currently have, with their expected return dates." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={active}
          emptyTitle="No books borrowed right now"
          columns={[
            { key: 'bookTitle', label: 'Book' },
            { key: 'borrowDate', label: 'Borrowed', render: (b) => fmtDate(b.borrowDate) },
            { key: 'dueDate', label: 'Return by', render: (b) => fmtDate(b.dueDate) },
            { key: 'state', label: 'State', render: (b) => b.overdue ? <Badge tone="bad">{b.daysOverdue} days overdue</Badge> : <Badge tone="ok">On time</Badge> },
            { key: 'fine', label: 'Fine so far', render: (b) => (b.overdue ? rwf(b.estimatedFine) : '-') },
          ]}
        />
      )}
    </>
  );
}
