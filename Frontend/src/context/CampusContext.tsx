import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type {
  CampusEvent, Club, EventParticipant, Formation, InscriptionFormation, Inspection, Intervention,
  LostClaim, LostItem, ModuleKey, PresenceLigne, PublicPage, Rapport, RefCode, RefElement,
  Reservation, Resource, SessionFormation, Ticket, User, UserRole,
} from '../types/campus';
import { keycloak, initializeAuth, readIdentity, readRoles, login, logout, register, openAccount } from '../lib/auth';
import { apiRequest, ApiError } from '../lib/api';
import { getCurrentUser, listUsers, toUserView } from '../lib/userApi';

export interface ToastMessage { id: string; type: 'success' | 'error' | 'info'; text: string }
type Setter<T> = React.Dispatch<React.SetStateAction<T[]>>;

interface CampusContextValue {
  theme: 'light' | 'dark'; toggleTheme(): void;
  authLoading: boolean; authError: string | null; authSubject: string;
  isAuthenticated: boolean; currentUser: User; profile: User | null; roles: UserRole[];
  hasRole(...requested: UserRole[]): boolean; allowedModules: ModuleKey[];
  login(): Promise<void>; register(): Promise<void>; logout(): Promise<void>; openAccount(): Promise<void>;
  publicPage: PublicPage; setPublicPage(page: PublicPage): void;
  activeModule: ModuleKey; setActiveModule(module: ModuleKey): void;
  requestedTab: string | null; setRequestedTab(tab: string | null): void;
  focusedRecordId: string | null; setFocusedRecordId(id: string | null): void;
  navigateToModule(module: ModuleKey, tab?: string, id?: string): void;
  toast: ToastMessage | null; showToast(type: ToastMessage['type'], text: string): void; clearToast(): void;
  profileLoading: boolean; profileError: string | null;
  dataLoading: boolean; dataErrors: Record<string, string>;
  reloadProfile(): Promise<void>; refreshData(): Promise<void>;
  users: User[]; setUsers: Setter<User>;
  interventions: Intervention[]; setInterventions: Setter<Intervention>;
  resources: Resource[]; setResources: Setter<Resource>;
  reservations: Reservation[]; setReservations: Setter<Reservation>;
  tickets: Ticket[]; setTickets: Setter<Ticket>;
  inspections: Inspection[]; setInspections: Setter<Inspection>;
  refElements: RefElement[]; setRefElements: Setter<RefElement>;
  refCodes: RefCode[]; setRefCodes: Setter<RefCode>;
  rapports: Rapport[]; setRapports: Setter<Rapport>;
  clubs: Club[]; setClubs: Setter<Club>;
  events: CampusEvent[]; setEvents: Setter<CampusEvent>;
  eventParticipants: EventParticipant[]; setEventParticipants: Setter<EventParticipant>;
  formations: Formation[]; setFormations: Setter<Formation>;
  sessions: SessionFormation[]; setSessions: Setter<SessionFormation>;
  inscriptions: InscriptionFormation[]; setInscriptions: Setter<InscriptionFormation>;
  presences: PresenceLigne[]; setPresences: Setter<PresenceLigne>;
  lostItems: LostItem[]; setLostItems: Setter<LostItem>;
  lostClaims: LostClaim[]; setLostClaims: Setter<LostClaim>;
  getUserName(id?: string): string; getResourceName(id?: string): string;
  getClubName(id?: string): string; getEventTitle(id?: string): string;
}

export const ROLE_ALLOWED_MODULES: Record<UserRole, ModuleKey[]> = {
  ETUDIANT: ['dashboard', 'users', 'maintenance', 'resources', 'events', 'trainings', 'lostfound'],
  TECHNICIEN: ['dashboard', 'users', 'maintenance', 'interventions', 'resources'],
  RESPONSABLE_MAINTENANCE: ['dashboard', 'users', 'maintenance', 'interventions', 'resources', 'green-campus'],
  RESPONSABLE_EVENEMENT: ['dashboard', 'users', 'resources', 'events', 'trainings'],
  GESTIONNAIRE_PARKING: ['dashboard', 'users', 'resources'],
  GESTIONNAIRE_OBJETS_TROUVES: ['dashboard', 'users', 'lostfound'],
  ADMIN: ['dashboard', 'users', 'maintenance', 'interventions', 'resources', 'events', 'trainings', 'lostfound', 'green-campus'],
  SANS_ROLE: ['dashboard', 'users'],
};

const CampusContext = createContext<CampusContextValue | null>(null);
const messageOf = (error: unknown) => error instanceof Error ? error.message : 'Le service ne répond pas.';
const interventionStatuses: Record<string, Intervention['statut']> = {
  PLANIFIEE: 'Planifiée', EN_COURS: 'En cours', TERMINEE: 'Terminée', ANNULEE: 'Annulée',
};

interface DashboardIntervention {
  id: number; signalementId: number; equipementId: number; demandeurId: number;
  technicienAffecteId: number | null; description: string; datePlanifiee: string;
  dateDebut?: string; dateFin?: string; statut: string;
}

export function CampusProvider({ children }: { children: React.ReactNode }) {
  const [theme, setTheme] = useState<'light' | 'dark'>(() => {
    try { return localStorage.getItem('campusfix-theme') === 'dark' ? 'dark' : 'light'; } catch { return 'light'; }
  });
  const [authLoading, setAuthLoading] = useState(true);
  const [authError, setAuthError] = useState<string | null>(null);
  const [isAuthenticated, setAuthenticated] = useState(false);
  const [identity, setIdentity] = useState<User>(() => readIdentity());
  const [roles, setRoles] = useState<UserRole[]>([]);
  const [profile, setProfile] = useState<User | null>(null);
  const [profileLoading, setProfileLoading] = useState(false);
  const [profileError, setProfileError] = useState<string | null>(null);
  const [dataLoading, setDataLoading] = useState(false);
  const [dataErrors, setDataErrors] = useState<Record<string, string>>({});
  const [users, setUsers] = useState<User[]>([]);
  const [interventions, setInterventions] = useState<Intervention[]>([]);
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [resources, setResources] = useState<Resource[]>([]);
  const [publicPage, setPublicPage] = useState<PublicPage>('landing');
  const [activeModule, setActiveModule] = useState<ModuleKey>('dashboard');
  const [requestedTab, setRequestedTab] = useState<string | null>(null);
  const [focusedRecordId, setFocusedRecordId] = useState<string | null>(null);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const currentUser = profile || identity;
  const hasRole = useCallback((...requested: UserRole[]) => requested.some((role) => roles.includes(role)), [roles]);
  const allowedModules = useMemo(() => Array.from(new Set<ModuleKey>([
    'dashboard', 'users', ...roles.flatMap((role) => ROLE_ALLOWED_MODULES[role] || []),
  ])), [roles]);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', theme === 'dark');
    try { localStorage.setItem('campusfix-theme', theme); } catch { /* Préférence facultative. */ }
  }, [theme]);

  useEffect(() => {
    let mounted = true;
    const syncSession = () => {
      if (!mounted) return;
      setAuthenticated(Boolean(keycloak.authenticated));
      setIdentity(readIdentity());
      setRoles(readRoles());
      setAuthError(null);
    };
    keycloak.onAuthSuccess = syncSession;
    keycloak.onAuthRefreshSuccess = syncSession;
    keycloak.onAuthLogout = () => {
      if (!mounted) return;
      setAuthenticated(false); setRoles([]); setProfile(null);
      setUsers([]); setInterventions([]); setDataErrors({}); setProfileError(null);
      setTickets([]); setResources([]);
      setActiveModule('dashboard'); setPublicPage('login'); setDataLoading(false);
    };
    keycloak.onTokenExpired = () => { keycloak.updateToken(30).catch(() => keycloak.clearToken()); };
    initializeAuth().then(syncSession).catch(() => {
      if (mounted) setAuthError('Connexion Keycloak indisponible. Démarrez Keycloak sur le port 8180 et importez le client campusfix-frontend.');
    }).finally(() => { if (mounted) setAuthLoading(false); });
    return () => { mounted = false; };
  }, []);

  const reloadProfile = useCallback(async () => {
    if (!keycloak.authenticated) return;
    const subject = keycloak.subject;
    setProfileLoading(true);
    try {
      const result = await getCurrentUser();
      if (keycloak.authenticated && keycloak.subject === subject) {
        setProfile(toUserView(result)); setProfileError(null);
      }
    } catch (error) {
      if (keycloak.subject === subject) {
        setProfile(null);
        setProfileError(error instanceof ApiError && error.status === 404
          ? 'Aucun profil User n’est lié à ce compte Keycloak. Un administrateur doit renseigner son keycloakId.'
          : messageOf(error));
      }
    } finally { setProfileLoading(false); }
  }, []);

  const refreshData = useCallback(async () => {
    if (!keycloak.authenticated) return;
    const subject = keycloak.subject;
    const currentRoles = readRoles();
    setDataLoading(true);
    const canReadInterventions = currentRoles.some((role) => ['ADMIN', 'TECHNICIEN', 'RESPONSABLE_MAINTENANCE'].includes(role));
    const results = await Promise.allSettled([
      reloadProfile(),
      currentRoles.includes('ADMIN') ? listUsers() : Promise.resolve(null),
      canReadInterventions ? apiRequest<DashboardIntervention[]>('/intervention/api/interventions') : Promise.resolve(null),
    ]);
    if (!keycloak.authenticated || keycloak.subject !== subject) return;
    const errors: Record<string, string> = {};
    const directory = results[1];
    if (directory.status === 'fulfilled') {
      if (directory.value) setUsers(directory.value.map(toUserView));
      else setUsers([]);
    } else { setUsers([]); errors.users = messageOf(directory.reason); }
    const requests = results[2];
    if (requests.status === 'fulfilled') {
      setInterventions((requests.value || []).map((item) => ({
        id: String(item.id), reference: '#' + item.id, ticketId: String(item.signalementId),
        resourceId: String(item.equipementId), demandeurId: String(item.demandeurId),
        technicienId: item.technicienAffecteId == null ? '' : String(item.technicienAffecteId),
        description: item.description, datePlanifiee: item.datePlanifiee, dateDebut: item.dateDebut,
        dateFin: item.dateFin, statut: interventionStatuses[item.statut] || item.statut as Intervention['statut'],
      })));
    } else { setInterventions([]); errors.interventions = messageOf(requests.reason); }
    setDataErrors(errors); setDataLoading(false);
  }, [reloadProfile]);

  const roleKey = roles.join('|');
  useEffect(() => { if (isAuthenticated) void refreshData(); }, [isAuthenticated, roleKey, refreshData]);
  useEffect(() => {
    if (!allowedModules.includes(activeModule)) setActiveModule('dashboard');
  }, [allowedModules, activeModule]);

  const showToast = useCallback((type: ToastMessage['type'], text: string) => {
    const id = String(Date.now());
    setToast({ id, type, text });
    window.setTimeout(() => setToast((current) => current?.id === id ? null : current), 5000);
  }, []);
  const unavailable = useCallback(() => showToast('info', 'Ce service sera raccordé par son responsable.'), [showToast]);
  const navigateToModule = (module: ModuleKey, tab?: string, id?: string) => {
    setActiveModule(allowedModules.includes(module) ? module : 'dashboard');
    setRequestedTab(tab ?? null); setFocusedRecordId(id ?? null);
  };
  const handleLogout = async () => {
    setProfile(null); setUsers([]); setInterventions([]);
    setTickets([]); setResources([]);
    await logout();
  };

  return <CampusContext.Provider value={{
    theme, toggleTheme: () => setTheme((previous) => previous === 'light' ? 'dark' : 'light'),
    authLoading, authError, authSubject: identity.keycloakId || '',
    isAuthenticated, currentUser, profile, roles, hasRole, allowedModules,
    login, register, logout: handleLogout, openAccount,
    publicPage, setPublicPage, activeModule, setActiveModule, requestedTab, setRequestedTab,
    focusedRecordId, setFocusedRecordId, navigateToModule,
    toast, showToast, clearToast: () => setToast(null),
    profileLoading, profileError, dataLoading, dataErrors, reloadProfile, refreshData,
    users, setUsers, interventions, setInterventions,
    resources, setResources, reservations: [], setReservations: unavailable,
    tickets, setTickets, inspections: [], setInspections: unavailable,
    refElements: [], setRefElements: unavailable, refCodes: [], setRefCodes: unavailable,
    rapports: [], setRapports: unavailable, clubs: [], setClubs: unavailable,
    events: [], setEvents: unavailable, eventParticipants: [], setEventParticipants: unavailable,
    formations: [], setFormations: unavailable, sessions: [], setSessions: unavailable,
    inscriptions: [], setInscriptions: unavailable, presences: [], setPresences: unavailable,
    lostItems: [], setLostItems: unavailable, lostClaims: [], setLostClaims: unavailable,
    getUserName: (id) => {
      if (!id) return 'Non affecté';
      const found = [currentUser, ...users].find((item) => item.id === id);
      return found ? (found.prenom + ' ' + found.nom).trim() : 'Utilisateur #' + id;
    },
    getResourceName: (id) => resources.find((item) => item.id === id)?.nom || (id ? 'Ressource #' + id : 'Non précisé'),
    getClubName: (id) => id ? 'Club #' + id : 'Non précisé',
    getEventTitle: (id) => id ? 'Événement #' + id : 'Aucun',
  }}>{children}</CampusContext.Provider>;
}

export function useCampus() {
  const context = useContext(CampusContext);
  if (!context) throw new Error('useCampus doit être utilisé dans CampusProvider');
  return context;
}
