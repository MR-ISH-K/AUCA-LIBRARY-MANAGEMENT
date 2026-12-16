import { Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import PublicLayout from '../components/PublicLayout';
import DashboardLayout from '../components/DashboardLayout';

import Home from '../pages/public/Home';
import Login from '../pages/public/Login';
import Register from '../pages/public/Register';
import Books from '../pages/public/Books';
import BookDetails from '../pages/public/BookDetails';
import Profile from '../pages/shared/Profile';
import Notifications from '../pages/shared/Notifications';

import StudentDashboard from '../pages/student/StudentDashboard';
import MyRequests from '../pages/student/MyRequests';
import MyBorrowed from '../pages/student/MyBorrowed';
import BorrowingHistory from '../pages/student/BorrowingHistory';
import MyReservations from '../pages/student/MyReservations';
import MyFines from '../pages/student/MyFines';

import LibrarianDashboard from '../pages/librarian/LibrarianDashboard';
import ManageBooks from '../pages/librarian/ManageBooks';
import BookForm from '../pages/librarian/BookForm';
import ManageCategories from '../pages/librarian/ManageCategories';
import BorrowingRequests from '../pages/librarian/BorrowingRequests';
import ReturnManagement from '../pages/librarian/ReturnManagement';
import OverdueBooks from '../pages/librarian/OverdueBooks';
import FineManagement from '../pages/librarian/FineManagement';
import ReservationManagement from '../pages/librarian/ReservationManagement';
import Reports from '../pages/librarian/Reports';

import AdminDashboard from '../pages/admin/AdminDashboard';
import ManageUsers from '../pages/admin/ManageUsers';
import ManageRoles from '../pages/admin/ManageRoles';
import SystemStatistics from '../pages/admin/SystemStatistics';

export default function AppRoutes() {
  return (
    <Routes>
      {/* Public pages */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<Home />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/books" element={<Books />} />
        <Route path="/books/:id" element={<BookDetails />} />
      </Route>

      {/* Student dashboard */}
      <Route element={<ProtectedRoute roles={['STUDENT']} />}>
        <Route path="/student" element={<DashboardLayout />}>
          <Route index element={<StudentDashboard />} />
          <Route path="profile" element={<Profile />} />
          <Route path="books" element={<Books />} />
          <Route path="books/:id" element={<BookDetails />} />
          <Route path="requests" element={<MyRequests />} />
          <Route path="borrowed" element={<MyBorrowed />} />
          <Route path="history" element={<BorrowingHistory />} />
          <Route path="reservations" element={<MyReservations />} />
          <Route path="fines" element={<MyFines />} />
          <Route path="notifications" element={<Notifications />} />
        </Route>
      </Route>

      {/* Librarian dashboard */}
      <Route element={<ProtectedRoute roles={['LIBRARIAN']} />}>
        <Route path="/librarian" element={<DashboardLayout />}>
          <Route index element={<LibrarianDashboard />} />
          <Route path="profile" element={<Profile />} />
          <Route path="notifications" element={<Notifications />} />
          <Route path="books" element={<ManageBooks />} />
          <Route path="books/new" element={<BookForm />} />
          <Route path="books/:id/edit" element={<BookForm />} />
          <Route path="categories" element={<ManageCategories />} />
          <Route path="requests" element={<BorrowingRequests />} />
          <Route path="returns" element={<ReturnManagement />} />
          <Route path="overdue" element={<OverdueBooks />} />
          <Route path="fines" element={<FineManagement />} />
          <Route path="reservations" element={<ReservationManagement />} />
          <Route path="reports" element={<Reports />} />
        </Route>
      </Route>

      {/* Administrator dashboard */}
      <Route element={<ProtectedRoute roles={['ADMIN']} />}>
        <Route path="/admin" element={<DashboardLayout />}>
          <Route index element={<AdminDashboard />} />
          <Route path="profile" element={<Profile />} />
          <Route path="notifications" element={<Notifications />} />
          <Route path="users" element={<ManageUsers />} />
          <Route path="roles" element={<ManageRoles />} />
          <Route path="books" element={<ManageBooks />} />
          <Route path="books/new" element={<BookForm />} />
          <Route path="books/:id/edit" element={<BookForm />} />
          <Route path="categories" element={<ManageCategories />} />
          <Route path="reports" element={<Reports />} />
          <Route path="statistics" element={<SystemStatistics />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
