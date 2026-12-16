import { useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import { changePassword, updateProfile } from '../../services/authService';
import { errorMessage } from '../../services/api';
import { titleCase } from '../../utils/format';
import Field from '../../components/Field';
import PageHeader from '../../components/PageHeader';

export default function Profile() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({ fullName: user.fullName, phone: user.phone || '' });
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '' });

  const saveProfile = async (e) => {
    e.preventDefault();
    try {
      setUser(await updateProfile(form));
      toast.success('Profile updated.');
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  const savePassword = async (e) => {
    e.preventDefault();
    try {
      await changePassword(pw);
      setPw({ currentPassword: '', newPassword: '' });
      toast.success('Password changed.');
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  return (
    <>
      <PageHeader title="My profile" subtitle={`${titleCase(user.role)} account`} />
      <div className="card">
        <h2>Your details</h2>
        <form onSubmit={saveProfile}>
          <div className="form-grid">
            <Field label="Full name" id="fullName"><input id="fullName" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></Field>
            <Field label="Phone" id="phone"><input id="phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></Field>
            <Field label="Email" hint="Your email cannot be changed here."><input value={user.email} disabled /></Field>
            {user.studentNumber && <Field label="Student ID"><input value={user.studentNumber} disabled /></Field>}
          </div>
          <button className="btn">Save changes</button>
        </form>
      </div>
      <div className="card">
        <h2>Change password</h2>
        <form onSubmit={savePassword}>
          <div className="form-grid">
            <Field label="Current password" id="cur"><input id="cur" type="password" required autoComplete="current-password" value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} /></Field>
            <Field label="New password" id="new" hint="At least 8 characters"><input id="new" type="password" minLength={8} required autoComplete="new-password" value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} /></Field>
          </div>
          <button className="btn">Change password</button>
        </form>
      </div>
    </>
  );
}
