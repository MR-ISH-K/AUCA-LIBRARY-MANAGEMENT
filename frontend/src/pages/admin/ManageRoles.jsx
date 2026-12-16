import { useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { changeRole, listUsers } from '../../services/adminService';
import { errorMessage } from '../../services/api';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function ManageRoles() {
  const { user: me } = useAuth();
  const toast = useToast();
  const [q, setQ] = useState('');
  const { data, loading, error, reload } = useFetch(() => listUsers(''));

  const rows = (data || []).filter((u) => `${u.fullName} ${u.email}`.toLowerCase().includes(q.toLowerCase()));

  const change = async (u, role) => {
    if (role === u.role) return;
    if (!window.confirm(`Change ${u.fullName} from ${u.role.toLowerCase()} to ${role.toLowerCase()}?`)) return;
    try {
      await changeRole(u.id, role);
      toast.success('Role changed.');
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="Manage roles" subtitle="Decide who is a student, librarian or administrator. You cannot change your own role." />
      <div className="toolbar">
        <input placeholder="Search name or email" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search users" />
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={rows}
          columns={[
            { key: 'fullName', label: 'Name', render: (u) => <>{u.fullName}<div className="muted" style={{ fontSize: '.82rem' }}>{u.email}</div></> },
            { key: 'role', label: 'Current role', render: (u) => <Badge>{u.role}</Badge> },
            { key: 'change', label: 'Change to', render: (u) => u.id === me.id ? <span className="muted">This is you</span> : (
              <select value={u.role} onChange={(e) => change(u, e.target.value)} aria-label={`Role for ${u.fullName}`} style={{ maxWidth: 180 }}>
                <option value="STUDENT">Student</option>
                <option value="LIBRARIAN">Librarian</option>
                <option value="ADMIN">Administrator</option>
              </select>
            ) },
          ]}
        />
      )}
    </>
  );
}
