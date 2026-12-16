import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { register } from '../../services/authService';
import { errorMessage } from '../../services/api';
import Field from '../../components/Field';

export default function Register() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', studentNumber: '', phone: '', password: '', confirm: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    if (form.password !== form.confirm) return setError('The two passwords do not match.');
    setBusy(true);
    setError('');
    try {
      const { confirm, ...data } = form;
      await register(data);
      navigate('/login?registered=1');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap container">
      <div className="card">
        <h1>Create a student account</h1>
        <p className="muted">Librarian and administrator accounts are created by the library administrator.</p>
        {error && <div className="alert alert-bad" role="alert">{error}</div>}
        <form onSubmit={submit}>
          <Field label="Full name" id="fullName"><input id="fullName" required value={form.fullName} onChange={set('fullName')} /></Field>
          <Field label="Email" id="email"><input id="email" type="email" required value={form.email} onChange={set('email')} /></Field>
          <div className="form-grid">
            <Field label="Student ID" id="studentNumber"><input id="studentNumber" value={form.studentNumber} onChange={set('studentNumber')} /></Field>
            <Field label="Phone" id="phone"><input id="phone" value={form.phone} onChange={set('phone')} /></Field>
          </div>
          <Field label="Password" id="password" hint="At least 8 characters">
            <input id="password" type="password" minLength={8} required autoComplete="new-password" value={form.password} onChange={set('password')} />
          </Field>
          <Field label="Confirm password" id="confirm">
            <input id="confirm" type="password" required autoComplete="new-password" value={form.confirm} onChange={set('confirm')} />
          </Field>
          <button className="btn" style={{ width: '100%' }} disabled={busy}>{busy ? 'Creating...' : 'Create account'}</button>
        </form>
        <p style={{ marginTop: '1rem', marginBottom: 0 }} className="muted">
          Already registered? <Link to="/login">Log in</Link>
        </p>
      </div>
    </div>
  );
}
