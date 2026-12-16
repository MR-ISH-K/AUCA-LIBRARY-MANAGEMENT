import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import useRolePrefix from '../../hooks/useRolePrefix';
import { createBook, getBook, listCategories, updateBook } from '../../services/bookService';
import { errorMessage } from '../../services/api';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import PageHeader from '../../components/PageHeader';

const EMPTY = { title: '', author: '', isbn: '', publisher: '', publicationYear: '', categoryId: '', description: '', totalCopies: 1 };

/** Used for both "Add book" (/books/new) and "Edit book" (/books/:id/edit). */
export default function BookForm() {
  const { id } = useParams();
  const editing = Boolean(id);
  const navigate = useNavigate();
  const prefix = useRolePrefix();
  const toast = useToast();
  const cats = useFetch(listCategories);
  const [form, setForm] = useState(EMPTY);
  const [loading, setLoading] = useState(editing);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!editing) return;
    getBook(id)
      .then((b) => setForm({ ...b, publisher: b.publisher || '', publicationYear: b.publicationYear || '', description: b.description || '' }))
      .catch((e) => toast.error(errorMessage(e)))
      .finally(() => setLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    const payload = {
      title: form.title, author: form.author, isbn: form.isbn, publisher: form.publisher || null,
      publicationYear: form.publicationYear ? Number(form.publicationYear) : null,
      categoryId: Number(form.categoryId), description: form.description || null, totalCopies: Number(form.totalCopies),
    };
    try {
      if (editing) await updateBook(id, payload);
      else await createBook(payload);
      toast.success(editing ? 'Book updated.' : 'Book added to the catalogue.');
      navigate(`${prefix}/books`);
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (loading) return <Loader />;

  return (
    <>
      <PageHeader title={editing ? 'Edit book' : 'Add a book'} />
      <div className="card">
        <form onSubmit={submit}>
          <div className="form-grid">
            <Field label="Title" id="title"><input id="title" required value={form.title} onChange={set('title')} /></Field>
            <Field label="Author" id="author"><input id="author" required value={form.author} onChange={set('author')} /></Field>
            <Field label="ISBN" id="isbn"><input id="isbn" required value={form.isbn} onChange={set('isbn')} /></Field>
            <Field label="Category" id="categoryId">
              <select id="categoryId" required value={form.categoryId} onChange={set('categoryId')}>
                <option value="">Choose a category</option>
                {(cats.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </Field>
            <Field label="Publisher" id="publisher"><input id="publisher" value={form.publisher} onChange={set('publisher')} /></Field>
            <Field label="Publication year" id="year"><input id="year" type="number" min="1000" max="2100" value={form.publicationYear} onChange={set('publicationYear')} /></Field>
            <Field label="Total copies" id="copies" hint={editing ? 'Copies that are out on loan are kept out of the available count.' : 'All copies start as available.'}>
              <input id="copies" type="number" min="1" max="1000" required value={form.totalCopies} onChange={set('totalCopies')} />
            </Field>
          </div>
          <Field label="Description" id="description"><textarea id="description" value={form.description} onChange={set('description')} /></Field>
          <div className="btn-row">
            <button className="btn" disabled={busy}>{busy ? 'Saving...' : editing ? 'Save changes' : 'Add book'}</button>
            <button type="button" className="btn btn-ghost" onClick={() => navigate(`${prefix}/books`)}>Cancel</button>
          </div>
        </form>
      </div>
    </>
  );
}
