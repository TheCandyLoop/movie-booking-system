const BASE = import.meta.env.VITE_API_URL || '/api';

async function request(path, options = {}) {
  const res = await fetch(BASE + path, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  const text = await res.text();
  const body = text ? JSON.parse(text) : null;
  if (!res.ok) throw new Error(body?.message || `Request failed (${res.status})`);
  return body;
}

export const api = {
  movies: () => request('/movies'),
  shows: (movieId) => request(`/movies/${movieId}/shows`),
  seats: (showId) => request(`/shows/${showId}/seats`),
  lock: (showId, seats) =>
    request(`/shows/${showId}/lock`, { method: 'POST', body: JSON.stringify({ seats }) }),
  unlock: (showId, seats, lockToken) =>
    request(`/shows/${showId}/unlock`, { method: 'POST', body: JSON.stringify({ seats, lockToken }) }),
  book: (showId, seats, lockToken, email) =>
    request(`/shows/${showId}/book`, { method: 'POST', body: JSON.stringify({ seats, lockToken, email }) }),
};
