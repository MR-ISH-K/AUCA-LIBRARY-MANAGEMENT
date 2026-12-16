import { useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { createUser, listUsers, setActive } from '../../services/adminService';
import { errorMessage } from '../../services/api';
import { fmtDate } from '../../utils/format';
import Badge from '../../components/Badge';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import Modal from '../../components/Modal';
import PageHeader from '../../components/PageHeader';

const BLANK = { fullName: '', email: '', studentNumber: '', phone: '', password: '', role: 'LIBRARIAN' };

export default function ManageUsers() {
  const { user: me } = useAuth();
  const toast = useToast();
  const [role, setRole] = useState('');
  const [q, setQ] = useState('');
  const { data, loading, error, reload } = useFetch(() => listUsers(role), [role]);
  const [form, setForm] = useState(null);

  const rows = (data || []).filter((u) => `${u.fullName} ${u.email} ${u.studentNumber || ''}`.toLowerCase().includes(q.toLowerCase()));

  const create = async (e) => {
    e.preventDefault();
    try {
      await createUser(form);
      toast.success('Account created.');
      setForm(null);
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  const toggle = async (u) => {
    try {
      await setActive(u.id, !u.active);
      toast.success(u.active ? 'Account deactivated.' : 'Account activated.');
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  return (
    <>
      <PageHeader title="Manage users" subtitle="Create librarian and administrator accounts, or switch accounts off.">
        <button className="btn" onClick={() => setForm({ ...BLANK })}>Create account</button>
      </PageHeader>
      <div className="toolbar">
        <input placeholder="Search name, email or student ID" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search users" />
        <select value={role} onChange={(e) => setRole(e.target.value)} aria-label="Filter by role">
          <option value="">All roles</option>
          <option value="STUDENT">Students</option>
          <option value="LIBRARIAN">Librarians</option>
          <option value="ADMIN">Administrators</option>
        </select>
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={rows}
          emptyTitle="No users found"
          columns={[
            { key: 'fullName', label: 'Name', render: (u) => <>{u.fullName}<div className="muted" style={{ fontSize: '.82rem' }}>{u.email}</div></> },
            { key: 'studentNumber', label: 'Student ID', render: (u) => u.studentNumber || '-' },
            { key: 'role', label: 'Role', render: (u) => <Badge>{u.role}</Badge> },
            { key: 'createdAt', label: 'Joined', render: (u) => fmtDate(u.createdAt) },
            { key: 'active', label: 'Status', render: (u) => <Badge tone={u.active ? 'ok' : 'gray'}>{u.active ? 'Active' : 'Deactivated'}</Badge> },
            { key: 'actions', label: '', className: 'actions', render: (u) => u.id !== me.id && (
              <button className={`btn btn-sm ${u.active ? 'btn-ghost' : 'btn-ok'}`} onClick={() => toggle(u)}>{u.active ? 'Deactivate' : 'Activate'}</button>
            ) },
          ]}
        />
      )}
      {form && (
        <Modal title="Create an account" onClose={() => setForm(null)}>
          <form onSubmit={create}>
            <Field label="Full name" id="n"><input id="n" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></Field>
            <Field label="Email" id="e"><input id="e" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></Field>
            <div className="form-grid">
              <Field label="Role" id="r">
                <select id="r" value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
                  <option value="LIBRARIAN">Librarian</option>
                  <option value="ADMIN">Administrator</option>
                  <option value="STUDENT">Student</option>
                </select>
              </Field>
              <Field label="Phone" id="p"><input id="p" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></Field>
            </div>
            {form.role === 'STUDENT' && <Field label="Student ID" id="s"><input id="s" value={form.studentNumber} onChange={(e) => setForm({ ...form, studentNumber: e.target.value })} /></Field>}
            <Field label="Temporary password" id="pw" hint="At least 8 characters. Ask the person to change it after logging in.">
              <input id="pw" type="text" minLength={8} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
            </Field>
            <button className="btn">Create account</button>
          </form>
        </Modal>
      )}
    </>
  );
}
