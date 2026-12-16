import useFetch from '../../hooks/useFetch';
import { allReservations } from '../../services/libraryService';
import { fmtDateTime } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function ReservationManagement() {
  const { data, loading, error, reload } = useFetch(allReservations);
  return (
    <>
      <PageHeader title="Reservations" subtitle="Students waiting for books. The oldest reservation is offered first when a copy returns." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No reservations"
          columns={[
            { key: 'studentName', label: 'Student' },
            { key: 'bookTitle', label: 'Book' },
            { key: 'bookAvailableCopies', label: 'Copies free now' },
            { key: 'reservedAt', label: 'Reserved', render: (r) => fmtDateTime(r.reservedAt) },
            { key: 'status', label: 'Status', render: (r) => <Badge>{r.status}</Badge> },
          ]}
        />
      )}
    </>
  );
}
