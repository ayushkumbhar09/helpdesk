import { useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ErrorMessage, Field, Pager } from '../components/Feedback.jsx';
import { ROLE } from '../labels.js';
import { useLoad } from '../useLoad.js';

export default function Admin() {
  return (
    <>
      <h1>Admin</h1>
      <Users />
      <Categories />
    </>
  );
}

function Users() {
  const { user: me } = useAuth();
  const [page, setPage] = useState(0);
  const { data, error, reload } = useLoad(() => api.users(page), [page]);
  const [changeError, setChangeError] = useState(null);

  async function changeRole(id, role) {
    setChangeError(null);
    try {
      await api.changeRole(id, role);
    } catch (caught) {
      setChangeError(caught);
    }
    reload();
  }

  return (
    <section>
      <h2>People</h2>
      <p className="hint">A new role takes effect the next time the person signs in.</p>
      <ErrorMessage error={error} onRetry={reload} />
      <ErrorMessage error={changeError} />
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th scope="col">Name</th><th scope="col">Email</th><th scope="col">Role</th></tr>
          </thead>
          <tbody>
            {data?.items.map((person) => (
              <tr key={person.id}>
                <td>{person.fullName}</td>
                <td>{person.email}</td>
                <td>
                  <select
                    aria-label={`Role for ${person.fullName}`}
                    value={person.role}
                    disabled={person.id === me.id}
                    onChange={(event) => changeRole(person.id, event.target.value)}
                  >
                    {Object.entries(ROLE).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {data && <Pager page={data.page} totalPages={data.totalPages} onChange={setPage} />}
    </section>
  );
}

function Categories() {
  const { data, error, reload } = useLoad(api.categories);
  const [form, setForm] = useState({ name: '', description: '' });
  const [formError, setFormError] = useState(null);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function run(action) {
    setFormError(null);
    try {
      await action();
      reload();
      return true;
    } catch (caught) {
      setFormError(caught);
      return false;
    }
  }

  async function add(event) {
    event.preventDefault();
    if (await run(() => api.addCategory(form))) setForm({ name: '', description: '' });
  }

  return (
    <section>
      <h2>Categories</h2>
      <ErrorMessage error={error} onRetry={reload} />
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th scope="col">Name</th><th scope="col">Used for</th><th scope="col"><span className="sr-only">Action</span></th></tr>
          </thead>
          <tbody>
            {data?.map((category) => (
              <tr key={category.id}>
                <td>{category.name}</td>
                <td>{category.description}</td>
                <td>
                  <button type="button" className="link" onClick={() => run(() => api.hideCategory(category.id))}>
                    Hide<span className="sr-only"> {category.name}</span>
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ErrorMessage error={formError} />
      <form className="inline-form" onSubmit={add}>
        <Field label="New category" error={formError?.fields.name}>
          <input name="name" value={form.name} onChange={update} maxLength={60} required />
        </Field>
        <Field label="Used for" error={formError?.fields.description}>
          <input name="description" value={form.description} onChange={update} maxLength={255} required />
        </Field>
        <button type="submit" className="primary">Add category</button>
      </form>
    </section>
  );
}
