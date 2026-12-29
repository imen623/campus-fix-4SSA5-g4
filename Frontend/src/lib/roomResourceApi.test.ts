import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getAccessToken } from './auth';
import { ApiError } from './api';
import {
  roomResourceApi,
  roomResourceErrorMessage,
  toReservationRequest,
  toRessourceRequest,
  type ReservationForm,
  type RessourceForm,
} from './roomResourceApi';

vi.mock('./auth', () => ({ getAccessToken: vi.fn() }));

const ressourceForm: RessourceForm = {
  nom: '  Amphi A  ',
  type: 'SALLE',
  categorie: 'Amphithéâtre',
  description: '',
  localisation: 'Bloc A',
  capacite: '120',
  codeInventaire: '',
  statut: 'ACTIVE',
};

const reservationForm: ReservationForm = {
  dateDebut: '2027-05-10T09:00',
  dateFin: '2027-05-10T11:00',
  motif: '  Réunion projet  ',
  userId: '5',
  eventId: '',
  ressourceIds: [1, 2],
};

describe('service Room & Resource', () => {
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(() => {
    vi.mocked(getAccessToken).mockResolvedValue('jeton-test');
    fetchMock.mockReset().mockImplementation(async () => new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it.each([
    ['listRessources', () => roomResourceApi.listRessources(), undefined, '/room-resource/api/ressources'],
    ['createRessource', () => roomResourceApi.createRessource(toRessourceRequest(ressourceForm)), 'POST', '/room-resource/api/ressources'],
    ['updateRessource', () => roomResourceApi.updateRessource(4, toRessourceRequest(ressourceForm)), 'PUT', '/room-resource/api/ressources/4'],
    ['deleteRessource', () => roomResourceApi.deleteRessource(4), 'DELETE', '/room-resource/api/ressources/4'],
    ['updateRessourceStatus', () => roomResourceApi.updateRessourceStatus(4, 'EN_MAINTENANCE'), 'PATCH', '/room-resource/api/ressources/4/statut?statut=EN_MAINTENANCE'],
    ['listAvailableRessources', () => roomResourceApi.listAvailableRessources('2027-05-10T09:00', '2027-05-10T11:00'), undefined, '/room-resource/api/ressources/disponibilite?debut=2027-05-10T09%3A00%3A00&fin=2027-05-10T11%3A00%3A00'],
    ['listReservations', () => roomResourceApi.listReservations(), undefined, '/room-resource/api/reservations'],
    ['listReservationsByUser', () => roomResourceApi.listReservationsByUser(5), undefined, '/room-resource/api/reservations/user/5'],
    ['createReservation', () => roomResourceApi.createReservation(toReservationRequest(reservationForm)), 'POST', '/room-resource/api/reservations'],
    ['updateReservationStatus', () => roomResourceApi.updateReservationStatus(7, 'CONFIRMEE'), 'PATCH', '/room-resource/api/reservations/7/statut'],
    ['cancelReservation', () => roomResourceApi.cancelReservation(7), 'DELETE', '/room-resource/api/reservations/7'],
    ['checkAvailability', () => roomResourceApi.checkAvailability(1, '2027-05-10T09:00', '2027-05-10T11:00'), undefined, '/room-resource/api/reservations/disponibilite?ressourceId=1&debut=2027-05-10T09%3A00%3A00&fin=2027-05-10T11%3A00%3A00'],
  ])('%s appelle le bon endpoint via la Gateway avec le jeton', async (_name, call, method, path) => {
    await call();
    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/backend' + path);
    expect(options?.method).toBe(method);
    expect(new Headers(options?.headers).get('Authorization')).toBe('Bearer jeton-test');
  });

  it('prépare les corps de requête attendus par le backend', () => {
    expect(toRessourceRequest(ressourceForm)).toEqual({
      nom: 'Amphi A',
      type: 'SALLE',
      categorie: 'Amphithéâtre',
      description: null,
      localisation: 'Bloc A',
      capacite: 120,
      codeInventaire: null,
      statut: 'ACTIVE',
    });
    expect(toReservationRequest(reservationForm)).toEqual({
      dateDebut: '2027-05-10T09:00:00',
      dateFin: '2027-05-10T11:00:00',
      motif: 'Réunion projet',
      userId: 5,
      eventId: null,
      ressourceIds: [1, 2],
    });
  });

  it.each([
    [{ nom: ' ' }, 'Le nom de la ressource est obligatoire.'],
    [{ categorie: '' }, 'La catégorie est obligatoire.'],
    [{ localisation: '' }, 'La localisation est obligatoire.'],
    [{ capacite: '0' }, 'Capacité'],
  ])('refuse un formulaire ressource invalide : %o', (change, message) => {
    expect(() => toRessourceRequest({ ...ressourceForm, ...change })).toThrow(message);
  });

  it.each([
    [{ ressourceIds: [] }, 'au moins une ressource'],
    [{ motif: '  ' }, 'motif'],
    [{ dateFin: '2027-05-10T09:00' }, 'strictement antérieure'],
    [{ userId: 'abc' }, 'Utilisateur'],
    [{ eventId: 'abc' }, 'Événement'],
  ])('refuse un formulaire réservation invalide : %o', (change, message) => {
    expect(() => toReservationRequest({ ...reservationForm, ...change })).toThrow(message);
  });

  it('n’exige pas d’identifiant utilisateur', () => {
    expect(toReservationRequest({ ...reservationForm, userId: '' }).userId).toBeUndefined();
  });

  it('affiche les messages de conflit et validationErrors renvoyés par GlobalExceptionHandler', () => {
    expect(roomResourceErrorMessage(new ApiError('Conflit détecté', 409))).toBe('Conflit détecté');
    expect(
      roomResourceErrorMessage(
        new ApiError('Erreur de validation', 400, {
          validationErrors: { capacite: 'La capacite doit etre un nombre strictement positif' },
        }),
      ),
    ).toBe('Erreur de validation : La capacite doit etre un nombre strictement positif');
  });
});
