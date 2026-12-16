export default function ErrorNote({ message, onRetry }) {
  if (!message) return null;
  return (
    <div className="alert alert-bad" role="alert">
      {message}{' '}
      {onRetry && (
        <button className="btn btn-sm btn-ghost" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}
