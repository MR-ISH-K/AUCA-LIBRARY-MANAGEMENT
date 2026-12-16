import { useState } from 'react';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { allFines, payFine } from '../../services/libraryService';
import { errorMessage } from '../../services/api';
import { fmtDateTime, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function FineManagement() {
  const toast = useToast();
  const [status, setStatus] = useState('UNPAID');
  const { data, loading, error, reload } = useFetch(() => allFines(status), [status]);
  const [busyId, setBusyId] = useState(null);

  const pay = async (f) => {
    if (!window.confirm(`Record a payment of ${rwf(f.amount)} from ${f.studentName}?`)) return;
    setBusyId(f.id);
    try {
      await payFine(f.id);
      toast.success('Payment recorded.');
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <>
      <PageHeader title="Fine management" subtitle="Record a payment when the student pays at the desk. Amounts are in RWF." />
      <div className="tabs" role="tablist">
        {[['UNPAID', 'Unpaid'], ['PAID', 'Paid'], ['', 'All']].map(([v, label]) => (
          <button key={v} role="tab" className={`tab${status === v ? ' active' : ''}`} onClick={() => setStatus(v)}>{label}</button>
        ))}
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No fines here"
          columns={[
            { key: 'studentName', label: 'Student', render: (f) => <>{f.studentName}<div className="muted" style={{ fontSize: '.82rem' }}>{f.studentNumber}</div></> },
            { key: 'bookTitle', label: 'Book' },
            { key: 'daysOverdue', label: 'Days late' },
            { key: 'amount', label: 'Amount', render: (f) => rwf(f.amount) },
            { key: 'status', label: 'Status', render: (f) => <Badge>{f.status}</Badge> },
            { key: 'paidAt', label: 'Paid on', render: (f) => fmtDateTime(f.paidAt) },
            { key: 'actions', label: '', className: 'actions', render: (f) => f.status === 'UNPAID' && <button className="btn btn-sm btn-ok" disabled={busyId === f.id} onClick={() => pay(f)}>Record payment</button> },
          ]}
        />
      )}
    </>
  );
}
