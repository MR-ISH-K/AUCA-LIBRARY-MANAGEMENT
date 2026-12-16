import api from './api';

const get = (url, params) => api.get(url, { params }).then((r) => r.data);
const post = (url, body = {}) => api.post(url, body).then((r) => r.data);

// borrowing requests
export const createBorrowRequest = (bookId) => post('/borrowing-requests', { bookId });
export const myRequests = () => get('/borrowing-requests/my');
export const allRequests = (status) => get('/borrowing-requests', status ? { status } : {});
export const approveRequest = (id) => post(`/borrowing-requests/${id}/approve`);
export const rejectRequest = (id, reason) => post(`/borrowing-requests/${id}/reject`, { reason });

// borrowings, returns
export const myBorrowings = () => get('/borrowings/my');
export const allBorrowings = (status) => get('/borrowings', status ? { status } : {});
export const overdueBorrowings = () => get('/borrowings/overdue');
export const returnBorrowing = (id, returnDate) => post(`/borrowings/${id}/return`, returnDate ? { returnDate } : {});

// fines
export const myFines = () => get('/fines/my');
export const allFines = (status) => get('/fines', status ? { status } : {});
export const payFine = (id) => post(`/fines/${id}/pay`);

// reservations
export const createReservation = (bookId) => post('/reservations', { bookId });
export const myReservations = () => get('/reservations/my');
export const allReservations = () => get('/reservations');
export const cancelReservation = (id) => post(`/reservations/${id}/cancel`);

// notifications
export const notifications = () => get('/notifications');
export const unreadCount = () => get('/notifications/unread-count');
export const markRead = (id) => post(`/notifications/${id}/read`);
export const markAllRead = () => post('/notifications/read-all');
