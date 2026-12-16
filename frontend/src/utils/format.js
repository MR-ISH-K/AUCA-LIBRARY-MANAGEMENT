export const fmtDate = (d) =>
  d ? new Date(d).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }) : '-';

export const fmtDateTime = (d) =>
  d
    ? new Date(d).toLocaleString('en-GB', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    : '-';

export const rwf = (n) => `${Number(n || 0).toLocaleString('en-US')} RWF`;

export const titleCase = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase() : '');

export const dashboardPath = (role) =>
  role === 'ADMIN' ? '/admin' : role === 'LIBRARIAN' ? '/librarian' : '/student';
