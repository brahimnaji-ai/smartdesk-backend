import { useState } from 'react';
import { api, dateText, type Notification, type Page } from './api';
import { ActionForm, Empty, Field, Notice, Pager, Resource, useResource } from './ui';

export function Notifications() {
  const [filter, setFilter] = useState('');
  const [page, setPage] = useState(0);
  const [revision, refresh] = useState(0);
  const [success, setSuccess] = useState('');
  const params = new URLSearchParams({ page: String(page), size: '20' });
  if (filter) params.set('readStatus', filter);
  const state = useResource<Page<Notification>>('/notifications?' + params, revision);
  return <><h1>Notifications</h1><Field label="Read status"><select value={filter} onChange={e => { setFilter(e.target.value); setPage(0); setSuccess(''); }}>
    <option value="">All</option><option value="UNREAD">Unread</option><option value="READ">Read</option>
  </select></Field>{success && <Notice kind="success">{success}</Notice>}
    <Resource state={state}>{result => <>
      {result.content.length === 0 && <Empty>No notifications.</Empty>}
      {result.content.map(n => <article className="card" key={n.notificationId}>
        <p><strong>{n.readStatus}</strong> · {n.eventType} · {dateText(n.createdAt)}</p><p>{n.message}</p>
        {n.ticketId != null && <a href={'#/tickets/' + n.ticketId}>Open ticket #{n.ticketId}</a>}
        {n.readStatus === 'UNREAD' && <ActionForm label="Mark as read" onSubmit={async () => {
          await api.write('PUT', '/notifications/' + n.notificationId + '/read');
          setSuccess('Notification marked as read.'); refresh(v => v + 1);
        }} />}
      </article>)}
      <Pager page={page} total={result.totalPages} onChange={setPage} />
    </>}</Resource>
  </>;
}
