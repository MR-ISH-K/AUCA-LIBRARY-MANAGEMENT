import { useState } from 'react';
import { useToast } from '../../contexts/ToastContext';
import useFetch from '../../hooks/useFetch';
import { createCategory, deleteCategory, listCategories, updateCategory } from '../../services/bookService';
import { errorMessage } from '../../services/api';
import DataTable from '../../components/DataTable';
import ErrorNote from '../../components/ErrorNote';
import Field from '../../components/Field';
import Loader from '../../components/Loader';
import Modal from '../../components/Modal';
import PageHeader from '../../components/PageHeader';

export default function ManageCategories() {
  const toast = useToast();
  const { data, loading, error, reload } = useFetch(listCategories);
  const [editing, setEditing] = useState(null); // null = closed, {} = new, {id,...} = edit
  const [form, setForm] = useState({ name: '', description: '' });

  const open = (c) => {
    setEditing(c || {});
    setForm({ name: c?.name || '', description: c?.description || '' });
  };

  const save = async (e) => {
    e.preventDefault();
    try {
      if (editing.id) await updateCategory(editing.id, form);
      else await createCategory(form);
      toast.success(editing.id ? 'Category updated.' : 'Category added.');
      setEditing(null);
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  const remove = async (c) => {
    if (!window.confirm(`Delete the category "${c.name}"?`)) return;
    try {
      await deleteCategory(c.id);
      toast.success('Category deleted.');
      reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };

  return (
    <>
      <PageHeader title="Categories" subtitle="Group books so students can find them.">
        <button className="btn" onClick={() => open()}>Add a category</button>
      </PageHeader>
      <ErrorNote message={error} onRetry={reload} />
      {loading ? <Loader /> : (
        <DataTable
          rows={data}
          emptyTitle="No categories yet"
          columns={[
            { key: 'name', label: 'Name' },
            { key: 'description', label: 'Description' },
            { key: 'bookCount', label: 'Books' },
            { key: 'actions', label: '', className: 'actions', render: (c) => (
              <div className="btn-row" style={{ justifyContent: 'flex-end' }}>
                <button className="btn btn-sm btn-ghost" onClick={() => open(c)}>Edit</button>
                <button className="btn btn-sm btn-danger" onClick={() => remove(c)}>Delete</button>
              </div>
            ) },
          ]}
        />
      )}
      {editing && (
        <Modal title={editing.id ? 'Edit category' : 'Add a category'} onClose={() => setEditing(null)}>
          <form onSubmit={save}>
            <Field label="Name" id="cname"><input id="cname" required autoFocus value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
            <Field label="Description" id="cdesc"><textarea id="cdesc" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
            <button className="btn">Save</button>
          </form>
        </Modal>
      )}
    </>
  );
}
