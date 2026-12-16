import api from './api';

const get = (url, params) => api.get(url, { params }).then((r) => r.data);

export const getStats = () => get('/reports/stats');
export const borrowingReport = (from, to) => get('/reports/borrowing', { from: from || undefined, to: to || undefined });
export const overdueReport = () => get('/reports/overdue');
export const inventoryReport = () => get('/reports/inventory');

export const listUsers = (role) => get('/admin/users', role ? { role } : {});
export const createUser = (data) => api.post('/admin/users', data).then((r) => r.data);
export const changeRole = (id, role) => api.put(`/admin/users/${id}/role`, { role }).then((r) => r.data);
export const setActive = (id, active) => api.put(`/admin/users/${id}/active`, { active }).then((r) => r.data);

export const getSettings = () => get('/settings');
export const updateSettings = (data) => api.put('/settings', data).then((r) => r.data);
