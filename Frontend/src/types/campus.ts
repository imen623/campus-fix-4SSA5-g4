export type UserRole =
  | 'ETUDIANT'
  | 'TECHNICIEN'
  | 'RESPONSABLE_MAINTENANCE'
  | 'RESPONSABLE_EVENEMENT'
  | 'GESTIONNAIRE_OBJETS_TROUVES'
  | 'ADMIN'
  | 'GESTIONNAIRE_PARKING'
  | 'SANS_ROLE';

export type UserStatus = 'Actif' | 'Inactif' | 'Suspendu';

export interface User {
  id: string;
  keycloakId?: string;
  profil?: { id?: number; telephone?: string | null; departement?: string | null; numeroEtudiant?: string | null; niveau?: string | null } | null;
  prenom: string;
  nom: string;
  username: string;
  email: string;
  role: UserRole;
  statut: UserStatus;
  telephone: string;
  departement: string;
  numeroEtudiant?: string;
  niveau?: string;
}

export type ResourceType = 'Salle' | 'Équipement';
export type ResourceStatus = 'Disponible' | 'Occupée' | 'En maintenance' | 'Hors service';

export interface Resource {
  id: string;
  codeInventaire: string;
  nom: string;
  type: ResourceType;
  categorie: string;
  description: string;
  localisation: string;
  capacite: number;
  statut: ResourceStatus;
}

export type ReservationStatus = 'En attente' | 'Confirmée' | 'Refusée' | 'Annulée';

export interface Reservation {
  id: string;
  resourceIds: string[];
  userId: string;
  dateDebut: string;
  dateFin: string;
  motif: string;
  statut: ReservationStatus;
  eventId?: string;
}

export type TicketCategory = 'Réseau' | 'Équipement' | 'Électricité' | 'Plomberie';
export type TicketPriority = 'Faible' | 'Moyenne' | 'Élevée' | 'Urgente';
export type TicketStatus = 'Ouvert' | 'Affecté' | 'En cours' | 'Résolu' | 'Fermé' | 'Annulé';

export interface TicketComment {
  id: string;
  auteurId: string;
  contenu: string;
  date: string;
}

export interface Ticket {
  id: string;
  reference: string;
  titre: string;
  description: string;
  categorie: TicketCategory;
  priorite: TicketPriority;
  statut: TicketStatus;
  resourceId: string;
  createurId: string;
  technicienId?: string;
  dateCreation: string;
  commentaires: TicketComment[];
}

export type InterventionStatus = 'Planifiée' | 'En cours' | 'Terminée' | 'Annulée';

export interface Intervention {
  id: string;
  reference: string;
  ticketId: string;
  description: string;
  resourceId: string;
  demandeurId: string;
  technicienId: string;
  datePlanifiee: string;
  dateDebut?: string;
  dateFin?: string;
  statut: InterventionStatus;
}

export type ConformityResult = 'Conforme' | 'Non conforme' | 'À vérifier';

export interface InspectionLine {
  id: string;
  elementId: string;
  codeId: string;
  valeur: string;
  conformite: ConformityResult;
  remarque: string;
}

export interface Inspection {
  id: string;
  interventionId: string;
  date: string;
  description: string;
  resultat: ConformityResult;
  lignes: InspectionLine[];
}

export interface RefElement {
  id: string;
  description: string;
}

export interface RefCode {
  id: string;
  valeur: string;
  description: string;
}

export interface Rapport {
  id: string;
  interventionId: string;
  dateRapport: string;
  travauxEffectues: string;
  resultat: string;
  remarques: string;
}

export interface Club {
  id: string;
  nom: string;
  description: string;
}

export type EventStatus = 'Brouillon' | 'Publié' | 'Annulé';

export interface CampusEvent {
  id: string;
  titre: string;
  description: string;
  clubId: string;
  organisateurId: string;
  dateDebut: string;
  dateFin: string;
  resourceId: string;
  capaciteMax: number;
  statut: EventStatus;
  image?: string;
}

export type ParticipationStatus = 'Confirmée' | 'Annulée';

export interface EventParticipant {
  id: string;
  eventId: string;
  userId: string;
  dateInscription: string;
  statut: ParticipationStatus;
}

export type FormationCategory = 'Soft skills' | 'Outils' | 'Langues';
export type FormationLevel = 'Débutant' | 'Intermédiaire' | 'Avancé';
export type FormationStatus = 'Active' | 'Archivée';

export interface Formation {
  id: string;
  titre: string;
  description: string;
  categorie: FormationCategory;
  niveau: FormationLevel;
  dureeHeures: number;
  statut: FormationStatus;
}

export type SessionMode = 'Présentiel' | 'En ligne';
export type SessionStatus = 'Planifiée' | 'En cours' | 'Terminée' | 'Annulée';

export interface SessionFormation {
  id: string;
  formationId: string;
  dateDebut: string;
  dateFin: string;
  heureDebut: string;
  heureFin: string;
  formateurId: string;
  resourceId: string;
  eventId?: string;
  mode: SessionMode;
  capaciteMax: number;
  statut: SessionStatus;
}

export interface InscriptionFormation {
  id: string;
  sessionId: string;
  userId: string;
  dateInscription: string;
  statut: 'Confirmée' | 'Annulée';
}

export type AttendanceStatus = 'Présent' | 'Absent' | 'Retard' | 'Excusé';

export interface PresenceLigne {
  id: string;
  sessionId: string;
  dateSeance: string;
  userId: string;
  statut: AttendanceStatus;
  remarque: string;
}

export type LostType = 'Perdu' | 'Trouvé';
export type LostItemStatus = 'En recherche' | 'Disponible' | 'Réclamé' | 'Restitué' | 'Fermé' | 'Archivé';
export type ClaimStatus = 'En attente' | 'Acceptée' | 'Rejetée';

export interface LostItem {
  id: string;
  titre: string;
  description: string;
  categorie: string;
  typeDeclaration: LostType;
  lieu: string;
  date: string;
  resourceId?: string;
  eventId?: string;
  image?: string;
  auteurId: string;
  statut: LostItemStatus;
}

export interface LostClaim {
  id: string;
  itemId: string;
  userId: string;
  message: string;
  date: string;
  statut: ClaimStatus;
}

export type ModuleKey =
  | 'dashboard'
  | 'users'
  | 'maintenance'
  | 'interventions'
  | 'resources'
  | 'events'
  | 'trainings'
  | 'lostfound'
  | 'green-campus';

export interface EnergyReading {
  date: string; // YYYY-MM-DD
  eventTitle: string;
  roomName: string;
  equipmentName: string;
  consumptionKwh: number;
  thresholdKwh: number;
}

export interface AnalyzedEnergyRow extends EnergyReading {
  id: string;
  deltaKwh: number;
  ratioPct: number;
  exceeded: boolean;
}

export interface EnergyHistoryDay {
  date: string; // YYYY-MM-DD
  label: string; // JJ/MM
  fullLabel: string; // ex: lun. 14 déc.
  totalConsumptionKwh: number;
  totalThresholdKwh: number;
  eventCount: number;
  equipmentCount: number;
  alertCount: number;
  hasAlert: boolean;
}

export type PublicPage = 'landing' | 'login' | 'register';
