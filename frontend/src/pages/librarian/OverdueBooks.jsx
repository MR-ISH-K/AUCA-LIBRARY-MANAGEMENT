import useFetch from '../../hooks/useFetch';
import { overdueBorrowings } from '../../services/libraryService';
import { fmtDate, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function OverdueBooks() {
  const { data, loading, error, reload } = useFetch(overdueBorrowings);
  return (
    <>
      <PageHeader title="Overdue books" subtitle="Loans that are past their due date. Fines are recorded when the book comes back." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="Nothing is overdue"
          columns={[
            { key: 'studentName', label: 'Student', render: (b) => <>{b.studentName}<div className="muted" style={{ fontSize: '.82rem' }}>{b.studentNumber}</div></> },
            { key: 'bookTitle', label: 'Book' },
            { key: 'dueDate', label: 'Was due', render: (b) => fmtDate(b.dueDate) },
            { key: 'daysOverdue', label: 'Days late', render: (b) => <Badge tone="bad">{b.daysOverdue}</Badge> },
            { key: 'estimatedFine', label: 'Fine so far', render: (b) => rwf(b.estimatedFine) },
          ]}
        />
      )}
    </>
  );
}
