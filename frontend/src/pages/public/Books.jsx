import { useEffect, useState } from 'react';
import { useLocation, useSearchParams } from 'react-router-dom';
import useFetch from '../../hooks/useFetch';
import { listCategories, searchBooks } from '../../services/bookService';
import BookCard from '../../components/BookCard';
import EmptyState from '../../components/EmptyState';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

/** Catalogue search. Used on the public site (/books) and inside the student dashboard (/student/books). */
export default function Books() {
  const [params, setParams] = useSearchParams();
  const inDashboard = useLocation().pathname.startsWith('/student');
  const base = inDashboard ? '/student/books' : '/books';

  const q = params.get('q') || '';
  const categoryId = Number(params.get('categoryId') || 0);
  const availableOnly = params.get('availableOnly') === 'true';

  const [text, setText] = useState(q);
  useEffect(() => setText(q), [q]);

  const cats = useFetch(listCategories);
  const books = useFetch(() => searchBooks({ q, categoryId, availableOnly }), [q, categoryId, availableOnly]);

  const update = (changes) => {
    const next = { q, categoryId: categoryId || '', availableOnly: availableOnly || '', ...changes };
    const clean = Object.fromEntries(Object.entries(next).filter(([, v]) => v !== '' && v !== 0 && v !== false));
    setParams(clean);
  };

  const body = (
    <>
      <PageHeader title="Book catalogue" subtitle="Search by title, author or ISBN." />
      <form className="toolbar" onSubmit={(e) => { e.preventDefault(); update({ q: text }); }} role="search">
        <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Search books" aria-label="Search books" />
        <select value={categoryId} onChange={(e) => update({ categoryId: Number(e.target.value) })} aria-label="Category">
          <option value={0}>All categories</option>
          {(cats.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <label style={{ display: 'flex', gap: '.4rem', alignItems: 'center' }}>
          <input type="checkbox" style={{ width: 'auto' }} checked={availableOnly} onChange={(e) => update({ availableOnly: e.target.checked })} />
          Available only
        </label>
        <button className="btn">Search</button>
      </form>
      <ErrorNote message={books.error} onRetry={books.reload} />
      {books.loading ? <Loader /> : books.data?.length === 0 ? (
        <EmptyState title="No books found" text="Try a different word, or clear the filters." />
      ) : (
        <div className="book-grid">
          {(books.data || []).map((b) => <BookCard key={b.id} book={b} to={`${base}/${b.id}`} />)}
        </div>
      )}
    </>
  );

  return inDashboard ? body : <div className="container">{body}</div>;
}
