import {
  CampusEvent,
  Club,
  EventParticipant,
  Formation,
  InscriptionFormation,
  Inspection,
  Intervention,
  LostClaim,
  LostItem,
  PresenceLigne,
  Rapport,
  RefCode,
  RefElement,
  Reservation,
  Resource,
  SessionFormation,
  Ticket,
  User,
  UserRole,
} from '../types/campus';

export const ROLE_LABELS: Record<UserRole, string> = {
  GESTIONNAIRE_PARKING: 'Gestionnaire parking',
  SANS_ROLE: 'Aucun r?le m?tier attribu?',
  ETUDIANT: 'Étudiant',
  TECHNICIEN: 'Technicien',
  RESPONSABLE_MAINTENANCE: 'Responsable maintenance',
  RESPONSABLE_EVENEMENT: 'Responsable événement',
  GESTIONNAIRE_OBJETS_TROUVES: 'Gestionnaire objets trouvés',
  ADMIN: 'Administrateur',
};

export const ROLE_DESCRIPTIONS: Record<UserRole, string> = {
  GESTIONNAIRE_PARKING: 'Gestion du parking du campus.',
  SANS_ROLE: 'Votre compte doit recevoir un r?le m?tier dans Keycloak.',
  ETUDIANT: 'Signalement de pannes, réservations personnelles, événements, formations et objets perdus.',
  TECHNICIEN: 'Suivi des tickets affectés, exécution des interventions, planning et contrôles qualité.',
  RESPONSABLE_MAINTENANCE: 'Supervision des tickets, affectation des techniciens, référentiels et parc de salles.',
  RESPONSABLE_EVENEMENT: 'Pilotage des clubs, événements, inscriptions, formations et feuilles de présence.',
  GESTIONNAIRE_OBJETS_TROUVES: 'Enregistrement des objets, vérification et traitement des réclamations.',
  ADMIN: 'Accès complet à l’ensemble des microservices, utilisateurs, rôles et statuts.',
};

export const HERO_CAMPUS_IMAGE = '/src/assets/images/hero_campus_fix_1796464212001.jpg';
export const EVENT_ROBOTICS_IMAGE = '/src/assets/images/event_robotics_workshop_1796464214207.jpg';


export const INITIAL_USERS: User[] = [];
export const INITIAL_RESOURCES: Resource[] = [];
export const INITIAL_TICKETS: Ticket[] = [];
export const INITIAL_REF_ELEMENTS: RefElement[] = [];
export const INITIAL_REF_CODES: RefCode[] = [];
export const INITIAL_INTERVENTIONS: Intervention[] = [];
export const INITIAL_INSPECTIONS: Inspection[] = [];
export const INITIAL_RAPPORTS: Rapport[] = [];
export const INITIAL_CLUBS: Club[] = [];
export const INITIAL_EVENTS: CampusEvent[] = [];
export const INITIAL_EVENT_PARTICIPANTS: EventParticipant[] = [];
export const INITIAL_RESERVATIONS: Reservation[] = [];
export const INITIAL_FORMATIONS: Formation[] = [];
export const INITIAL_SESSIONS: SessionFormation[] = [];
export const INITIAL_INSCRIPTIONS_FORMATION: InscriptionFormation[] = [];
export const INITIAL_PRESENCES: PresenceLigne[] = [];
export const INITIAL_LOST_ITEMS: LostItem[] = [];
export const INITIAL_LOST_CLAIMS: LostClaim[] = [];
