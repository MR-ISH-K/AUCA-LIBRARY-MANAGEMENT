import { useState } from 'react';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { allRequests, approveRequest, rejectRequest } from '../../services/libraryService';
import { errorMessage } from '../../services/api';
import { fmtDate, fmtDateTime } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import Modal from '../../components/Modal';
import PageHeader from '../../components/PageHeader';

export default function BorrowingRequests() {
  const toast = useToast();
  const [status, setStatus] = useState('PENDING');
  const { data, loading, error, reload } = useFetch(() => allRequests(status), [status]);
  const [rejecting, setRejecting] = useState(null);
  const [reason, setReason] = useState('');
  const [busyId, setBusyId] = useState(null);

  const approve = async (r) => {
    setBusyId(r.id);
    try {
      const loan = await approveRequest(r.id);
      toast.success(`Approved. Due date: ${fmtDate(loan.dueDate)}.`);
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusyId(null);
    }
  };

  const reject = async (e) => {
    e.preventDefault();
    try {
      await rejectRequest(rejecting.id, reason);
      toast.success('Request rejected.');
      setRejecting(null);
      setReason('');
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  return (
    <>
      <PageHeader title="Borrowing requests" subtitle="Approving a request starts the loan and sets the due date." />
      <div className="tabs" role="tablist">
        {[['PENDING', 'Pending'], ['APPROVED', 'Approved'], ['REJECTED', 'Rejected'], ['', 'All']].map(([v, label]) => (
          <button key={v} role="tab" className={`tab${status === v ? ' active' : ''}`} onClick={() => setStatus(v)}>{label}</button>
        ))}
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No requests here"
          columns={[
            { key: 'studentName', label: 'Student', render: (r) => <>{r.studentName}<div className="muted" style={{ fontSize: '.82rem' }}>{r.studentNumber}</div></> },
            { key: 'bookTitle', label: 'Book', render: (r) => <>{r.bookTitle}<div className="muted" style={{ fontSize: '.82rem' }}>{r.bookAvailableCopies} copies available</div></> },
            { key: 'requestedAt', label: 'Requested', render: (r) => fmtDateTime(r.requestedAt) },
            { key: 'status', label: 'Status', render: (r) => <Badge>{r.status}</Badge> },
            { key: 'actions', label: '', className: 'actions', render: (r) => r.status === 'PENDING' && (
              <div className="btn-row" style={{ justifyContent: 'flex-end' }}>
                <button className="btn btn-sm btn-ok" disabled={busyId === r.id} onClick={() => approve(r)}>Approve</button>
                <button className="btn btn-sm btn-ghost" onClick={() => setRejecting(r)}>Reject</button>
              </div>
            ) },
          ]}
        />
      )}
      {rejecting && (
        <Modal title="Reject request" onClose={() => setRejecting(null)}>
          <p className="muted">{rejecting.studentName} asked for "{rejecting.bookTitle}". The student sees your reason.</p>
          <form onSubmit={reject}>
            <Field label="Reason (optional)" id="reason"><textarea id="reason" value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} /></Field>
            <button className="btn btn-danger">Reject request</button>
          </form>
        </Modal>
      )}
    </>
  );
}
