import { useState, type FormEvent } from 'react';
import { api, dateText, priorities, statuses, type Category, type Comment, type History, type Page, type Session, type Ticket, type User } from './api';
import { ActionForm, Empty, Field, Notice, Pager, Resource, go, text, useResource } from './ui';
import { ticketActions } from './ticket-actions';

export function TicketList({ session }: { session: Session }) {
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState(new URLSearchParams());
  const params = new URLSearchParams(filters);
  params.set('page', String(page)); params.set('size', '20');
  const state = useResource<Page<Ticket>>('/tickets?' + params);
  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const next = new URLSearchParams();
    for (const name of ['title', 'status', 'priority', 'categoryId']) {
      if (text(data, name)) next.set(name, text(data, name));
    }
    for (const name of ['createdAfter', 'createdBefore']) {
      if (text(data, name)) next.set(name, new Date(text(data, name) + 'T00:00:00').toISOString());
    }
    setPage(0); setFilters(next);
  }
  return <><div className="heading"><h1>{session.role === 'EMPLOYEE' ? 'My tickets' : session.role === 'TECHNICIAN' ? 'Assigned tickets' : 'Ticket queue'}</h1>
    {session.role === 'EMPLOYEE' && <a className="button" href="#/tickets/new">Create ticket</a>}</div>
    <form className="card filters" onSubmit={search}>
      <Field label="Title"><input name="title" maxLength={200} /></Field>
      <Field label="Status"><select name="status"><option value="">All</option>{statuses.map(s => <option key={s}>{s}</option>)}</select></Field>
      <Field label="Priority"><select name="priority"><option value="">All</option>{priorities.map(p => <option key={p}>{p}</option>)}</select></Field>
      <Field label="Category ID"><input name="categoryId" type="number" min="1" /></Field>
      <Field label="Created from"><input name="createdAfter" type="date" /></Field>
      <Field label="Created before"><input name="createdBefore" type="date" /></Field>
      <button type="submit">Search</button><button type="reset" className="secondary" onClick={() => { setFilters(new URLSearchParams()); setPage(0); }}>Clear</button>
    </form>
    <Resource state={state}>{result => <>
      {!result.content.length && <Empty>No tickets match these filters.</Empty>}
      {result.content.map(ticket => <article className="card" key={ticket.ticketId}>
        <h2><a href={'#/tickets/' + ticket.ticketId}>#{ticket.ticketId} {ticket.title}</a></h2>
        <p><span className="badge">{ticket.status}</span> · {ticket.priority || 'Unclassified'} · {dateText(ticket.createdAt)}</p>
      </article>)}
      <Pager page={page} total={result.totalPages} onChange={setPage} />
    </>}</Resource>
  </>;
}
export function CreateTicket() {
  return <section className="card narrow"><h1>Create ticket</h1>
    <ActionForm label="Create ticket" onSubmit={async data => {
      const ticket = await api.write<Ticket>('POST', '/tickets', { title: text(data, 'title'), description: text(data, 'description') });
      go('/tickets/' + ticket.ticketId);
    }}>
      <Field label="Title"><input name="title" required maxLength={200} /></Field>
      <Field label="Description"><textarea name="description" required rows={6} /></Field>
    </ActionForm><a href="#/tickets">Back to tickets</a>
  </section>;
}
function Triage({ ticket, changed }: { ticket: Ticket; changed: () => void }) {
  const categories = useResource<Category[]>('/admin/categories');
  const users = useResource<User[]>('/admin/users');
  const [category, setCategory] = useState(ticket.categoryId ? String(ticket.categoryId) : '');
  const activeCategories = categories.data?.filter(c => c.active) || [];
  const technicians = (users.data || []).filter(u => u.active && u.role === 'TECHNICIAN' &&
    u.specializationCategoryId === Number(category) && u.userId !== ticket.assignedTechnicianUserId);
  return <section className="card"><h2>Administrator actions</h2>
    {categories.error && <Notice>{categories.error}</Notice>}{users.error && <Notice>{users.error}</Notice>}
    {categories.data && users.data ? <>
      <Field label="Category for classification or assignment"><select value={category} onChange={e => setCategory(e.target.value)} required>
        <option value="">Select category</option>{activeCategories.map(c => <option key={c.categoryId} value={c.categoryId}>{c.name}</option>)}
      </select></Field>
      {ticket.status === 'OPEN' && <ActionForm label="Classify" onSubmit={async data => {
        if (!category) throw new Error('Select an active category.');
        await api.write('PUT', '/tickets/' + ticket.ticketId + '/classification', { categoryId: Number(category), priority: text(data, 'priority') }); changed();
      }}><PriorityField initial={ticket.priority} /></ActionForm>}
      {ticket.status === 'OPEN' && <ActionForm label="Assign" onSubmit={async data => {
        if (!category) throw new Error('Select an active category.');
        await api.write('POST', '/tickets/' + ticket.ticketId + '/assign', { technicianId: Number(text(data, 'technicianId')),
          categoryId: Number(category), priority: text(data, 'priority') }); changed();
      }}><TechnicianField technicians={technicians} /><PriorityField initial={ticket.priority} /></ActionForm>}
      {(ticket.status === 'ASSIGNED' || ticket.status === 'IN_PROGRESS') && <Reassign ticket={ticket} users={users.data} categories={activeCategories} changed={changed} />}
    </> : !categories.error && !users.error && <p>Loading assignment options…</p>}
  </section>;
}
function PriorityField({ initial }: { initial: Ticket['priority'] }) {
  return <Field label="Priority"><select name="priority" defaultValue={initial || ''} required>
    <option value="">Select priority</option>{priorities.map(p => <option key={p}>{p}</option>)}</select></Field>;
}
function TechnicianField({ technicians }: { technicians: User[] }) {
  return <Field label="Technician"><select name="technicianId" required defaultValue="">
    <option value="">Select technician</option>{technicians.map(u => <option key={u.userId} value={u.userId}>{u.email}</option>)}</select></Field>;
}
function Reassign({ ticket, users, categories, changed }: { ticket: Ticket; users: User[]; categories: Category[]; changed: () => void }) {
  const technicians = users.filter(u => u.active && u.role === 'TECHNICIAN' && u.specializationCategoryId === ticket.categoryId &&
    categories.some(c => c.categoryId === u.specializationCategoryId) && u.userId !== ticket.assignedTechnicianUserId);
  return <ActionForm label="Reassign" onSubmit={async data => {
    await api.write('POST', '/tickets/' + ticket.ticketId + '/reassign', { technicianId: Number(text(data, 'technicianId')), reason: text(data, 'reason') }); changed();
  }}><TechnicianField technicians={technicians} /><Field label="Reason"><textarea name="reason" required maxLength={1000} /></Field></ActionForm>;
}
export function TicketDetail({ id, session }: { id: number; session: Session }) {
  const [revision, setRevision] = useState(0);
  const [message, setMessage] = useState('');
  const path = '/tickets/' + id;
  const ticket = useResource<Ticket>(path, revision);
  const comments = useResource<Comment[]>(path + '/comments', revision);
  const history = useResource<History[]>(path + '/history', revision);
  function changed() { setMessage('Changes saved.'); setRevision(v => v + 1); }
  return <><a href="#/tickets">← Back to tickets</a>{message && <Notice kind="success">{message}</Notice>}
    <Resource state={ticket}>{t => <>
      <section className="card"><h1>#{t.ticketId} {t.title}</h1>
        <p><span className="badge">{t.status}</span> · {t.priority || 'Unclassified'}</p>
        <p className="preserve">{t.description}</p>
        <dl><dt>Category ID</dt><dd>{t.categoryId ?? '—'}</dd><dt>Technician ID</dt><dd>{t.assignedTechnicianUserId ?? '—'}</dd>
          <dt>Created</dt><dd>{dateText(t.createdAt)}</dd><dt>Resolved</dt><dd>{dateText(t.resolvedAt)}</dd>
          <dt>Closed</dt><dd>{dateText(t.closedAt)}</dd></dl>
        {t.solution && <><h2>Solution</h2><p className="preserve">{t.solution}</p></>}
      </section>
      {ticketActions(t, session).review &&
        <section className="card"><h2>Review resolution</h2>
          <ActionForm label="Accept resolution" onSubmit={async () => { await api.write('POST', path + '/resolution/accept'); changed(); }} />
          <ActionForm label="Reject resolution" danger onSubmit={async data => {
            await api.write('POST', path + '/resolution/reject', { reason: text(data, 'reason') }); changed();
          }}><Field label="Reason"><textarea name="reason" required maxLength={1000} /></Field></ActionForm>
        </section>}
      {ticketActions(t, session).start &&
        <section className="card"><ActionForm label="Start work" onSubmit={async () => { await api.write('POST', path + '/start'); changed(); }} /></section>}
      {ticketActions(t, session).resolve &&
        <section className="card"><h2>Resolve ticket</h2><ActionForm label="Submit resolution" onSubmit={async data => {
          await api.write('POST', path + '/resolve', { solution: text(data, 'solution') }); changed();
        }}><Field label="Solution"><textarea name="solution" required /></Field></ActionForm></section>}
      {session.role === 'ADMIN' && <Triage key={revision} ticket={t} changed={changed} />}
      <section className="card"><h2>Comments</h2><Resource state={comments}>{items => <>
        {!items.length && <Empty>No comments yet.</Empty>}{items.map(c => <article className="entry" key={c.commentId}>
          <small>User #{c.authorUserId} · {dateText(c.createdAt)}</small><p className="preserve">{c.content}</p></article>)}
      </>}</Resource>
        {ticketActions(t, session).comment && <ActionForm label="Add comment" onSubmit={async data => {
          await api.write('POST', path + '/comments', { content: text(data, 'content') }); changed();
        }}><Field label="Comment"><textarea name="content" required /></Field></ActionForm>}
      </section>
      <section className="card"><h2>History</h2><Resource state={history}>{items => <>
        {!items.length && <Empty>No history available.</Empty>}{items.map(h => <article className="entry" key={h.historyId}>
          <strong>{h.eventType}</strong> · {dateText(h.occurredAt)} · {h.origin}
          <p>{h.previousStatus || '—'} → {h.newStatus || '—'}{h.reason && ' · ' + h.reason}</p>
          {h.actorUserId != null && <small>Actor #{h.actorUserId}</small>}
        </article>)}
      </>}</Resource></section>
    </>}</Resource>
  </>;
}
