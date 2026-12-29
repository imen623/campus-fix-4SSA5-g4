import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getAccessToken } from './auth';
import { ApiError } from './api';
import { eventApi, eventErrorMessage, toEvenementRequest, type EvenementForm } from './eventApi';

vi.mock('./auth', () => ({ getAccessToken: vi.fn() }));

const form: EvenementForm = {
  titre: '  Hackathon  ', description: '', dateDebut: '2027-04-10T09:00', dateFin: '2027-04-10T12:00',
  salleId: '', organisateurId: '5', capaciteMax: '40',
};

describe('service Event', () => {
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(() => {
    vi.mocked(getAccessToken).mockResolvedValue('jeton-test');
    fetchMock.mockReset().mockImplementation(async () => new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => { vi.unstubAllGlobals(); });

  it.each([
    ['list', () => eventApi.list(), undefined, '/event/api/events'],
    ['create', () => eventApi.create(toEvenementRequest(form)), 'POST', '/event/api/events'],
    ['update', () => eventApi.update(3, toEvenementRequest(form)), 'PUT', '/event/api/events/3'],
    ['remove', () => eventApi.remove(3), 'DELETE', '/event/api/events/3'],
    ['publish', () => eventApi.publish(3), 'PATCH', '/event/api/events/3/publish'],
    ['cancel', () => eventApi.cancel(3), 'PATCH', '/event/api/events/3/cancel'],
    ['listParticipants', () => eventApi.listParticipants(3), undefined, '/event/api/events/3/registrations'],
    ['listByUser', () => eventApi.listByUser(7), undefined, '/event/api/events/users/7/registrations'],
    ['register', () => eventApi.register(3, 7), 'POST', '/event/api/events/3/registrations'],
    ['unregister', () => eventApi.unregister(3, 7), 'DELETE', '/event/api/events/3/registrations/7'],
  ])('%s appelle le bon endpoint via la Gateway avec le jeton', async (_name, call, method, path) => {
    await call();
    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/backend' + path);
    expect(options?.method).toBe(method);
    expect(new Headers(options?.headers).get('Authorization')).toBe('Bearer jeton-test');
  });

  it('prépare le corps attendu par le service', () => {
    expect(toEvenementRequest(form)).toEqual({
      titre: 'Hackathon', description: null, dateDebut: '2027-04-10T09:00:00', dateFin: '2027-04-10T12:00:00',
      salleId: null, organisateurId: 5, capaciteMax: 40,
    });
    expect(toEvenementRequest({ ...form, salleId: '1' }).salleId).toBe(1);
  });

  it.each([
    [{ titre: ' ' }, 'Le titre est obligatoire.'],
    [{ dateFin: '2027-04-10T09:00' }, 'La date de fin doit être postérieure'],
    [{ capaciteMax: '0' }, 'Capacité maximale'],
    [{ salleId: 'B12' }, 'Salle'],
    [{ organisateurId: '' }, 'Organisateur'],
  ])('refuse un formulaire invalide : %o', (change, message) => {
    expect(() => toEvenementRequest({ ...form, ...change })).toThrow(message);
  });

  it('affiche le message du service et les champs refusés', () => {
    expect(eventErrorMessage(new ApiError('La salle 1 n\'est pas disponible', 409))).toBe('La salle 1 n\'est pas disponible');
    expect(eventErrorMessage(new ApiError('Échec de validation', 400, { errors: { titre: 'Le titre est obligatoire' } })))
      .toBe('Échec de validation : Le titre est obligatoire');
  });
});
