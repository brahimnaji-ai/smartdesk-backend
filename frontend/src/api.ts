export type Role = 'EMPLOYEE' | 'TECHNICIAN' | 'ADMIN';
export type Session = { userId: number; email: string; role: Role; mustChangePassword: boolean };
export type Page<T> = { content: T[]; number: number; totalPages: number; totalElements: number };
export type TicketStatus = 'OPEN' | 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Ticket = {
  ticketId: number; ownerUserId: number; assignedTechnicianUserId: number | null;
  categoryId: number | null; title: string; description: string; priority: Priority | null;
  status: TicketStatus; solution: string | null; createdAt: string; resolvedAt: string | null; closedAt: string | null;
};
export type Comment = { commentId: number; authorUserId: number; content: string; createdAt: string };
export type History = { historyId: number; eventType: string; origin: string; actorUserId: number | null;
  previousStatus: string | null; newStatus: string | null; previousTechnicianUserId: number | null;
  newTechnicianUserId: number | null; reason: string | null; occurredAt: string };
export type Category = { categoryId: number; code: string; name: string; active: boolean };
export type User = { userId: number; email: string; role: Role; active: boolean;
  mustChangePassword: boolean; specializationCategoryId: number | null };
export type Notification = { notificationId: number; ticketId: number | null; eventType: string;
  message: string; readStatus: 'READ' | 'UNREAD'; createdAt: string; readAt: string | null };
export const statuses: TicketStatus[] = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];
export const priorities: Priority[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) { super(message); this.status = status; }
}
let csrf: { headerName: string; token: string } | null = null;
let csrfRequest: Promise<void> | null = null;
export function clearSecurity() { csrf = null; csrfRequest = null; }

async function request<T>(path: string, options: RequestInit = {}, ignoreExpiry = false): Promise<T> {
  let response: Response;
  try {
    response = await fetch('/api' + path, { ...options, credentials: 'same-origin',
      headers: { Accept: 'application/json', ...options.headers } });
  } catch { throw new ApiError(0, 'Cannot reach SmartDesk. Check your connection and try again.'); }
  if (!response.ok) {
    let message = '';
    try {
      const body = await response.json() as { message?: string; error?: string };
      message = body.message || body.error || '';
    } catch { /* The server may return an empty response. */ }
    if (response.status === 401 && !ignoreExpiry) {
      clearSecurity();
      window.dispatchEvent(new Event('session-expired'));
    }
    if (response.status === 403) {
      clearSecurity();
      if (!ignoreExpiry) {
        try { await request<Session>('/auth/session', {}, true); }
        catch (error) {
          if (error instanceof ApiError && error.status === 401) {
            window.dispatchEvent(new Event('session-expired'));
          }
        }
      }
    }
    const fallback: Record<number, string> = { 400: 'Check the entered values.', 401: 'Please sign in again.',
      403: 'Access denied or security token expired. Try again.', 404: 'This resource was not found.',
      409: 'The operation conflicts with the current state.' };
    throw new ApiError(response.status, message || fallback[response.status] || 'The request failed.');
  }
  if (response.status === 204) return undefined as T;
  const body = await response.text();
  return (body ? JSON.parse(body) : undefined) as T;
}
async function ensureCsrf() {
  if (!csrf) {
    if (!csrfRequest) {
      csrfRequest = request<{ headerName: string; token: string }>('/auth/csrf', {}, true)
        .then(value => { csrf = value; }).finally(() => { csrfRequest = null; });
    }
    await csrfRequest;
  }
  if (!csrf) throw new ApiError(403, 'Could not obtain a security token.');
}
export const api = {
  get: <T>(path: string, ignoreExpiry = false) => request<T>(path, {}, ignoreExpiry),
  async write<T = void>(method: 'POST' | 'PUT' | 'PATCH', path: string, body?: unknown, ignoreExpiry = false): Promise<T> {
    await ensureCsrf();
    const token = csrf!;
    return request<T>(path, { method, headers: { [token.headerName]: token.token,
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }) },
      body: body === undefined ? undefined : JSON.stringify(body) }, ignoreExpiry);
  }
};
export function errorText(error: unknown) { return error instanceof Error ? error.message : 'An unexpected error occurred.'; }
export function dateText(value: string | null | undefined) { return value ? new Date(value).toLocaleString() : '—'; }
