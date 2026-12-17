import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { api, clearSecurity, errorText, type Session } from './api';
import { ActionForm, Field, Loading, Notice, go, text } from './ui';
import { TicketList, TicketDetail, CreateTicket } from './tickets';
import { AdminManagement } from './admin';
import { Notifications } from './notifications';
import './style.css';

function SignIn({ onLogin }: { onLogin: (session: Session) => void }) {
  return <section className="card narrow"><h1>Sign in</h1><p>Access your SmartDesk workspace.</p>
    <ActionForm label="Sign in" onSubmit={async data => {
      const session = await api.write<Session>('POST', '/auth/login', { email: text(data, 'email'), password: String(data.get('password')) }, true);
      clearSecurity(); onLogin(session); go('/tickets');
    }}>
      <Field label="Email"><input name="email" type="email" autoComplete="username" required maxLength={254} /></Field>
      <Field label="Password"><input name="password" type="password" autoComplete="current-password" required maxLength={72} /></Field>
    </ActionForm></section>;
}
function ChangePassword({ onChanged }: { onChanged: (session: Session) => void }) {
  return <section className="card narrow"><h1>Change temporary password</h1><p>Set a new password to access your workspace.</p>
    <ActionForm label="Change password" onSubmit={async data => {
      const session = await api.write<Session>('POST', '/auth/password', {
        currentPassword: String(data.get('current')), newPassword: String(data.get('new'))
      });
      clearSecurity(); onChanged(session); go('/tickets');
    }}>
      <Field label="Current password"><input name="current" type="password" autoComplete="current-password" required maxLength={72} /></Field>
      <Field label="New password (12–72 characters)"><input name="new" type="password" autoComplete="new-password" required minLength={12} maxLength={72} /></Field>
    </ActionForm></section>;
}
function App() {
  const [session, setSession] = useState<Session | null>(null);
  const [initializing, setInitializing] = useState(true);
  const [route, setRoute] = useState(window.location.hash.slice(1) || '/tickets');
  const [message, setMessage] = useState('');
  useEffect(() => {
    let active = true;
    api.get<Session>('/auth/session', true).then(s => { if (active) setSession(s); })
      .catch(() => {}).finally(() => { if (active) setInitializing(false); });
    const onHash = () => setRoute(window.location.hash.slice(1) || '/tickets');
    const expired = () => { setSession(null); setMessage('Your session has expired. Please sign in again.'); go('/login'); };
    window.addEventListener('hashchange', onHash);
    window.addEventListener('session-expired', expired);
    return () => { active = false; window.removeEventListener('hashchange', onHash); window.removeEventListener('session-expired', expired); };
  }, []);
  async function logout() {
    await api.write('POST', '/auth/logout');
    clearSecurity(); setSession(null); setMessage(''); go('/login');
  }
  const ticketMatch = /^\/tickets\/(\d+)$/.exec(route);
  let content;
  if (initializing) content = <Loading />;
  else if (!session) content = <>{message && <Notice kind="info">{message}</Notice>}<SignIn onLogin={s => { setMessage(''); setSession(s); }} /></>;
  else if (session.mustChangePassword) content = <ChangePassword onChanged={setSession} />;
  else if (route === '/tickets/new' && session.role === 'EMPLOYEE') content = <CreateTicket />;
  else if (ticketMatch) content = <TicketDetail key={session.userId + ':' + ticketMatch[1]} id={Number(ticketMatch[1])} session={session} />;
  else if (route === '/notifications') content = <Notifications key={session.userId} />;
  else if (route === '/admin' && session.role === 'ADMIN') content = <AdminManagement key={session.userId} />;
  else if (route === '/tickets' || route === '/login') content = <TicketList key={session.userId} session={session} />;
  else content = <Notice kind="info">Page unavailable. <a href="#/tickets">Return to tickets</a></Notice>;
  return <><header><div className="header-inner"><a className="brand" href="#/tickets">SmartDesk</a>
    {session && !session.mustChangePassword && <nav aria-label="Main navigation">
      <a aria-current={route.startsWith('/tickets') ? 'page' : undefined} href="#/tickets">Tickets</a>
      <a aria-current={route === '/notifications' ? 'page' : undefined} href="#/notifications">Notifications</a>
      {session.role === 'ADMIN' && <a aria-current={route === '/admin' ? 'page' : undefined} href="#/admin">Administration</a>}
    </nav>}
    {session && <div className="account"><span>{session.email} · {session.role}</span><ActionForm label="Sign out" onSubmit={logout} /></div>}
    </div></header><main>{content}</main></>;
}
createRoot(document.getElementById('root')!).render(<App />);
