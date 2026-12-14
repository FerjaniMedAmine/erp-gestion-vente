export async function api(path, {method = 'GET', body, token} = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch('/api/' + path, {
    method, headers, body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    const detail = await response.json().catch(() => ({}));
    const fallback = {401: 'Connectez-vous pour continuer.', 403: 'Accès réservé.'};
    const error = new Error(detail.message || fallback[response.status] || 'La demande a échoué.');
    error.status = response.status;
    throw error;
  }
  return response.json();
}

export function formValues(event) {
  return Object.fromEntries(new FormData(event.currentTarget));
}

export function money(amount, currency) {
  return new Intl.NumberFormat('fr-FR', {style: 'currency', currency}).format(amount);
}
