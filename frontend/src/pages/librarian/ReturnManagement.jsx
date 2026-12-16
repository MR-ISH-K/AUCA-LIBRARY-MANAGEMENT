import { useState } from 'react';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { allBorrowings, returnBorrowing } from '../../services/libraryService';
import { errorMessage } from '../../services/api';
import { fmtDate, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import Modal from '../../components/Modal';
import PageHeader from '../../components/PageHeader';

export default function ReturnManagement() {
  const toast = useToast();
  const { data, loading, error, reload } = useFetch(() => allBorrowings('ACTIVE'));
  const [q, setQ] = useState('');
  const [target, setTarget] = useState(null);
  const [date, setDate] = useState('');
  const [busy, setBusy] = useState(false);
  const today = new Date().toISOString().slice(0, 10);

  const rows = (data || []).filter((b) => `${b.studentName} ${b.studentNumber || ''} ${b.bookTitle}`.toLowerCase().includes(q.toLowerCase()));

  const confirm = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const result = await returnBorrowing(target.id, date || null);
      toast.success(result.fineAmount ? `Return recorded. Fine: ${rwf(result.fineAmount)}.` : 'Return recorded. No fine.');
      setTarget(null);
      setDate('');
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="Return management" subtitle="Select the loan the student is returning." />
      <div className="toolbar">
        <input placeholder="Search by student or book" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search loans" />
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={rows}
          emptyTitle="No active loans"
          columns={[
            { key: 'studentName', label: 'Student', render: (b) => <>{b.studentName}<div className="muted" style={{ fontSize: '.82rem' }}>{b.studentNumber}</div></> },
            { key: 'bookTitle', label: 'Book' },
            { key: 'borrowDate', label: 'Borrowed', render: (b) => fmtDate(b.borrowDate) },
            { key: 'dueDate', label: 'Due', render: (b) => fmtDate(b.dueDate) },
            { key: 'state', label: 'State', render: (b) => (b.overdue ? <Badge tone="bad">{b.daysOverdue} days late</Badge> : <Badge tone="ok">On time</Badge>) },
            { key: 'actions', label: '', className: 'actions', render: (b) => <button className="btn btn-sm" onClick={() => setTarget(b)}>Record return</button> },
          ]}
        />
      )}
      {target && (
        <Modal title="Record return" onClose={() => setTarget(null)}>
          <p>"{target.bookTitle}" borrowed by {target.studentName}. Due {fmtDate(target.dueDate)}.</p>
          {target.overdue && <div className="alert alert-warn">This loan is {target.daysOverdue} days late. A fine of about {rwf(target.estimatedFine)} will be recorded.</div>}
          <form onSubmit={confirm}>
            <Field label="Return date" id="rdate" hint="Leave empty to use today.">
              <input id="rdate" type="date" max={today} min={target.borrowDate} value={date} onChange={(e) => setDate(e.target.value)} />
            </Field>
            <button className="btn btn-ok" disabled={busy}>{busy ? 'Saving...' : 'Confirm return'}</button>
          </form>
        </Modal>
      )}
    </>
  );
}
