export default function EmptyState({ title, text, children }) {
  return (
    <div className="empty card">
      <h3>{title}</h3>
      {text && <p>{text}</p>}
      {children}
    </div>
  );
}
