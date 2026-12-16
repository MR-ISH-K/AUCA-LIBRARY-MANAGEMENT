import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import useRolePrefix from '../../hooks/useRolePrefix';
import { deleteBook, searchBooks } from '../../services/bookService';
import { errorMessage } from '../../services/api';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

export default function ManageBooks() {
  const prefix = useRolePrefix();
  const toast = useToast();
  const [q, setQ] = useState('');
  const { data, loading, error, reload } = useFetch(() => searchBooks({ q }), [q]);

  const remove = async (b) => {
    if (!window.confirm(`Remove "${b.title}" from the catalogue? Its borrowing history is kept.`)) return;
    try {
      await deleteBook(b.id);
      toast.success('Book removed from the catalogue.');
      reload();
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="Manage books" subtitle="Add, edit or remove titles in the catalogue.">
        <Link className="btn" to={`${prefix}/books/new`}>Add a book</Link>
      </PageHeader>
      <div className="toolbar">
        <input placeholder="Search title, author or ISBN" value={q} onChange={(e) => setQ(e.target.value)} aria-label="Search books" />
      </div>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No books found"
          columns={[
            { key: 'title', label: 'Title', render: (b) => <Link to={`/books/${b.id}`}>{b.title}</Link> },
            { key: 'author', label: 'Author' },
            { key: 'isbn', label: 'ISBN' },
            { key: 'categoryName', label: 'Category' },
            { key: 'copies', label: 'Available / total', render: (b) => `${b.availableCopies} / ${b.totalCopies}` },
            { key: 'actions', label: '', className: 'actions', render: (b) => (
              <div className="btn-row" style={{ justifyContent: 'flex-end' }}>
                <Link className="btn btn-sm btn-ghost" to={`${prefix}/books/${b.id}/edit`}>Edit</Link>
                <button className="btn btn-sm btn-danger" onClick={() => remove(b)}>Remove</button>
              </div>
            ) },
          ]}
        />
      )}
    </>
  );
}
