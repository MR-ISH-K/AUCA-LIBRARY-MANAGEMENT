import { useEffect, useState } from 'react';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { getSettings, getStats, updateSettings } from '../../services/adminService';
import { errorMessage } from '../../services/api';
import ErrorNote from '../../components/ErrorNote';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';
import { StatsGrid } from '../librarian/Reports';

export default function SystemStatistics() {
  const toast = useToast();
  const stats = useFetch(getStats);
  const settings = useFetch(getSettings);
  const [form, setForm] = useState({ loanDays: 14, finePerDay: 500 });

  useEffect(() => {
    if (settings.data) setForm(settings.data);
  }, [settings.data]);

  const save = async (e) => {
    e.preventDefault();
    try {
      await updateSettings({ loanDays: Number(form.loanDays), finePerDay: Number(form.finePerDay) });
      toast.success('Rules saved. They apply to new approvals and new returns.');
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  return (
    <>
      <PageHeader title="System statistics" subtitle="Live numbers, and the rules that drive due dates and fines." />
      <ErrorNote message={stats.error} onRetry={stats.reload} />
      {stats.loading ? <Loader /> : stats.data && <StatsGrid s={stats.data} />}
      <div className="card">
        <h2>Borrowing rules</h2>
        <form onSubmit={save}>
          <div className="form-grid">
            <Field label="Loan period (days)" id="loan" hint="Used to calculate the due date when a request is approved.">
              <input id="loan" type="number" min="1" max="365" required value={form.loanDays} onChange={(e) => setForm({ ...form, loanDays: e.target.value })} />
            </Field>
            <Field label="Fine per overdue day (RWF)" id="fine" hint="Charged for each day after the due date.">
              <input id="fine" type="number" min="0" required value={form.finePerDay} onChange={(e) => setForm({ ...form, finePerDay: e.target.value })} />
            </Field>
          </div>
          <button className="btn">Save rules</button>
        </form>
      </div>
    </>
  );
}
