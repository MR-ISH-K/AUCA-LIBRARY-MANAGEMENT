import api from './api';

export const login = (email, password) => api.post('/auth/login', { email, password }).then((r) => r.data);
export const register = (data) => api.post('/auth/register', data).then((r) => r.data);
export const logout = () => api.post('/auth/logout').catch(() => {});
export const getMe = () => api.get('/users/me').then((r) => r.data);
export const updateProfile = (data) => api.put('/users/me', data).then((r) => r.data);
export const changePassword = (data) => api.put('/users/me/password', data).then((r) => r.data);
