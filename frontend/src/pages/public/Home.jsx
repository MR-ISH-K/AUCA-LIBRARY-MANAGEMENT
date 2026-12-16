import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import useFetch from '../../hooks/useFetch';
import { listCategories, searchBooks } from '../../services/bookService';
import BookCard from '../../components/BookCard';
import Loader from '../../components/Loader';

export default function Home() {
  const [q, setQ] = useState('');
  const navigate = useNavigate();
  const cats = useFetch(listCategories);
  const books = useFetch(() => searchBooks({ availableOnly: true }));

  const submit = (e) => {
    e.preventDefault();
    navigate(`/books?q=${encodeURIComponent(q)}`);
  };

  return (
    <>
      <section className="hero">
        <div className="hero-inner">
          <h1>Find a book at the AUCA Library</h1>
          <p>Search the catalogue, see which copies are on the shelf, and request a book before you walk over.</p>
          <form className="hero-search" onSubmit={submit} role="search">
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Title, author or ISBN" aria-label="Search the catalogue" />
            <button className="btn" type="submit">Search</button>
          </form>
          <div className="chips">
            {(cats.data || []).map((c) => (
              <Link key={c.id} className="chip" to={`/books?categoryId=${c.id}`}>{c.name}</Link>
            ))}
          </div>
        </div>
      </section>

      <div className="container stack">
        <section>
          <h2>On the shelf now</h2>
          {books.loading ? <Loader /> : (
            <div className="book-grid">
              {(books.data || []).slice(0, 6).map((b) => (
                <BookCard key={b.id} book={b} to={`/books/${b.id}`} />
              ))}
            </div>
          )}
          {books.error && <p className="muted">The catalogue could not be loaded: {books.error}</p>}
          <p style={{ marginTop: '1rem' }}><Link to="/books">See the whole catalogue</Link></p>
        </section>

        <section>
          <h2>How borrowing works</h2>
          <div className="steps">
            <div className="step"><h3>Find your book</h3><p className="muted">Search by title, author or ISBN and check that a copy is available.</p></div>
            <div className="step"><h3>Send a request</h3><p className="muted">Log in with your student account and request the book. A librarian reviews it.</p></div>
            <div className="step"><h3>Collect and return</h3><p className="muted">Once approved you see your due date. Late returns carry a daily fine in RWF.</p></div>
          </div>
        </section>
      </div>
    </>
  );
}
