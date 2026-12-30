import { getAccessToken } from './auth';

export class ApiError extends Error {
  constructor(message: string, public readonly status: number, public readonly details?: unknown) {
    super(message);
    this.name = 'ApiError';
  }
}

export type ApiOptions = Omit<RequestInit, 'body'> & { body?: unknown };
const baseUrl = (import.meta.env.VITE_API_BASE_URL || '/backend').replace(/\/$/, '');

function apiUrl(path: string): string {
  if (!/^\/(intervention|maintenance|user|greencampus|training-workshop|event|room-resource|lost-found)\//.test(path)) {
    throw new Error('Chemin de service non autorisé.');
  }
  return baseUrl + path;
}

async function responseError(response: Response): Promise<ApiError> {
  let details: unknown;
  try {
    details = await response.json();
  } catch {
    details = undefined;
  }
  const problem = details as { detail?: string; message?: string; error?: string; errors?: unknown } | undefined;
  const fallback: Record<number, string> = {
    400: 'Les données envoyées sont invalides.',
    401: 'Votre session est expirée ou le jeton est refusé. Reconnectez-vous.',
    403: 'Votre rôle ne permet pas cette opération.',
    404: 'La ressource demandée est introuvable.',
    409: 'Cette opération entre en conflit avec les données existantes.',
    502: 'Un service nécessaire ne répond pas correctement.',
    503: 'Le service est temporairement indisponible.',
  };
  const message = problem?.detail || problem?.message || fallback[response.status] ||
    problem?.error || 'Erreur du service (' + response.status + ').';
  return new ApiError(message, response.status, details);
}

export async function apiFetch(path: string, options: RequestInit = {}): Promise<Response> {
  const url = apiUrl(path);
  const token = await getAccessToken();
  const headers = new Headers(options.headers);
  if (!headers.has('Accept')) headers.set('Accept', 'application/json');
  headers.set('Authorization', 'Bearer ' + token);
  let response: Response;
  try {
    response = await fetch(url, { ...options, headers, credentials: 'same-origin' });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiError('Connexion impossible. Vérifiez que la Gateway et le microservice sont démarrés.', 0);
  }
  if (!response.ok) throw await responseError(response);
  return response;
}

function requestOptions(options: ApiOptions): RequestInit {
  const { body, ...rest } = options;
  if (body === undefined || body === null) return rest;
  if (body instanceof FormData || body instanceof Blob || typeof body === 'string' ||
      body instanceof URLSearchParams || body instanceof ArrayBuffer) {
    return { ...rest, body: body as BodyInit };
  }
  const headers = new Headers(rest.headers);
  if (!headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  return { ...rest, headers, body: JSON.stringify(body) };
}

export async function apiRequest<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const response = await apiFetch(path, requestOptions(options));
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  if (!text) return undefined as T;
  try {
    return JSON.parse(text) as T;
  } catch {
    throw new ApiError('Le service a renvoyé une réponse JSON invalide.', response.status);
  }
}

export async function apiBlob(path: string, options: ApiOptions = {}): Promise<Blob> {
  return (await apiFetch(path, requestOptions(options))).blob();
}
