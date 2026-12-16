import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { unreadCount } from '../services/libraryService';
import { NAV } from './navConfig';
import BrandMark from './BrandMark';
import { titleCase } from '../utils/format';

export default function DashboardLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState(0);

  // close the mobile menu after navigating; refresh the unread count on every page change
  useEffect(() => {
    setOpen(false);
    unreadCount().then((r) => setUnread(r.count)).catch(() => {});
  }, [location.pathname]);

  const items = NAV[user.role] || [];

  return (
    <div className="dash">
      {open && <div className="sidebar-scrim" onClick={() => setOpen(false)} />}
      <aside className={`sidebar${open ? ' open' : ''}`} aria-label="Main menu">
        <Link to="/" className="brand"><BrandMark /> AUCA Library</Link>
        <nav>
          {items.map((item, i) =>
            item.group ? (
              <div className="nav-label" key={i}>{item.group}</div>
            ) : (
              <NavLink key={item.to} to={item.to} end={item.end} className={({ isActive }) => `nav${isActive ? ' active' : ''}`}>
                {item.label}
                {item.count && unread > 0 && <span className="count-pill">{unread}</span>}
              </NavLink>
            )
          )}
        </nav>
      </aside>
      <div className="dash-main">
        <div className="dash-top">
          <button className="btn btn-ghost btn-sm menu-toggle" onClick={() => setOpen(true)} aria-label="Open menu">Menu</button>
          <div>
            <span className="who">{user.fullName}</span> <span className="role">{titleCase(user.role)}</span>
          </div>
          <div className="btn-row">
            <Link to="/books" className="btn btn-ghost btn-sm">Public catalogue</Link>
            <button className="btn btn-sm" onClick={async () => { await logout(); navigate('/login'); }}>Log out</button>
          </div>
        </div>
        <div className="dash-content">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
