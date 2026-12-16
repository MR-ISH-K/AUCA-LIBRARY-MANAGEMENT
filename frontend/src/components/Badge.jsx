const TONES = {
  PENDING: 'warn', APPROVED: 'ok', REJECTED: 'bad', ACTIVE: 'info', RETURNED: 'ok',
  UNPAID: 'bad', PAID: 'ok', WAITING: 'warn', READY: 'ok', CANCELLED: 'gray', FULFILLED: 'ok',
  ADMIN: 'bad', LIBRARIAN: 'warn', STUDENT: 'info',
};

export default function Badge({ tone, children }) {
  const t = tone || TONES[children] || '';
  return <span className={`badge${t && t !== 'info' ? ` badge-${t}` : ''}`}>{typeof children === 'string' ? children.charAt(0) + children.slice(1).toLowerCase() : children}</span>;
}
