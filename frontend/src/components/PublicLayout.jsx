import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { dashboardPath } from '../utils/format';
import BrandMark from './BrandMark';

export default function PublicLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <>
      <header className="topnav">
        <div className="topnav-inner">
          <Link to="/" className="brand">
            <BrandMark /> AUCA Library
          </Link>
          <NavLink to="/" end className="link">Home</NavLink>
          <NavLink to="/books" className="link">Catalogue</NavLink>
          {user ? (
            <>
              <Link to={dashboardPath(user.role)} className="btn btn-sm btn-brass">My dashboard</Link>
              <button className="btn btn-sm btn-ghost" onClick={async () => { await logout(); navigate('/'); }}>Log out</button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-sm btn-ghost">Log in</Link>
              <Link to="/register" className="btn btn-sm btn-brass">Create account</Link>
            </>
          )}
        </div>
      </header>
      <main>
        <Outlet />
      </main>
      <footer className="footer">Adventist University of Central Africa Library, Kigali, Rwanda</footer>
    </>
  );
}
