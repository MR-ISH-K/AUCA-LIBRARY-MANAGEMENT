export default function StatCard({ label, value, tone = '' }) {
  return (
    <div className={`stat ${tone}`}>
      <div className="value">{value}</div>
      <div className="label">{label}</div>
    </div>
  );
}
