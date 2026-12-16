import useFetch from '../../hooks/useFetch';
import { myBorrowings } from '../../services/libraryService';
import { fmtDate, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function BorrowingHistory() {
  const { data, loading, error, reload } = useFetch(myBorrowings);
  return (
    <>
      <PageHeader title="Borrowing history" subtitle="Every book you have borrowed, past and present." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No borrowing history yet"
          columns={[
            { key: 'bookTitle', label: 'Book' },
            { key: 'borrowDate', label: 'Borrowed', render: (b) => fmtDate(b.borrowDate) },
            { key: 'dueDate', label: 'Due', render: (b) => fmtDate(b.dueDate) },
            { key: 'returnDate', label: 'Returned', render: (b) => fmtDate(b.returnDate) },
            { key: 'status', label: 'Status', render: (b) => <Badge>{b.status}</Badge> },
            { key: 'fine', label: 'Fine', render: (b) => (b.fineAmount ? `${rwf(b.fineAmount)} (${b.fineStatus.toLowerCase()})` : '-') },
          ]}
        />
      )}
    </>
  );
}
