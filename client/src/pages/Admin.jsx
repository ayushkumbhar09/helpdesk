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

  async function change(action) {
    setChangeError(null);
    try {
      await action();
    } catch (caught) {
      setChangeError(caught);
    }
    reload();
  }

  return (
    <section>
      <h2>People</h2>
      <p className="hint">A new role takes effect the next time the person signs in. A deactivated person cannot sign in, and their tickets stay.</p>
      <ErrorMessage error={error} onRetry={reload} />
      <ErrorMessage error={changeError} />
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th scope="col">Name</th><th scope="col">Email</th><th scope="col">Role</th><th scope="col">Account</th></tr>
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
                    onChange={(event) => change(() => api.changeRole(person.id, event.target.value))}
                  >
                    {Object.entries(ROLE).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                  </select>
                </td>
                <td>
                  {person.active ? 'Active' : 'Deactivated'}
                  {person.id !== me.id && (
                    <>
                      {' '}
                      <button
                        type="button"
                        className="link"
                        onClick={() => change(() => api.setUserActive(person.id, !person.active))}
                      >
                        {person.active ? 'Deactivate' : 'Activate'}
                        <span className="sr-only"> {person.fullName}</span>
                      </button>
                    </>
                  )}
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
  const { data, error, reload } = useLoad(api.allCategories);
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
      <p className="hint">A hidden category cannot be chosen for new tickets. Old tickets keep it.</p>
      <ErrorMessage error={error} onRetry={reload} />
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th scope="col">Name</th><th scope="col">Used for</th><th scope="col">On the form</th></tr>
          </thead>
          <tbody>
            {data?.map((category) => (
              <tr key={category.id}>
                <td>{category.name}</td>
                <td>{category.description}</td>
                <td>
                  {category.active ? 'Shown' : 'Hidden'}{' '}
                  <button
                    type="button"
                    className="link"
                    onClick={() => run(() => api.setCategoryActive(category.id, !category.active))}
                  >
                    {category.active ? 'Hide' : 'Show'}<span className="sr-only"> {category.name}</span>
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
