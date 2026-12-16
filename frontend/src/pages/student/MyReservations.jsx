import { Link } from 'react-router-dom';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { cancelReservation, myReservations } from '../../services/libraryService';
import { errorMessage } from '../../services/api';
import { fmtDateTime } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function MyReservations() {
  const toast = useToast();
  const { data, loading, error, reload } = useFetch(myReservations);

  const cancel = async (r) => {
    if (!window.confirm(`Cancel your reservation for "${r.bookTitle}"?`)) return;
    try {
      await cancelReservation(r.id);
      toast.success('Reservation cancelled.');
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="My reservations" subtitle="Reserved books are offered in the order they were reserved." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No reservations"
          emptyText="When every copy of a book is borrowed, you can reserve it from its page."
          columns={[
            { key: 'bookTitle', label: 'Book', render: (r) => <Link to={`/student/books/${r.bookId}`}>{r.bookTitle}</Link> },
            { key: 'reservedAt', label: 'Reserved', render: (r) => fmtDateTime(r.reservedAt) },
            { key: 'status', label: 'Status', render: (r) => <Badge>{r.status === 'READY' ? 'READY' : r.status}</Badge> },
            { key: 'hint', label: '', render: (r) => (r.status === 'READY' ? 'A copy is free. Request to borrow it now.' : '') },
            { key: 'actions', label: '', className: 'actions', render: (r) => (r.status === 'WAITING' || r.status === 'READY') && <button className="btn btn-sm btn-ghost" onClick={() => cancel(r)}>Cancel</button> },
          ]}
        />
      )}
    </>
  );
}
