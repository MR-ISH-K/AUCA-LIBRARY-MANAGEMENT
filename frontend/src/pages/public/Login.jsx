import { useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { errorMessage } from '../../services/api';
import { dashboardPath } from '../../utils/format';
import Field from '../../components/Field';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [params] = useSearchParams();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const user = await login(form.email, form.password);
      navigate(location.state?.from || dashboardPath(user.role), { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap container">
      <div className="card">
        <h1>Log in</h1>
        {params.get('expired') && <div className="alert alert-warn">Your session has ended. Please log in again.</div>}
        {params.get('registered') && <div className="alert alert-ok">Account created. You can log in now.</div>}
        {error && <div className="alert alert-bad" role="alert">{error}</div>}
        <form onSubmit={submit}>
          <Field label="Email" id="email">
            <input id="email" type="email" required autoComplete="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </Field>
          <Field label="Password" id="password">
            <input id="password" type="password" required autoComplete="current-password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
          </Field>
          <button className="btn" style={{ width: '100%' }} disabled={busy}>{busy ? 'Logging in...' : 'Log in'}</button>
        </form>
        <p style={{ marginTop: '1rem', marginBottom: 0 }} className="muted">
          New student? <Link to="/register">Create an account</Link>
        </p>
      </div>
    </div>
  );
}
