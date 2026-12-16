import { Link } from 'react-router-dom';
import Badge from './Badge';

export default function BookCard({ book, to }) {
  return (
    <Link to={to} className="book-card">
      <div className="book-spine" />
      <h3>{book.title}</h3>
      <div className="meta">{book.author}</div>
      <div className="meta">{book.categoryName}{book.publicationYear ? `, ${book.publicationYear}` : ''}</div>
      <div className="foot">
        <Badge tone={book.available ? 'ok' : 'bad'}>{book.available ? `${book.availableCopies} available` : 'Unavailable'}</Badge>
        <span className="muted" style={{ fontSize: '.82rem' }}>of {book.totalCopies}</span>
      </div>
    </Link>
  );
}
