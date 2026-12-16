import useFetch from '../../hooks/useFetch';
import { myRequests } from '../../services/libraryService';
import { fmtDateTime } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function MyRequests() {
  const { data, loading, error, reload } = useFetch(myRequests);
  return (
    <>
      <PageHeader title="My borrowing requests" subtitle="Requests stay pending until a librarian approves or rejects them." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No requests yet"
          emptyText="Open a book in the catalogue and choose Request to borrow."
          columns={[
            { key: 'bookTitle', label: 'Book' },
            { key: 'requestedAt', label: 'Requested', render: (r) => fmtDateTime(r.requestedAt) },
            { key: 'status', label: 'Status', render: (r) => <Badge>{r.status}</Badge> },
            { key: 'note', label: 'Note', render: (r) => r.rejectionReason || (r.processedAt ? `Decided ${fmtDateTime(r.processedAt)}` : '') },
          ]}
        />
      )}
    </>
  );
}
