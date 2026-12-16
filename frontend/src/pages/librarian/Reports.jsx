import { useState } from 'react';
import useFetch from '../../hooks/useFetch';
import { borrowingReport, getStats, inventoryReport, overdueReport } from '../../services/adminService';
import { fmtDate, rwf } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import StatCard from '../../components/StatCard';

const TABS = [['stats', 'Overview'], ['borrowing', 'Borrowing'], ['overdue', 'Overdue'], ['inventory', 'Inventory']];

export default function Reports() {
  const [tab, setTab] = useState('stats');
  return (
    <>
      <PageHeader title="Library reports" subtitle="Figures come straight from the library database.">
        <button className="btn btn-ghost" onClick={() => window.print()}>Print this report</button>
      </PageHeader>
      <div className="tabs" role="tablist">
        {TABS.map(([v, label]) => <button key={v} role="tab" className={`tab${tab === v ? ' active' : ''}`} onClick={() => setTab(v)}>{label}</button>)}
      </div>
      {tab === 'stats' && <StatsTab />}
      {tab === 'borrowing' && <BorrowingTab />}
      {tab === 'overdue' && <OverdueTab />}
      {tab === 'inventory' && <InventoryTab />}
    </>
  );
}

export function StatsGrid({ s }) {
  return (
    <div className="stat-grid">
      <StatCard label="Registered students" value={s.totalStudents} />
      <StatCard label="Registered librarians" value={s.totalLibrarians} />
      <StatCard label="Books in catalogue" value={s.totalBooks} />
      <StatCard label="Physical copies" value={s.totalCopies} />
      <StatCard label="Copies available" value={s.availableCopies} tone="ok" />
      <StatCard label="Currently borrowed" value={s.currentlyBorrowed} />
      <StatCard label="Pending requests" value={s.pendingRequests} tone={s.pendingRequests ? 'warn' : ''} />
      <StatCard label="Overdue books" value={s.overdueBooks} tone={s.overdueBooks ? 'bad' : ''} />
      <StatCard label="Outstanding fines" value={rwf(s.outstandingFines)} tone={s.outstandingFines ? 'bad' : 'ok'} />
      <StatCard label="Total reservations" value={s.totalReservations} />
    </div>
  );
}

function StatsTab() {
  const { data, loading, error, reload } = useFetch(getStats);
  if (loading) return <Loader />;
  if (error) return <ErrorNote message={error} onRetry={reload} />;
  return <StatsGrid s={data} />;
}

function BorrowingTab() {
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const { data, loading, error, reload } = useFetch(() => borrowingReport(from, to), [from, to]);
  return (
    <>
      <div className="toolbar">
        <label>From <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
        <label>To <input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
        {(from || to) && <button className="btn btn-ghost btn-sm" onClick={() => { setFrom(''); setTo(''); }}>Clear dates</button>}
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : data && (
        <>
          <div className="stat-grid">
            <StatCard label="Loans in this period" value={data.totalBorrowings} />
            <StatCard label="Still borrowed" value={data.stillActive} />
            <StatCard label="Returned" value={data.returned} tone="ok" />
          </div>
          <DataTable
            rows={data.items}
            emptyTitle="No loans in this period"
            columns={[
              { key: 'studentName', label: 'Student' },
              { key: 'bookTitle', label: 'Book' },
              { key: 'borrowDate', label: 'Borrowed', render: (b) => fmtDate(b.borrowDate) },
              { key: 'dueDate', label: 'Due', render: (b) => fmtDate(b.dueDate) },
              { key: 'returnDate', label: 'Returned', render: (b) => fmtDate(b.returnDate) },
              { key: 'status', label: 'Status', render: (b) => <Badge>{b.status}</Badge> },
            ]}
          />
        </>
      )}
    </>
  );
}

function OverdueTab() {
  const { data, loading, error, reload } = useFetch(overdueReport);
  if (loading) return <Loader />;
  if (error) return <ErrorNote message={error} onRetry={reload} />;
  return (
    <>
      <div className="stat-grid">
        <StatCard label="Overdue loans" value={data.totalOverdue} tone={data.totalOverdue ? 'bad' : 'ok'} />
        <StatCard label="Fines accruing" value={rwf(data.totalEstimatedFines)} />
      </div>
      <DataTable
        rows={data.items}
        emptyTitle="Nothing is overdue"
        columns={[
          { key: 'studentName', label: 'Student' },
          { key: 'bookTitle', label: 'Book' },
          { key: 'dueDate', label: 'Was due', render: (b) => fmtDate(b.dueDate) },
          { key: 'daysOverdue', label: 'Days late' },
          { key: 'estimatedFine', label: 'Fine so far', render: (b) => rwf(b.estimatedFine) },
        ]}
      />
    </>
  );
}

function InventoryTab() {
  const { data, loading, error, reload } = useFetch(inventoryReport);
  if (loading) return <Loader />;
  if (error) return <ErrorNote message={error} onRetry={reload} />;
  return (
    <>
      <div className="stat-grid">
        <StatCard label="Titles" value={data.totalTitles} />
        <StatCard label="Total copies" value={data.totalCopies} />
        <StatCard label="Available" value={data.availableCopies} tone="ok" />
        <StatCard label="Borrowed" value={data.borrowedCopies} />
      </div>
      <DataTable
        rows={data.items}
        emptyTitle="The catalogue is empty"
        columns={[
          { key: 'title', label: 'Title' },
          { key: 'author', label: 'Author' },
          { key: 'isbn', label: 'ISBN' },
          { key: 'categoryName', label: 'Category' },
          { key: 'totalCopies', label: 'Total' },
          { key: 'availableCopies', label: 'Available' },
        ]}
      />
    </>
  );
}
