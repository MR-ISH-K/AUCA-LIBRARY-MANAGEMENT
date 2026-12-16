import { useAuth } from '../contexts/AuthContext';

/** '/librarian' or '/admin', so shared pages can link inside the right dashboard. */
export default function useRolePrefix() {
  const { user } = useAuth();
  return user.role === 'ADMIN' ? '/admin' : '/librarian';
}
