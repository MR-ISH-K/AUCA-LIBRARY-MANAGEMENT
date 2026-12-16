import useFetch from '../../hooks/useFetch';
import { markAllRead, markRead, notifications } from '../../services/libraryService';
import { fmtDateTime } from '../../utils/format';
import EmptyState from '../../components/EmptyState';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function Notifications() {
  const { data, loading, error, reload } = useFetch(notifications);

  const read = async (n) => {
    if (n.seen) return;
    await markRead(n.id);
    reload();
  };

  return (
    <>
      <PageHeader title="Notifications" subtitle="Updates about your requests, reservations and fines.">
        {data?.some((n) => !n.seen) && (
          <button className="btn btn-ghost" onClick={async () => { await markAllRead(); reload(); }}>Mark all as read</button>
        )}
      </PageHeader>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : data?.length === 0 ? (
        <EmptyState title="No notifications" text="When a request is decided or a reserved book is free, you will see it here." />
      ) : (
        <div className="card">
          {(data || []).map((n) => (
            <div key={n.id} className={`notif${n.seen ? '' : ' unread'}`}>
              <span className={`dot${n.seen ? ' read' : ''}`} />
              <div style={{ flex: 1 }}>
                {n.message}
                <time>{fmtDateTime(n.createdAt)}</time>
              </div>
              {!n.seen && <button className="btn btn-sm btn-ghost" onClick={() => read(n)}>Mark as read</button>}
            </div>
          ))}
        </div>
      )}
    </>
  );
}
