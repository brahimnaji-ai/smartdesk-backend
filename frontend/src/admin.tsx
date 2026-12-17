import { useState } from 'react';
import { api, type Category, type Role, type User } from './api';
import { ActionForm, Empty, Field, Notice, Resource, text, useResource } from './ui';

function CategorySelect({ categories, initial }: { categories: Category[]; initial?: number | null }) {
  return <Field label="Specialization"><select name="categoryId" required defaultValue={initial || ''}>
    <option value="">Select category</option>{categories.filter(c => c.active).map(c =>
      <option key={c.categoryId} value={c.categoryId}>{c.name}</option>)}</select></Field>;
}
export function AdminManagement() {
  const [tab, setTab] = useState<'users' | 'categories'>('users');
  const [secret, setSecret] = useState('');
  const [message, setMessage] = useState('');
  function saved() { setMessage('Changes saved.'); }
  function showSecret(value: string) { setSecret(value); saved(); }
  function changeTab(next: 'users' | 'categories') { setSecret(''); setMessage(''); setTab(next); }
  return <><h1>Administration</h1><div className="tabs">
    <button className={tab === 'users' ? '' : 'secondary'} onClick={() => changeTab('users')}>Accounts</button>
    <button className={tab === 'categories' ? '' : 'secondary'} onClick={() => changeTab('categories')}>Categories</button>
  </div>
    {secret && <div className="card"><Notice kind="info">Copy this temporary password now and share it securely. It will disappear when dismissed or when you leave this view.</Notice>
      <p><code>{secret}</code></p><button onClick={() => setSecret('')}>Dismiss password</button></div>}
    {message && <Notice kind="success">{message}</Notice>}
    {tab === 'users' ? <Users showSecret={showSecret} saved={saved} clear={() => { setSecret(''); setMessage(''); }} /> : <Categories saved={saved} />}
  </>;
}
function Users({ showSecret, saved, clear }: { showSecret: (s: string) => void; saved: () => void; clear: () => void }) {
  const [revision, refresh] = useState(0);
  const [selected, select] = useState<number | null>(null);
  const [role, setRole] = useState<Role>('EMPLOYEE');
  const [formKey, reset] = useState(0);
  const users = useResource<User[]>('/admin/users', revision);
  const categories = useResource<Category[]>('/admin/categories', revision);
  const detail = useResource<User>(selected ? '/admin/users/' + selected : null, revision);
  function update() { saved(); refresh(v => v + 1); }
  return <>
    <section className="card"><h2>Create account</h2><Resource state={categories}>{cats =>
      <ActionForm key={formKey} label="Create account" onSubmit={async data => {
        const payload = { email: text(data, 'email'), role, ...(role === 'TECHNICIAN' ? { specializationCategoryId: Number(text(data, 'categoryId')) } : {}) };
        const result = await api.write<{ user: User; temporaryPassword: string }>('POST', '/admin/users', payload);
        showSecret(result.temporaryPassword); select(result.user.userId); refresh(v => v + 1); reset(v => v + 1); setRole('EMPLOYEE');
      }}>
        <Field label="Email"><input name="email" type="email" maxLength={254} required /></Field>
        <Field label="Role"><select value={role} onChange={e => setRole(e.target.value as Role)}>
          <option>EMPLOYEE</option><option>TECHNICIAN</option><option>ADMIN</option></select></Field>
        {role === 'TECHNICIAN' && <CategorySelect categories={cats} />}
      </ActionForm>}</Resource>
    </section>
    <section className="card"><h2>Accounts</h2><Resource state={users}>{items => <>
      {!items.length && <Empty>No accounts.</Empty>}
      <div className="item-list">{items.map(u => <button className="secondary" key={u.userId} onClick={() => { clear(); select(u.userId); }}>
        {u.email} · {u.role} · {u.active ? 'Active' : 'Inactive'}</button>)}</div>
    </>}</Resource></section>
    {selected && <Resource state={detail}>{user => <section className="card" key={user.userId}>
      <h2>Account #{user.userId}</h2><p>{user.role} · {user.active ? 'Active' : 'Inactive'}</p>
      <ActionForm label="Update email" onSubmit={async data => {
        await api.write('PATCH', '/admin/users/' + user.userId, { email: text(data, 'email') }); update();
      }}><Field label="Email"><input name="email" type="email" defaultValue={user.email} required maxLength={254} /></Field></ActionForm>
      {user.role === 'TECHNICIAN' && <Resource state={categories}>{cats => <ActionForm label="Change specialization" onSubmit={async data => {
        await api.write('PUT', '/admin/users/' + user.userId + '/specialization', { categoryId: Number(text(data, 'categoryId')) }); update();
      }}><CategorySelect categories={cats} initial={user.specializationCategoryId} /></ActionForm>}</Resource>}
      <ActionForm label={user.active ? 'Deactivate' : 'Activate'} danger={user.active}
        confirm={user.active ? 'Deactivate this account?' : undefined} onSubmit={async () => {
          await api.write('POST', '/admin/users/' + user.userId + (user.active ? '/deactivate' : '/activate')); update();
        }} />
      <ActionForm label="Reset password" confirm="Reset the password and expire existing sessions?" onSubmit={async () => {
        const result = await api.write<{ temporaryPassword: string }>('POST', '/admin/users/' + user.userId + '/password-reset');
        showSecret(result.temporaryPassword); refresh(v => v + 1);
      }} />
    </section>}</Resource>}
  </>;
}
function Categories({ saved }: { saved: () => void }) {
  const [revision, refresh] = useState(0);
  const [selected, select] = useState<number | null>(null);
  const [formKey, reset] = useState(0);
  const categories = useResource<Category[]>('/admin/categories', revision);
  const detail = useResource<Category>(selected ? '/admin/categories/' + selected : null, revision);
  function update() { saved(); refresh(v => v + 1); }
  return <><section className="card"><h2>Create category</h2>
    <ActionForm key={formKey} label="Create category" onSubmit={async data => {
      const category = await api.write<Category>('POST', '/admin/categories', { code: text(data, 'code'), name: text(data, 'name') });
      select(category.categoryId); update(); reset(v => v + 1);
    }}>
      <Field label="Code"><input name="code" required pattern="[A-Za-z][A-Za-z0-9_]{0,29}" maxLength={30} /></Field>
      <Field label="Name"><input name="name" required maxLength={100} /></Field>
    </ActionForm></section>
    <section className="card"><h2>Categories</h2><Resource state={categories}>{items => <>
      {!items.length && <Empty>No categories.</Empty>}<div className="item-list">{items.map(c =>
        <button className="secondary" key={c.categoryId} onClick={() => select(c.categoryId)}>{c.code} · {c.name} · {c.active ? 'Active' : 'Inactive'}</button>)}</div>
    </>}</Resource></section>
    {selected && <Resource state={detail}>{category => <section className="card" key={category.categoryId}>
      <h2>{category.code}</h2><ActionForm label="Rename" onSubmit={async data => {
        await api.write('PUT', '/admin/categories/' + category.categoryId, { name: text(data, 'name') }); update();
      }}><Field label="Name"><input name="name" defaultValue={category.name} required maxLength={100} /></Field></ActionForm>
      <ActionForm label={category.active ? 'Deactivate' : 'Activate'} danger={category.active}
        confirm={category.active ? 'Deactivate this category?' : undefined} onSubmit={async () => {
          await api.write('POST', '/admin/categories/' + category.categoryId + (category.active ? '/deactivate' : '/activate')); update();
        }} />
    </section>}</Resource>}
  </>;
}
