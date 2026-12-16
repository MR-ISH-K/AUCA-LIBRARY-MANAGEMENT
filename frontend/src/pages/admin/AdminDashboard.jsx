import { Link } from 'react-router-dom';
import useFetch from '../../hooks/useFetch';
import { getSettings, getStats } from '../../services/adminService';
import { rwf } from '../../utils/format';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import { StatsGrid } from '../librarian/Reports';

export default function AdminDashboard() {
  const { data, loading, error, reload } = useFetch(async () => ({ stats: await getStats(), settings: await getSettings() }));
  return (
    <>
      <PageHeader title="Administration" subtitle="The whole library at a glance." />
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : data && (
        <>
          <StatsGrid s={data.stats} />
          <div className="card">
            <h2>Current rules</h2>
            <p>Books are lent for <strong>{data.settings.loanDays} days</strong>. Late returns cost <strong>{rwf(data.settings.finePerDay)}</strong> per day.</p>
            <div className="btn-row">
              <Link className="btn" to="/admin/statistics">Change rules</Link>
              <Link className="btn btn-ghost" to="/admin/users">Manage users</Link>
            </div>
          </div>
        </>
      )}
    </>
  );
}
