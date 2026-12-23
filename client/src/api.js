const TOKEN_KEY = 'helpdesk.token';

/** Kept for this browser tab only, and gone when the tab closes. */
export const tokenStore = {
  get: () => sessionStorage.getItem(TOKEN_KEY),
  set: (token) => sessionStorage.setItem(TOKEN_KEY, token),
  clear: () => sessionStorage.removeItem(TOKEN_KEY),
};

export class ApiError extends Error {
  constructor(message, status, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}

let onSessionExpired = () => {};

export function setSessionExpiredHandler(handler) {
  onSessionExpired = handler;
}

async function request(method, path, body) {
  const token = tokenStore.get();
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let response;
  try {
    response = await fetch(`/api/v1${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError('The server cannot be reached. Check your connection and try again.', 0);
  }

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    // A proxy or gateway can answer with HTML. The status code still says enough.
  }

  if (response.ok) return data;
  if (response.status === 401 && token) {
    onSessionExpired();
    throw new ApiError('Your session has ended. Sign in again.', 401);
  }
  throw new ApiError(
    data?.detail ?? 'The server could not complete the request. Try again in a minute.',
    response.status,
    data?.errors,
  );
}

function query(params) {
  const filled = Object.entries(params).filter(([, value]) => value !== '' && value != null);
  return filled.length ? `?${new URLSearchParams(filled)}` : '';
}

export const api = {
  login: (credentials) => request('POST', '/auth/login', credentials),
  register: (details) => request('POST', '/auth/register', details),
  me: () => request('GET', '/users/me'),

  users: (page) => request('GET', `/users${query({ page })}`),
  agents: () => request('GET', '/users/agents'),
  changeRole: (id, role) => request('PATCH', `/users/${id}/role`, { role }),
  setUserActive: (id, active) => request('PATCH', `/users/${id}/active`, { active }),

  categories: () => request('GET', '/categories'),
  allCategories: () => request('GET', '/categories/all'),
  addCategory: (category) => request('POST', '/categories', category),
  setCategoryActive: (id, active) => request('PATCH', `/categories/${id}`, { active }),

  tickets: (filters) => request('GET', `/tickets${query(filters)}`),
  ticket: (id) => request('GET', `/tickets/${id}`),
  createTicket: (ticket) => request('POST', '/tickets', ticket),
  changeStatus: (id, status) => request('PATCH', `/tickets/${id}/status`, { status }),
  changePriority: (id, priority) => request('PATCH', `/tickets/${id}/priority`, { priority }),
  assign: (id, assigneeId) => request('PATCH', `/tickets/${id}/assignee`, { assigneeId }),
  history: (id) => request('GET', `/tickets/${id}/history`),
  comments: (id) => request('GET', `/tickets/${id}/comments`),
  addComment: (id, comment) => request('POST', `/tickets/${id}/comments`, comment),

  aiStatus: (ticketId) => request('GET', `/tickets/${ticketId}/ai-suggestions`),
  suggest: (ticketId) => request('POST', `/tickets/${ticketId}/ai-suggestions`),
  acceptSuggestion: (id, values) => request('POST', `/ai-suggestions/${id}/accept`, values),
  rejectSuggestion: (id) => request('POST', `/ai-suggestions/${id}/reject`),

  dashboard: () => request('GET', '/dashboard/summary'),
};
