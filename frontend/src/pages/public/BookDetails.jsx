import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { getBook } from '../../services/bookService';
import { createBorrowRequest, createReservation } from '../../services/libraryService';
import { errorMessage } from '../../services/api';
import { fmtDate } from '../../utils/format';
import Badge from '../../components/Badge';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';

export default function BookDetails() {
  const { id } = useParams();
  const { user } = useAuth();
  const toast = useToast();
  const location = useLocation();
  const inDashboard = location.pathname.startsWith('/student');
  const { data: book, loading, error, reload } = useFetch(() => getBook(id), [id]);
  const [busy, setBusy] = useState(false);

  const act = async (fn, success) => {
    setBusy(true);
    try {
      await fn(book.id);
      toast.success(success);
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  let content;
  if (loading) content = <Loader />;
  else if (error) content = <ErrorNote message={error} />;
  else {
    content = (
      <div className="detail">
        <div className="card">
          <h1>{book.title}</h1>
          <p className="muted">by {book.author}</p>
          <p>{book.description || 'No description has been added for this book yet.'}</p>
          <dl className="facts">
            <dt>Category</dt><dd>{book.categoryName}</dd>
            <dt>ISBN</dt><dd>{book.isbn}</dd>
            <dt>Publisher</dt><dd>{book.publisher || '-'}</dd>
            <dt>Year</dt><dd>{book.publicationYear || '-'}</dd>
            <dt>Added</dt><dd>{fmtDate(book.dateAdded)}</dd>
          </dl>
        </div>
        <div className="card">
          <h3>Availability</h3>
          <p>
            <Badge tone={book.available ? 'ok' : 'bad'}>{book.available ? 'Available' : 'All copies borrowed'}</Badge>
          </p>
          <p className="muted">{book.availableCopies} of {book.totalCopies} copies on the shelf</p>
          {!user && (
            <p><Link to="/login" state={{ from: location.pathname }}>Log in</Link> as a student to request or reserve this book.</p>
          )}
          {user?.role === 'STUDENT' && (book.available ? (
            <button className="btn" disabled={busy} onClick={() => act(createBorrowRequest, 'Request sent. A librarian will review it.')}>Request to borrow</button>
          ) : (
            <button className="btn btn-brass" disabled={busy} onClick={() => act(createReservation, 'Reservation created. We will notify you when a copy is free.')}>Reserve this book</button>
          ))}
          {user && user.role !== 'STUDENT' && <p className="muted">Only students can borrow or reserve books.</p>}
        </div>
      </div>
    );
  }

  return (
    <div className={inDashboard ? '' : 'container'}>
      <p><Link to={inDashboard ? '/student/books' : '/books'}>Back to the catalogue</Link></p>
      {content}
    </div>
  );
}
