import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  ArrowLeft,
  Calendar,
  List,
  Pencil,
  Plus,
  RefreshCw,
  Trash2,
  UserPlus,
} from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  CATEGORIE_LABELS,
  CategorieFormation,
  FormationRequest,
  FormationResponse,
  InscriptionResponse,
  MODE_SESSION_LABELS,
  ModeSession,
  NIVEAU_LABELS,
  NiveauFormation,
  PageResponse,
  PresenceResponse,
  STATUT_FORMATION_LABELS,
  STATUT_INSCRIPTION_LABELS,
  STATUT_PRESENCE_LABELS,
  STATUT_SESSION_LABELS,
  SessionRequest,
  SessionResponse,
  SessionStatsResponse,
  StatutFormation,
  StatutInscription,
  StatutPresence,
  StatutSession,
  parsePositiveId,
  trainingApi,
} from '../../lib/trainingApi';
import {
  ConfirmModal,
  EmptyState,
  Field,
  Modal,
  Pagination,
  SelectFilter,
  StatusBadge,
  TabBar,
  inputCls,
} from '../ui/CommonUI';

const CATEGORIES = Object.keys(CATEGORIE_LABELS) as CategorieFormation[];
const LEVELS = Object.keys(NIVEAU_LABELS) as NiveauFormation[];
const FORMATION_STATUSES = Object.keys(STATUT_FORMATION_LABELS) as StatutFormation[];
const SESSION_MODES = Object.keys(MODE_SESSION_LABELS) as ModeSession[];
const SESSION_STATUSES = Object.keys(STATUT_SESSION_LABELS) as StatutSession[];
const ATTENDANCE_STATUSES = Object.keys(STATUT_PRESENCE_LABELS) as StatutPresence[];
const FORMATIONS_PAGE_SIZE = 9;

const messageOf = (error: unknown) =>
  error instanceof Error ? error.message : 'Une erreur est survenue. Veuillez réessayer.';

const shortTime = (value?: string | null) => (value ? value.slice(0, 5) : '—');
const normalizeTime = (value: string) => (value.length === 5 ? `${value}:00` : value);
const formatDateTime = (value?: string | null) =>
  value ? value.replace('T', ' ').slice(0, 16) : '—';

const isAbortError = (error: unknown) =>
  error instanceof DOMException && error.name === 'AbortError';

const panelCls =
  'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl';
const secondaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium border border-slate-200 dark:border-slate-700 rounded-lg bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';
const primaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';

function ErrorAlert({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div
      role="alert"
      className="flex items-start justify-between gap-3 rounded-xl border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/50 px-4 py-3 text-sm text-rose-800 dark:text-rose-200"
    >
      <div className="flex items-start gap-2.5">
        <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" />
        <span>{message}</span>
      </div>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="text-xs font-medium underline shrink-0 cursor-pointer"
        >
          Réessayer
        </button>
      )}
    </div>
  );
}

type FormationFormState = {
  titre: string;
  description: string;
  categorie: CategorieFormation;
  niveau: NiveauFormation;
  dureeHeures: string;
  statut: StatutFormation;
};

type SessionFormState = {
  formationId: string;
  dateDebut: string;
  dateFin: string;
  heureDebut: string;
  heureFin: string;
  formateurId: string;
  formateurNom: string;
  salleId: string;
  eventId: string;
  mode: ModeSession;
  capaciteMax: string;
  statut: StatutSession;
};

type DraftAttendance = {
  statut: StatutPresence;
  remarque: string;
};

export function TrainingsModule() {
  const {
    profile,
    users,
    hasRole,
    showToast,
    requestedTab,
    setRequestedTab,
  } = useCampus();

  const isTrainingManager = hasRole('RESPONSABLE_EVENEMENT', 'ADMIN');
  const currentUserId = useMemo(() => {
    if (!profile?.id) return null;
    try {
      return parsePositiveId(profile.id, 'Utilisateur');
    } catch {
      return null;
    }
  }, [profile?.id]);

  const resolveUserName = useCallback(
    (userId: number) => {
      const found = [profile, ...users].find((u) => u && Number(u.id) === userId);
      if (!found) return `Utilisateur #${userId}`;
      const fullName = `${found.prenom} ${found.nom}`.trim();
      return fullName || found.username || `Utilisateur #${userId}`;
    },
    [profile, users],
  );

  const [activeTab, setActiveTab] = useState<string>('formations');
  const [sessionView, setSessionView] = useState<'list' | 'calendar'>('list');
  const [busy, setBusy] = useState(false);

  // Formations list (paginated + filtered)
  const [formationFilters, setFormationFilters] = useState<{
    categorie: CategorieFormation | '';
    niveau: NiveauFormation | '';
    statut: StatutFormation | '';
  }>({ categorie: '', niveau: '', statut: '' });
  const [formationPage, setFormationPage] = useState(1);
  const [formationsPage, setFormationsPage] = useState<PageResponse<FormationResponse> | null>(null);
  const [allFormations, setAllFormations] = useState<FormationResponse[]>([]);
  const [formationsLoading, setFormationsLoading] = useState(false);
  const [formationsError, setFormationsError] = useState('');

  // Sessions list
  const [sessions, setSessions] = useState<SessionResponse[]>([]);
  const [sessionsLoading, setSessionsLoading] = useState(false);
  const [sessionsError, setSessionsError] = useState('');

  // My inscriptions
  const [myInscriptions, setMyInscriptions] = useState<InscriptionResponse[]>([]);
  const [myInscriptionsLoading, setMyInscriptionsLoading] = useState(false);
  const [myInscriptionsError, setMyInscriptionsError] = useState('');

  // Manager inscriptions
  const [inscriptionFilterSessionId, setInscriptionFilterSessionId] = useState<string>('all');
  const [managedInscriptions, setManagedInscriptions] = useState<InscriptionResponse[]>([]);
  const [managedInscriptionsLoading, setManagedInscriptionsLoading] = useState(false);
  const [managedInscriptionsError, setManagedInscriptionsError] = useState('');

  // Detail states
  const [selectedFormation, setSelectedFormation] = useState<FormationResponse | null>(null);
  const [selectedFormationSessions, setSelectedFormationSessions] = useState<SessionResponse[]>([]);
  const [selectedFormationLoading, setSelectedFormationLoading] = useState(false);
  const [selectedFormationError, setSelectedFormationError] = useState('');

  const [selectedSession, setSelectedSession] = useState<SessionResponse | null>(null);
  const [selectedSessionStats, setSelectedSessionStats] = useState<SessionStatsResponse | null>(null);
  const [selectedSessionInscriptions, setSelectedSessionInscriptions] = useState<InscriptionResponse[]>([]);
  const [selectedSessionLoading, setSelectedSessionLoading] = useState(false);
  const [selectedSessionError, setSelectedSessionError] = useState('');

  // Formation modal
  const [frmOpen, setFrmOpen] = useState(false);
  const [editingFrm, setEditingFrm] = useState<FormationResponse | null>(null);
  const [frmForm, setFrmForm] = useState<FormationFormState>({
    titre: '',
    description: '',
    categorie: 'OUTILS',
    niveau: 'DEBUTANT',
    dureeHeures: '8',
    statut: 'ACTIVE',
  });
  const [frmError, setFrmError] = useState('');
  const [deleteFrm, setDeleteFrm] = useState<FormationResponse | null>(null);

  // Session modal
  const [sesOpen, setSesOpen] = useState(false);
  const [editingSes, setEditingSes] = useState<SessionResponse | null>(null);
  const [sesForm, setSesForm] = useState<SessionFormState>({
    formationId: '',
    dateDebut: '',
    dateFin: '',
    heureDebut: '09:00',
    heureFin: '12:00',
    formateurId: '',
    formateurNom: '',
    salleId: '',
    eventId: '',
    mode: 'PRESENTIEL',
    capaciteMax: '20',
    statut: 'PLANIFIEE',
  });
  const [sesError, setSesError] = useState('');
  const [deleteSes, setDeleteSes] = useState<SessionResponse | null>(null);

  // Inscription modals
  const [insOpen, setInsOpen] = useState(false);
  const [insForm, setInsForm] = useState({ sessionId: '', userId: '' });
  const [insError, setInsError] = useState('');
  const [cancelIns, setCancelIns] = useState<InscriptionResponse | null>(null);

  // Attendance tab
  const [attendanceSessionId, setAttendanceSessionId] = useState<string>('');
  const [attendanceDate, setAttendanceDate] = useState<string>('');
  const [attendanceInscriptions, setAttendanceInscriptions] = useState<InscriptionResponse[]>([]);
  const [attendancePresences, setAttendancePresences] = useState<PresenceResponse[]>([]);
  const [attendanceDrafts, setAttendanceDrafts] = useState<Record<number, DraftAttendance>>({});
  const [attendanceLoading, setAttendanceLoading] = useState(false);
  const [attendanceError, setAttendanceError] = useState('');

  // Presence edit/delete modals
  const [editingPresence, setEditingPresence] = useState<PresenceResponse | null>(null);
  const [presenceEditForm, setPresenceEditForm] = useState<{
    dateSeance: string;
    statut: StatutPresence;
    remarque: string;
  }>({ dateSeance: '', statut: 'PRESENT', remarque: '' });
  const [presenceEditError, setPresenceEditError] = useState('');
  const [deletePresence, setDeletePresence] = useState<PresenceResponse | null>(null);

  useEffect(() => {
    if (requestedTab) {
      const validTabs = [
        'formations',
        'sessions',
        'my-inscriptions',
        ...(isTrainingManager ? ['manage-inscriptions', 'attendance'] : []),
      ];
      if (validTabs.includes(requestedTab)) setActiveTab(requestedTab);
      setRequestedTab(null);
    }
  }, [requestedTab, isTrainingManager, setRequestedTab]);

  // --- Data loaders ---
  const loadFormations = useCallback(
    async (signal?: AbortSignal) => {
      setFormationsLoading(true);
      setFormationsError('');
      try {
        const page = await trainingApi.listFormations(
          {
            categorie: formationFilters.categorie || undefined,
            niveau: formationFilters.niveau || undefined,
            statut: formationFilters.statut || undefined,
            page: formationPage - 1,
            size: FORMATIONS_PAGE_SIZE,
            sort: 'id,desc',
          },
          signal,
        );
        if (!signal?.aborted) setFormationsPage(page);
      } catch (error) {
        if (!signal?.aborted && !isAbortError(error)) {
          setFormationsError(messageOf(error));
          setFormationsPage(null);
        }
      } finally {
        if (!signal?.aborted) setFormationsLoading(false);
      }
    },
    [formationFilters, formationPage],
  );

  const loadAllFormations = useCallback(async (signal?: AbortSignal) => {
    try {
      const page = await trainingApi.listFormations({ page: 0, size: 200, sort: 'titre,asc' }, signal);
      if (!signal?.aborted) setAllFormations(page.content || []);
    } catch {
      if (!signal?.aborted) setAllFormations([]);
    }
  }, []);

  const loadSessions = useCallback(async (signal?: AbortSignal) => {
    setSessionsLoading(true);
    setSessionsError('');
    try {
      const list = await trainingApi.listSessions(signal);
      if (!signal?.aborted) {
        setSessions(list);
        setAttendanceSessionId((prev) => {
          if (prev && list.some((s) => String(s.id) === prev)) return prev;
          return list[0] ? String(list[0].id) : '';
        });
      }
    } catch (error) {
      if (!signal?.aborted && !isAbortError(error)) {
        setSessionsError(messageOf(error));
        setSessions([]);
      }
    } finally {
      if (!signal?.aborted) setSessionsLoading(false);
    }
  }, []);

  const loadMyInscriptions = useCallback(
    async (signal?: AbortSignal) => {
      if (!currentUserId) {
        setMyInscriptions([]);
        setMyInscriptionsError('');
        return;
      }
      setMyInscriptionsLoading(true);
      setMyInscriptionsError('');
      try {
        const list = await trainingApi.listInscriptionsByUser(currentUserId, signal);
        if (!signal?.aborted) setMyInscriptions(list);
      } catch (error) {
        if (!signal?.aborted && !isAbortError(error)) {
          setMyInscriptionsError(messageOf(error));
          setMyInscriptions([]);
        }
      } finally {
        if (!signal?.aborted) setMyInscriptionsLoading(false);
      }
    },
    [currentUserId],
  );

  const loadManagedInscriptions = useCallback(
    async (signal?: AbortSignal) => {
      if (!isTrainingManager) return;
      setManagedInscriptionsLoading(true);
      setManagedInscriptionsError('');
      try {
        if (inscriptionFilterSessionId !== 'all') {
          const sid = parsePositiveId(inscriptionFilterSessionId, 'Session');
          const list = await trainingApi.listInscriptionsBySession(sid, signal);
          if (!signal?.aborted) setManagedInscriptions(list);
        } else {
          if (sessions.length === 0) {
            if (!signal?.aborted) setManagedInscriptions([]);
            return;
          }
          const results = await Promise.allSettled(
            sessions.map((s) => trainingApi.listInscriptionsBySession(s.id, signal)),
          );
          if (signal?.aborted) return;
          const items: InscriptionResponse[] = [];
          const failures: string[] = [];
          results.forEach((result, index) => {
            if (result.status === 'fulfilled') items.push(...result.value);
            else if (!isAbortError(result.reason)) {
              failures.push(`Session #${sessions[index].id} : ${messageOf(result.reason)}`);
            }
          });
          items.sort((a, b) => (b.dateInscription || '').localeCompare(a.dateInscription || ''));
          setManagedInscriptions(items);
          if (failures.length > 0) setManagedInscriptionsError(failures.join(' '));
        }
      } catch (error) {
        if (!signal?.aborted && !isAbortError(error)) {
          setManagedInscriptionsError(messageOf(error));
          setManagedInscriptions([]);
        }
      } finally {
        if (!signal?.aborted) setManagedInscriptionsLoading(false);
      }
    },
    [isTrainingManager, inscriptionFilterSessionId, sessions],
  );

  const loadSessionDetail = useCallback(async (sessionId: number, signal?: AbortSignal) => {
    setSelectedSessionLoading(true);
    setSelectedSessionError('');
    try {
      const [sesResult, statsResult, insResult] = await Promise.allSettled([
        trainingApi.getSession(sessionId, signal),
        trainingApi.getSessionStats(sessionId, signal),
        trainingApi.listInscriptionsBySession(sessionId, signal),
      ]);
      if (signal?.aborted) return;
      if (sesResult.status === 'fulfilled') {
        setSelectedSession(sesResult.value);
        setSessions((prev) =>
          prev.map((item) => (item.id === sesResult.value.id ? sesResult.value : item)),
        );
      } else if (!isAbortError(sesResult.reason)) {
        setSelectedSessionError(messageOf(sesResult.reason));
      }
      if (statsResult.status === 'fulfilled') setSelectedSessionStats(statsResult.value);
      else setSelectedSessionStats(null);
      if (insResult.status === 'fulfilled') setSelectedSessionInscriptions(insResult.value);
      else {
        setSelectedSessionInscriptions([]);
        if (!isAbortError(insResult.reason)) {
          setSelectedSessionError((prev) => prev || messageOf(insResult.reason));
        }
      }
    } finally {
      if (!signal?.aborted) setSelectedSessionLoading(false);
    }
  }, []);

  const loadAttendanceData = useCallback(
    async (sessionIdStr: string, signal?: AbortSignal) => {
      if (!isTrainingManager || !sessionIdStr) {
        setAttendanceInscriptions([]);
        setAttendancePresences([]);
        setAttendanceDrafts({});
        return;
      }
      setAttendanceLoading(true);
      setAttendanceError('');
      try {
        const sessionId = parsePositiveId(sessionIdStr, 'Session');
        const [insList, presList] = await Promise.all([
          trainingApi.listInscriptionsBySession(sessionId, signal),
          trainingApi.listPresencesBySession(sessionId, signal),
        ]);
        if (!signal?.aborted) {
          setAttendanceInscriptions(insList);
          setAttendancePresences(presList);
          setAttendanceDrafts({});
        }
      } catch (error) {
        if (!signal?.aborted && !isAbortError(error)) {
          setAttendanceError(messageOf(error));
          setAttendanceInscriptions([]);
          setAttendancePresences([]);
        }
      } finally {
        if (!signal?.aborted) setAttendanceLoading(false);
      }
    },
    [isTrainingManager],
  );

  // Initial & reactive fetches
  useEffect(() => {
    const controller = new AbortController();
    void loadFormations(controller.signal);
    return () => controller.abort();
  }, [loadFormations]);

  useEffect(() => {
    const controller = new AbortController();
    void loadAllFormations(controller.signal);
    return () => controller.abort();
  }, [loadAllFormations]);

  useEffect(() => {
    const controller = new AbortController();
    void loadSessions(controller.signal);
    return () => controller.abort();
  }, [loadSessions]);

  useEffect(() => {
    const controller = new AbortController();
    void loadMyInscriptions(controller.signal);
    return () => controller.abort();
  }, [loadMyInscriptions]);

  useEffect(() => {
    if (activeTab !== 'manage-inscriptions' || !isTrainingManager) return;
    const controller = new AbortController();
    void loadManagedInscriptions(controller.signal);
    return () => controller.abort();
  }, [activeTab, isTrainingManager, loadManagedInscriptions]);

  useEffect(() => {
    if (!attendanceSessionId) {
      setAttendanceDate('');
      return;
    }
    const ses = sessions.find((s) => String(s.id) === attendanceSessionId);
    if (ses) {
      setAttendanceDate((prev) =>
        prev && prev >= ses.dateDebut && prev <= ses.dateFin ? prev : ses.dateDebut,
      );
    }
  }, [attendanceSessionId, sessions]);

  useEffect(() => {
    if (activeTab !== 'attendance' || !isTrainingManager || !attendanceSessionId) return;
    const controller = new AbortController();
    void loadAttendanceData(attendanceSessionId, controller.signal);
    return () => controller.abort();
  }, [activeTab, isTrainingManager, attendanceSessionId, loadAttendanceData]);

  // --- Computed helpers ---
  const formationsList = formationsPage?.content || [];
  const totalFormations = formationsPage?.totalElements ?? 0;

  const sessionsById = useMemo(() => {
    const map = new Map<number, SessionResponse>();
    sessions.forEach((s) => map.set(s.id, s));
    return map;
  }, [sessions]);

  const activeMyInscriptionsCount = myInscriptions.filter(
    (i) => i.statut === 'CONFIRMEE' || i.statut === 'LISTE_ATTENTE' || i.statut === 'EN_ATTENTE',
  ).length;

  const attendanceSession = attendanceSessionId
    ? sessionsById.get(Number(attendanceSessionId)) || null
    : null;

  const confirmedAttendanceInscriptions = useMemo(
    () => attendanceInscriptions.filter((i) => i.statut === 'CONFIRMEE'),
    [attendanceInscriptions],
  );

  const findPresenceFor = (inscriptionId: number, dateSeance: string) =>
    attendancePresences.find(
      (p) => p.inscriptionId === inscriptionId && p.dateSeance === dateSeance,
    );

  const getDraftFor = (inscriptionId: number, dateSeance: string): DraftAttendance => {
    const draft = attendanceDrafts[inscriptionId];
    if (draft) return draft;
    const existing = findPresenceFor(inscriptionId, dateSeance);
    return {
      statut: existing?.statut || 'PRESENT',
      remarque: existing?.remarque || '',
    };
  };

  const isRowDirty = (inscriptionId: number, dateSeance: string): boolean => {
    const draft = attendanceDrafts[inscriptionId];
    if (!draft) return false;
    const existing = findPresenceFor(inscriptionId, dateSeance);
    if (!existing) return true;
    return draft.statut !== existing.statut || draft.remarque.trim() !== (existing.remarque || '');
  };

  const openFormationDetail = async (formation: FormationResponse) => {
    setSelectedFormation(formation);
    setSelectedFormationSessions([]);
    setSelectedFormationError('');
    setSelectedFormationLoading(true);
    try {
      const list = await trainingApi.listSessionsByFormation(formation.id);
      setSelectedFormationSessions(list);
    } catch (error) {
      setSelectedFormationError(messageOf(error));
    } finally {
      setSelectedFormationLoading(false);
    }
  };

  const openSessionDetail = (session: SessionResponse) => {
    setSelectedSession(session);
    setSelectedSessionStats(null);
    setSelectedSessionInscriptions([]);
    void loadSessionDetail(session.id);
  };

  const refreshAfterMutation = async (options?: {
    sessionId?: number;
    reloadFormationList?: boolean;
  }) => {
    const tasks: Promise<unknown>[] = [loadSessions(), loadMyInscriptions()];
    if (options?.reloadFormationList !== false) {
      tasks.push(loadFormations(), loadAllFormations());
    }
    if (isTrainingManager && activeTab === 'manage-inscriptions') {
      tasks.push(loadManagedInscriptions());
    }
    if (isTrainingManager && activeTab === 'attendance' && attendanceSessionId) {
      tasks.push(loadAttendanceData(attendanceSessionId));
    }
    if (options?.sessionId && selectedSession?.id === options.sessionId) {
      tasks.push(loadSessionDetail(options.sessionId));
    }
    await Promise.allSettled(tasks);
  };

  // --- Formation CRUD ---
  const openCreateFormation = () => {
    setEditingFrm(null);
    setFrmError('');
    setFrmForm({
      titre: '',
      description: '',
      categorie: 'OUTILS',
      niveau: 'DEBUTANT',
      dureeHeures: '8',
      statut: 'ACTIVE',
    });
    setFrmOpen(true);
  };

  const openEditFormation = (formation: FormationResponse) => {
    setEditingFrm(formation);
    setFrmError('');
    setFrmForm({
      titre: formation.titre,
      description: formation.description || '',
      categorie: formation.categorie,
      niveau: formation.niveau,
      dureeHeures: String(formation.dureeHeures),
      statut: formation.statut,
    });
    setFrmOpen(true);
  };

  const handleSaveFormation = async (e: React.FormEvent) => {
    e.preventDefault();
    setFrmError('');
    const titre = frmForm.titre.trim();
    if (!titre) {
      setFrmError('Le titre de la formation est obligatoire.');
      return;
    }
    if (titre.length > 150) {
      setFrmError('Le titre ne doit pas dépasser 150 caractères.');
      return;
    }
    const duree = Number(frmForm.dureeHeures);
    if (!Number.isInteger(duree) || duree < 1) {
      setFrmError('La durée doit être un entier supérieur ou égal à 1 heure.');
      return;
    }

    const payload: FormationRequest = {
      titre,
      description: frmForm.description.trim() || null,
      categorie: frmForm.categorie,
      niveau: frmForm.niveau,
      dureeHeures: duree,
      statut: frmForm.statut,
    };

    setBusy(true);
    try {
      if (editingFrm) {
        const updated = await trainingApi.updateFormation(editingFrm.id, payload);
        showToast('success', `Formation « ${updated.titre} » mise à jour.`);
        if (selectedFormation?.id === updated.id) setSelectedFormation(updated);
      } else {
        const created = await trainingApi.createFormation(payload);
        showToast('success', `Formation « ${created.titre} » créée.`);
        setFormationPage(1);
      }
      setFrmOpen(false);
      await Promise.allSettled([loadFormations(), loadAllFormations(), loadSessions()]);
    } catch (error) {
      const msg = messageOf(error);
      setFrmError(msg);
      showToast('error', msg);
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteFormation = async () => {
    if (!deleteFrm) return;
    setBusy(true);
    try {
      await trainingApi.deleteFormation(deleteFrm.id);
      showToast('success', `Formation « ${deleteFrm.titre} » supprimée.`);
      if (selectedFormation?.id === deleteFrm.id) setSelectedFormation(null);
      if (formationsList.length === 1 && formationPage > 1) {
        setFormationPage((p) => p - 1);
      } else {
        await Promise.allSettled([loadFormations(), loadAllFormations()]);
      }
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
      setDeleteFrm(null);
    }
  };

  // --- Session CRUD ---
  const openCreateSession = () => {
    const defaultFormationId = allFormations[0]?.id ? String(allFormations[0].id) : '';
    const today = new Date().toISOString().slice(0, 10);
    setEditingSes(null);
    setSesError('');
    setSesForm({
      formationId: defaultFormationId,
      dateDebut: today,
      dateFin: today,
      heureDebut: '09:00',
      heureFin: '12:00',
      formateurId: currentUserId ? String(currentUserId) : '',
      formateurNom: profile ? `${profile.prenom} ${profile.nom}`.trim() : '',
      salleId: '',
      eventId: '',
      mode: 'PRESENTIEL',
      capaciteMax: '20',
      statut: 'PLANIFIEE',
    });
    setSesOpen(true);
  };

  const openEditSession = (session: SessionResponse) => {
    setEditingSes(session);
    setSesError('');
    setSesForm({
      formationId: String(session.formationId),
      dateDebut: session.dateDebut,
      dateFin: session.dateFin,
      heureDebut: shortTime(session.heureDebut),
      heureFin: shortTime(session.heureFin),
      formateurId: String(session.formateurId),
      formateurNom: session.formateurNom || '',
      salleId: String(session.salleId),
      eventId: session.eventId ? String(session.eventId) : '',
      mode: session.mode,
      capaciteMax: String(session.capaciteMax),
      statut: session.statut,
    });
    setSesOpen(true);
  };

  const handleSaveSession = async (e: React.FormEvent) => {
    e.preventDefault();
    setSesError('');
    let payload: SessionRequest;
    try {
      const formationId = parsePositiveId(sesForm.formationId, 'Formation');
      const formateurId = parsePositiveId(sesForm.formateurId, 'Formateur');
      const salleId = parsePositiveId(sesForm.salleId, 'Salle');
      const eventId = sesForm.eventId.trim()
        ? parsePositiveId(sesForm.eventId, 'Événement')
        : null;
      const capaciteMax = Number(sesForm.capaciteMax);
      if (!Number.isInteger(capaciteMax) || capaciteMax < 1) {
        throw new Error('La capacité maximale doit être un entier supérieur ou égal à 1.');
      }
      if (!sesForm.dateDebut || !sesForm.dateFin) {
        throw new Error('Les dates de début et de fin sont obligatoires.');
      }
      if (sesForm.dateFin < sesForm.dateDebut) {
        throw new Error('La date de fin doit être supérieure ou égale à la date de début.');
      }
      if (!sesForm.heureDebut || !sesForm.heureFin) {
        throw new Error('Les heures de début et de fin sont obligatoires.');
      }
      if (
        sesForm.dateDebut === sesForm.dateFin &&
        normalizeTime(sesForm.heureFin) <= normalizeTime(sesForm.heureDebut)
      ) {
        throw new Error(
          'L’heure de fin doit être strictement supérieure à l’heure de début pour une session sur une même journée.',
        );
      }
      if (sesForm.formateurNom.trim().length > 150) {
        throw new Error('Le nom du formateur ne doit pas dépasser 150 caractères.');
      }

      payload = {
        formationId,
        dateDebut: sesForm.dateDebut,
        dateFin: sesForm.dateFin,
        heureDebut: normalizeTime(sesForm.heureDebut),
        heureFin: normalizeTime(sesForm.heureFin),
        formateurId,
        formateurNom: sesForm.formateurNom.trim() || undefined,
        salleId,
        eventId,
        mode: sesForm.mode,
        capaciteMax,
        statut: sesForm.statut,
      };
    } catch (error) {
      setSesError(messageOf(error));
      return;
    }

    setBusy(true);
    try {
      if (editingSes) {
        const updated = await trainingApi.updateSession(editingSes.id, payload);
        showToast('success', `Session #${updated.id} modifiée.`);
        if (selectedSession?.id === updated.id) await loadSessionDetail(updated.id);
      } else {
        const created = await trainingApi.createSession(payload);
        showToast('success', `Session #${created.id} planifiée.`);
      }
      setSesOpen(false);
      await loadSessions();
    } catch (error) {
      const msg = messageOf(error);
      setSesError(msg);
      showToast('error', msg);
    } finally {
      setBusy(false);
    }
  };

  const handleUpdateSessionStatut = async (sessionId: number, statut: StatutSession) => {
    setBusy(true);
    try {
      const updated = await trainingApi.updateSessionStatut(sessionId, statut);
      showToast('success', `Statut de la session mis à jour : ${STATUT_SESSION_LABELS[updated.statut]}.`);
      setSessions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
      if (selectedSession?.id === updated.id) setSelectedSession(updated);
      await loadSessionDetail(updated.id);
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteSession = async () => {
    if (!deleteSes) return;
    setBusy(true);
    try {
      await trainingApi.deleteSession(deleteSes.id);
      showToast('success', `Session #${deleteSes.id} supprimée.`);
      if (selectedSession?.id === deleteSes.id) setSelectedSession(null);
      await refreshAfterMutation({ reloadFormationList: false });
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
      setDeleteSes(null);
    }
  };

  // --- Inscription CRUD ---
  const handleSelfRegister = async (session: SessionResponse) => {
    if (!currentUserId) {
      showToast(
        'error',
        'Votre compte Campus Fix doit être lié à votre session Keycloak pour vous inscrire.',
      );
      return;
    }
    setBusy(true);
    try {
      const created = await trainingApi.createInscription({
        sessionId: session.id,
        userId: currentUserId,
      });
      if (created.statut === 'LISTE_ATTENTE') {
        showToast('info', 'Session complète : vous avez été placé sur liste d’attente.');
      } else {
        showToast('success', 'Votre inscription à cette session est confirmée.');
      }
      await refreshAfterMutation({ sessionId: session.id, reloadFormationList: false });
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
    }
  };

  const openCreateInscription = (defaultSessionId?: number) => {
    setInsError('');
    setInsForm({
      sessionId: defaultSessionId
        ? String(defaultSessionId)
        : inscriptionFilterSessionId !== 'all'
          ? inscriptionFilterSessionId
          : sessions[0]
            ? String(sessions[0].id)
            : '',
      userId: '',
    });
    setInsOpen(true);
  };

  const handleCreateManagedInscription = async (e: React.FormEvent) => {
    e.preventDefault();
    setInsError('');
    let sessionId: number;
    let userId: number;
    try {
      sessionId = parsePositiveId(insForm.sessionId, 'Session');
      userId = parsePositiveId(insForm.userId, 'Utilisateur');
    } catch (error) {
      setInsError(messageOf(error));
      return;
    }

    setBusy(true);
    try {
      const created = await trainingApi.createInscription({ sessionId, userId });
      showToast(
        created.statut === 'LISTE_ATTENTE' ? 'info' : 'success',
        created.statut === 'LISTE_ATTENTE'
          ? `Inscription #${created.id} créée sur liste d’attente.`
          : `Inscription #${created.id} confirmée.`,
      );
      setInsOpen(false);
      await refreshAfterMutation({ sessionId, reloadFormationList: false });
    } catch (error) {
      const msg = messageOf(error);
      setInsError(msg);
      showToast('error', msg);
    } finally {
      setBusy(false);
    }
  };

  const handleConfirmCancelInscription = async () => {
    if (!cancelIns) return;
    setBusy(true);
    try {
      await trainingApi.cancelInscription(cancelIns.id);
      showToast(
        'info',
        cancelIns.statut === 'CONFIRMEE'
          ? 'Inscription annulée (la liste d’attente est automatiquement promue si applicable).'
          : 'Inscription annulée.',
      );
      await refreshAfterMutation({ sessionId: cancelIns.sessionId, reloadFormationList: false });
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
      setCancelIns(null);
    }
  };

  // --- Attendance / Présence CRUD ---
  const updateAttendanceDraft = (
    inscriptionId: number,
    dateSeance: string,
    patch: Partial<DraftAttendance>,
  ) => {
    setAttendanceDrafts((prev) => {
      const current = prev[inscriptionId] ?? (() => {
        const existing = findPresenceFor(inscriptionId, dateSeance);
        return {
          statut: existing?.statut || 'PRESENT',
          remarque: existing?.remarque || '',
        };
      })();
      return {
        ...prev,
        [inscriptionId]: { ...current, ...patch },
      };
    });
  };

  const saveAttendanceRow = async (inscriptionId: number) => {
    if (!attendanceDate) {
      showToast('error', 'Veuillez sélectionner une date de séance.');
      return;
    }
    const draft = getDraftFor(inscriptionId, attendanceDate);
    if (draft.remarque.trim().length > 500) {
      showToast('error', 'La remarque ne doit pas dépasser 500 caractères.');
      return;
    }
    const existing = findPresenceFor(inscriptionId, attendanceDate);
    setBusy(true);
    try {
      if (existing) {
        await trainingApi.updatePresence(existing.id, {
          dateSeance: attendanceDate,
          statut: draft.statut,
          remarque: draft.remarque.trim() || null,
        });
        showToast('success', 'Présence mise à jour.');
      } else {
        await trainingApi.createPresence({
          inscriptionId,
          dateSeance: attendanceDate,
          statut: draft.statut,
          remarque: draft.remarque.trim() || null,
        });
        showToast('success', 'Présence enregistrée.');
      }
      await loadAttendanceData(attendanceSessionId);
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
    }
  };

  const saveAllAttendanceRows = async () => {
    if (!attendanceDate || !attendanceSessionId) {
      showToast('error', 'Sélectionnez une session et une date de séance.');
      return;
    }
    const targets = confirmedAttendanceInscriptions.filter((ins) => {
      const existing = findPresenceFor(ins.id, attendanceDate);
      return !existing || isRowDirty(ins.id, attendanceDate);
    });
    if (targets.length === 0) {
      showToast('info', 'Aucune nouvelle présence ni modification à enregistrer.');
      return;
    }

    setBusy(true);
    let successCount = 0;
    const errors: string[] = [];
    for (const ins of targets) {
      const draft = getDraftFor(ins.id, attendanceDate);
      if (draft.remarque.trim().length > 500) {
        errors.push(`${resolveUserName(ins.userId)} : remarque limitée à 500 caractères.`);
        continue;
      }
      const existing = findPresenceFor(ins.id, attendanceDate);
      try {
        if (existing) {
          await trainingApi.updatePresence(existing.id, {
            dateSeance: attendanceDate,
            statut: draft.statut,
            remarque: draft.remarque.trim() || null,
          });
        } else {
          await trainingApi.createPresence({
            inscriptionId: ins.id,
            dateSeance: attendanceDate,
            statut: draft.statut,
            remarque: draft.remarque.trim() || null,
          });
        }
        successCount += 1;
      } catch (error) {
        errors.push(`${resolveUserName(ins.userId)} : ${messageOf(error)}`);
      }
    }

    await loadAttendanceData(attendanceSessionId);
    setBusy(false);

    if (errors.length === 0) {
      showToast('success', `${successCount} présence(s) enregistrée(s).`);
    } else if (successCount > 0) {
      showToast('error', `${successCount} enregistrée(s), ${errors.length} erreur(s) : ${errors[0]}`);
    } else {
      showToast('error', errors[0] || 'Impossible d’enregistrer les présences.');
    }
  };

  const openEditPresence = (presence: PresenceResponse) => {
    setEditingPresence(presence);
    setPresenceEditError('');
    setPresenceEditForm({
      dateSeance: presence.dateSeance,
      statut: presence.statut,
      remarque: presence.remarque || '',
    });
  };

  const handleUpdatePresence = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingPresence) return;
    setPresenceEditError('');
    if (!presenceEditForm.dateSeance) {
      setPresenceEditError('La date de séance est obligatoire.');
      return;
    }
    if (presenceEditForm.remarque.trim().length > 500) {
      setPresenceEditError('La remarque ne doit pas dépasser 500 caractères.');
      return;
    }
    setBusy(true);
    try {
      await trainingApi.updatePresence(editingPresence.id, {
        dateSeance: presenceEditForm.dateSeance,
        statut: presenceEditForm.statut,
        remarque: presenceEditForm.remarque.trim() || null,
      });
      showToast('success', 'Présence modifiée.');
      setEditingPresence(null);
      await loadAttendanceData(attendanceSessionId);
    } catch (error) {
      const msg = messageOf(error);
      setPresenceEditError(msg);
      showToast('error', msg);
    } finally {
      setBusy(false);
    }
  };

  const handleDeletePresence = async () => {
    if (!deletePresence) return;
    setBusy(true);
    try {
      await trainingApi.deletePresence(deletePresence.id);
      showToast('success', 'Présence supprimée.');
      await loadAttendanceData(attendanceSessionId);
    } catch (error) {
      showToast('error', messageOf(error));
    } finally {
      setBusy(false);
      setDeletePresence(null);
    }
  };

  // --- Tabs ---
  const tabs = [
    { id: 'formations', label: 'Formations', count: totalFormations },
    { id: 'sessions', label: 'Sessions', count: sessions.length },
    { id: 'my-inscriptions', label: 'Mes inscriptions', count: activeMyInscriptionsCount },
    ...(isTrainingManager
      ? [
          {
            id: 'manage-inscriptions',
            label: 'Gestion des inscriptions',
            count: managedInscriptions.length || undefined,
          },
          { id: 'attendance', label: 'Présences' },
        ]
      : []),
  ];

  // --- Render: Session Detail View ---
  if (selectedSession) {
    const myActiveInscription = currentUserId
      ? selectedSessionInscriptions.find(
          (i) => i.userId === currentUserId && i.statut !== 'ANNULEE',
        ) ||
        myInscriptions.find(
          (i) => i.sessionId === selectedSession.id && i.statut !== 'ANNULEE',
        )
      : undefined;
    const isClosedForRegistration =
      selectedSession.statut === 'ANNULEE' || selectedSession.statut === 'TERMINEE';
    const isFull =
      selectedSession.nbInscrits >= selectedSession.capaciteMax ||
      selectedSession.statut === 'COMPLETE';
    const confirmedCount = selectedSessionInscriptions.filter(
      (i) => i.statut === 'CONFIRMEE',
    ).length;

    return (
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <button
            type="button"
            onClick={() => setSelectedSession(null)}
            className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Retour aux sessions</span>
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled={selectedSessionLoading || busy}
              onClick={() => void loadSessionDetail(selectedSession.id)}
              className={secondaryBtnCls}
            >
              <RefreshCw className={`w-4 h-4 ${selectedSessionLoading ? 'animate-spin' : ''}`} />
              <span>Actualiser</span>
            </button>
            {isTrainingManager && (
              <>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => openEditSession(selectedSession)}
                  className={secondaryBtnCls}
                >
                  <Pencil className="w-4 h-4" />
                  <span>Modifier</span>
                </button>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => setDeleteSes(selectedSession)}
                  className="inline-flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium border border-rose-200 dark:border-rose-800 rounded-lg bg-rose-50 dark:bg-rose-950/60 text-rose-700 dark:text-rose-300 hover:bg-rose-100 dark:hover:bg-rose-950 disabled:opacity-50 cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                  <span>Supprimer</span>
                </button>
              </>
            )}
          </div>
        </div>

        {selectedSessionError && (
          <ErrorAlert
            message={selectedSessionError}
            onRetry={() => void loadSessionDetail(selectedSession.id)}
          />
        )}

        <div className={`${panelCls} p-6 sm:p-8 space-y-6`}>
          <div className="flex flex-wrap items-start justify-between gap-4 pb-4 border-b border-slate-200 dark:border-slate-800">
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                Session #{selectedSession.id} · Formation #{selectedSession.formationId}
              </div>
              <h2 className="mt-1 font-display text-2xl font-bold text-slate-900 dark:text-slate-100">
                {selectedSession.formationTitre}
              </h2>
            </div>
            <div className="flex items-center gap-3">
              <StatusBadge label={STATUT_SESSION_LABELS[selectedSession.statut]} />
              {isTrainingManager && (
                <select
                  aria-label="Changer le statut de la session"
                  disabled={busy}
                  value={selectedSession.statut}
                  onChange={(e) =>
                    void handleUpdateSessionStatut(
                      selectedSession.id,
                      e.target.value as StatutSession,
                    )
                  }
                  className="px-3 py-1.5 text-xs font-medium bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 border border-slate-200 dark:border-slate-700 rounded-lg"
                >
                  {SESSION_STATUSES.map((st) => (
                    <option key={st} value={st}>
                      {STATUT_SESSION_LABELS[st]}
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>

          <dl className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 text-sm">
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Planning</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {selectedSession.dateDebut} → {selectedSession.dateFin}
              </dd>
              <dd className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                {shortTime(selectedSession.heureDebut)} – {shortTime(selectedSession.heureFin)}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Formateur</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                {selectedSession.formateurNom || `Formateur #${selectedSession.formateurId}`}
              </dd>
              <dd className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                ID #{selectedSession.formateurId}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Salle & Mode</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                Salle #{selectedSession.salleId}
              </dd>
              <dd className="mt-1">
                <StatusBadge label={MODE_SESSION_LABELS[selectedSession.mode]} />
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Capacité</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {selectedSession.nbInscrits} / {selectedSession.capaciteMax} inscrits
              </dd>
              {selectedSession.eventId != null && (
                <dd className="text-xs text-blue-700 dark:text-blue-400 mt-0.5 tabular-nums">
                  Événement #{selectedSession.eventId}
                </dd>
              )}
            </div>
          </dl>

          {selectedSessionStats && (
            <div className="pt-4 border-t border-slate-100 dark:border-slate-800 grid grid-cols-2 sm:grid-cols-4 gap-3">
              <div className="rounded-lg bg-slate-50 dark:bg-slate-800/60 p-3">
                <div className="text-xs text-slate-500 dark:text-slate-400">Taux de remplissage</div>
                <div className="mt-1 text-lg font-semibold tabular-nums">
                  {selectedSessionStats.tauxRemplissage.toFixed(1)} %
                </div>
              </div>
              <div className="rounded-lg bg-slate-50 dark:bg-slate-800/60 p-3">
                <div className="text-xs text-slate-500 dark:text-slate-400">Liste d’attente</div>
                <div className="mt-1 text-lg font-semibold tabular-nums">
                  {selectedSessionStats.nbListeAttente}
                </div>
              </div>
              <div className="rounded-lg bg-slate-50 dark:bg-slate-800/60 p-3">
                <div className="text-xs text-slate-500 dark:text-slate-400">Taux de présence</div>
                <div className="mt-1 text-lg font-semibold tabular-nums">
                  {selectedSessionStats.tauxPresence.toFixed(1)} %
                </div>
              </div>
              <div className="rounded-lg bg-slate-50 dark:bg-slate-800/60 p-3">
                <div className="text-xs text-slate-500 dark:text-slate-400">Détail présences</div>
                <div className="mt-1 text-xs text-slate-700 dark:text-slate-300 tabular-nums">
                  {selectedSessionStats.nbPresents} prés. · {selectedSessionStats.nbRetards} ret. ·{' '}
                  {selectedSessionStats.nbAbsents} abs. · {selectedSessionStats.nbExcuses} exc.
                </div>
              </div>
            </div>
          )}

          <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
            <div className="text-xs text-slate-500 dark:text-slate-400">
              {!currentUserId
                ? 'Liez votre profil Campus Fix à Keycloak pour vous inscrire personnellement.'
                : myActiveInscription
                  ? `Votre statut actuel : ${STATUT_INSCRIPTION_LABELS[myActiveInscription.statut]}`
                  : isClosedForRegistration
                    ? 'Les inscriptions sont fermées pour cette session.'
                    : isFull
                      ? 'La session est complète : une nouvelle inscription sera placée en liste d’attente.'
                      : 'Places disponibles.'}
            </div>
            {myActiveInscription ? (
              <button
                type="button"
                disabled={busy}
                onClick={() => setCancelIns(myActiveInscription)}
                className="px-5 py-2.5 text-sm font-medium rounded-lg text-rose-700 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/60 border border-rose-200 dark:border-rose-800 hover:bg-rose-100 dark:hover:bg-rose-950 disabled:opacity-50 cursor-pointer"
              >
                Annuler mon inscription
              </button>
            ) : (
              <button
                type="button"
                disabled={busy || !currentUserId || isClosedForRegistration}
                onClick={() => void handleSelfRegister(selectedSession)}
                className="px-5 py-2.5 text-sm font-medium rounded-lg text-white bg-blue-700 hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
              >
                {isFull ? 'Rejoindre la liste d’attente' : 'S’inscrire à cette session'}
              </button>
            )}
          </div>

          {isTrainingManager && (
            <div className="pt-6 border-t border-slate-200 dark:border-slate-800 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                  Inscriptions de la session ({selectedSessionInscriptions.length}, dont{' '}
                  {confirmedCount} confirmée(s))
                </h3>
                <button
                  type="button"
                  disabled={busy || isClosedForRegistration}
                  onClick={() => openCreateInscription(selectedSession.id)}
                  className={secondaryBtnCls}
                >
                  <UserPlus className="w-4 h-4" />
                  <span>Inscrire un utilisateur</span>
                </button>
              </div>
              {selectedSessionLoading ? (
                <p className="text-sm text-slate-500 dark:text-slate-400">Chargement des inscriptions…</p>
              ) : selectedSessionInscriptions.length === 0 ? (
                <p className="text-sm text-slate-500 dark:text-slate-400">Aucune inscription pour cette session.</p>
              ) : (
                <div className="divide-y divide-slate-100 dark:divide-slate-800 border border-slate-200 dark:border-slate-800 rounded-lg">
                  {selectedSessionInscriptions.map((ins) => (
                    <div
                      key={ins.id}
                      className="px-4 py-2.5 flex flex-wrap items-center justify-between gap-2 text-sm"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <span className="font-medium text-slate-900 dark:text-slate-100">
                          {resolveUserName(ins.userId)}
                        </span>
                        <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                          #{ins.userId}
                        </span>
                        <StatusBadge label={STATUT_INSCRIPTION_LABELS[ins.statut]} />
                      </div>
                      <div className="flex items-center gap-3">
                        <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                          {formatDateTime(ins.dateInscription)}
                        </span>
                        {ins.statut !== 'ANNULEE' && (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => setCancelIns(ins)}
                            className="text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                          >
                            Annuler
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

        {/* Modals still needed inside session detail */}
        {renderModals()}
      </div>
    );
  }

  function renderModals() {
    return (
      <>
        {/* MODAL: DÉTAIL FORMATION */}
        <Modal
          open={!!selectedFormation}
          onClose={() => setSelectedFormation(null)}
          title={selectedFormation?.titre || 'Formation'}
        >
          {selectedFormation && (
            <div className="space-y-4 text-sm">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs text-slate-500 dark:text-slate-400">
                  {CATEGORIE_LABELS[selectedFormation.categorie]} ·{' '}
                  {NIVEAU_LABELS[selectedFormation.niveau]} ·{' '}
                  <span className="tabular-nums">{selectedFormation.dureeHeures} h</span>
                </span>
                <StatusBadge label={STATUT_FORMATION_LABELS[selectedFormation.statut]} />
              </div>
              <p className="text-slate-600 dark:text-slate-300 leading-relaxed">
                {selectedFormation.description || 'Aucune description renseignée.'}
              </p>
              <div className="pt-3 border-t border-slate-200 dark:border-slate-800 space-y-2">
                <div className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                  Sessions associées
                </div>
                {selectedFormationLoading ? (
                  <p className="text-xs text-slate-500 dark:text-slate-400">Chargement…</p>
                ) : selectedFormationError ? (
                  <ErrorAlert message={selectedFormationError} />
                ) : selectedFormationSessions.length === 0 ? (
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    Aucune session planifiée pour cette formation.
                  </p>
                ) : (
                  <div className="divide-y divide-slate-100 dark:divide-slate-800">
                    {selectedFormationSessions.map((s) => (
                      <div
                        key={s.id}
                        className="py-2 flex items-center justify-between gap-2 text-slate-800 dark:text-slate-200"
                      >
                        <div className="flex items-center gap-2">
                          <span className="tabular-nums text-xs">
                            {s.dateDebut} ({MODE_SESSION_LABELS[s.mode]})
                          </span>
                          <StatusBadge label={STATUT_SESSION_LABELS[s.statut]} />
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedFormation(null);
                            setActiveTab('sessions');
                            openSessionDetail(s);
                          }}
                          className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                        >
                          Voir la session →
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}
        </Modal>

        {/* MODAL: FORMULAIRE FORMATION */}
        <Modal
          open={frmOpen}
          onClose={() => !busy && setFrmOpen(false)}
          title={editingFrm ? 'Modifier la formation' : 'Nouvelle formation'}
        >
          <form onSubmit={(e) => void handleSaveFormation(e)} className="space-y-4">
            {frmError && <ErrorAlert message={frmError} />}
            <Field label="Titre" required>
              <input
                type="text"
                maxLength={150}
                value={frmForm.titre}
                onChange={(e) => setFrmForm({ ...frmForm, titre: e.target.value })}
                className={inputCls}
                required
              />
            </Field>
            <Field label="Description">
              <textarea
                rows={3}
                value={frmForm.description}
                onChange={(e) => setFrmForm({ ...frmForm, description: e.target.value })}
                className={inputCls}
              />
            </Field>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Catégorie" required>
                <select
                  value={frmForm.categorie}
                  onChange={(e) =>
                    setFrmForm({ ...frmForm, categorie: e.target.value as CategorieFormation })
                  }
                  className={inputCls}
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>
                      {CATEGORIE_LABELS[c]}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Niveau" required>
                <select
                  value={frmForm.niveau}
                  onChange={(e) =>
                    setFrmForm({ ...frmForm, niveau: e.target.value as NiveauFormation })
                  }
                  className={inputCls}
                >
                  {LEVELS.map((l) => (
                    <option key={l} value={l}>
                      {NIVEAU_LABELS[l]}
                    </option>
                  ))}
                </select>
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Durée (en heures)" required>
                <input
                  type="number"
                  min={1}
                  step={1}
                  value={frmForm.dureeHeures}
                  onChange={(e) => setFrmForm({ ...frmForm, dureeHeures: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="Statut" required>
                <select
                  value={frmForm.statut}
                  onChange={(e) =>
                    setFrmForm({ ...frmForm, statut: e.target.value as StatutFormation })
                  }
                  className={inputCls}
                >
                  {FORMATION_STATUSES.map((st) => (
                    <option key={st} value={st}>
                      {STATUT_FORMATION_LABELS[st]}
                    </option>
                  ))}
                </select>
              </Field>
            </div>
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                disabled={busy}
                onClick={() => setFrmOpen(false)}
                className={secondaryBtnCls}
              >
                Annuler
              </button>
              <button type="submit" disabled={busy} className={primaryBtnCls}>
                {busy ? 'Enregistrement…' : 'Enregistrer'}
              </button>
            </div>
          </form>
        </Modal>

        {/* MODAL: FORMULAIRE SESSION */}
        <Modal
          open={sesOpen}
          onClose={() => !busy && setSesOpen(false)}
          title={editingSes ? `Modifier la session #${editingSes.id}` : 'Planifier une session'}
        >
          <form onSubmit={(e) => void handleSaveSession(e)} className="space-y-4">
            {sesError && <ErrorAlert message={sesError} />}
            <Field label="Formation" required>
              <select
                value={sesForm.formationId}
                onChange={(e) => setSesForm({ ...sesForm, formationId: e.target.value })}
                className={inputCls}
                required
              >
                <option value="">Sélectionner une formation</option>
                {allFormations.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.titre} (#{f.id})
                  </option>
                ))}
              </select>
            </Field>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Date de début" required>
                <input
                  type="date"
                  value={sesForm.dateDebut}
                  onChange={(e) => setSesForm({ ...sesForm, dateDebut: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="Date de fin" required>
                <input
                  type="date"
                  value={sesForm.dateFin}
                  onChange={(e) => setSesForm({ ...sesForm, dateFin: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Heure de début" required>
                <input
                  type="time"
                  value={sesForm.heureDebut}
                  onChange={(e) => setSesForm({ ...sesForm, heureDebut: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="Heure de fin" required>
                <input
                  type="time"
                  value={sesForm.heureFin}
                  onChange={(e) => setSesForm({ ...sesForm, heureFin: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="ID Formateur" required>
                <input
                  type="number"
                  min={1}
                  step={1}
                  list="training-users-list"
                  value={sesForm.formateurId}
                  onChange={(e) => setSesForm({ ...sesForm, formateurId: e.target.value })}
                  placeholder="Ex. 1"
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="Nom du formateur (optionnel)">
                <input
                  type="text"
                  maxLength={150}
                  value={sesForm.formateurNom}
                  onChange={(e) => setSesForm({ ...sesForm, formateurNom: e.target.value })}
                  placeholder="Résolu via User si vide"
                  className={inputCls}
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="ID Salle" required>
                <input
                  type="number"
                  min={1}
                  step={1}
                  value={sesForm.salleId}
                  onChange={(e) => setSesForm({ ...sesForm, salleId: e.target.value })}
                  placeholder="Ex. 101"
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="ID Événement associé (optionnel)">
                <input
                  type="number"
                  min={1}
                  step={1}
                  value={sesForm.eventId}
                  onChange={(e) => setSesForm({ ...sesForm, eventId: e.target.value })}
                  placeholder="Aucun"
                  className={inputCls}
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Field label="Mode" required>
                <select
                  value={sesForm.mode}
                  onChange={(e) => setSesForm({ ...sesForm, mode: e.target.value as ModeSession })}
                  className={inputCls}
                >
                  {SESSION_MODES.map((m) => (
                    <option key={m} value={m}>
                      {MODE_SESSION_LABELS[m]}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Capacité max" required>
                <input
                  type="number"
                  min={1}
                  step={1}
                  value={sesForm.capaciteMax}
                  onChange={(e) => setSesForm({ ...sesForm, capaciteMax: e.target.value })}
                  className={inputCls}
                  required
                />
              </Field>
              <Field label="Statut" required>
                <select
                  value={sesForm.statut}
                  onChange={(e) =>
                    setSesForm({ ...sesForm, statut: e.target.value as StatutSession })
                  }
                  className={inputCls}
                >
                  {SESSION_STATUSES.map((st) => (
                    <option key={st} value={st}>
                      {STATUT_SESSION_LABELS[st]}
                    </option>
                  ))}
                </select>
              </Field>
            </div>
            {users.length > 0 && (
              <datalist id="training-users-list">
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {`${u.prenom} ${u.nom}`.trim()} ({u.username})
                  </option>
                ))}
              </datalist>
            )}
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                disabled={busy}
                onClick={() => setSesOpen(false)}
                className={secondaryBtnCls}
              >
                Annuler
              </button>
              <button type="submit" disabled={busy} className={primaryBtnCls}>
                {busy ? 'Enregistrement…' : 'Enregistrer'}
              </button>
            </div>
          </form>
        </Modal>

        {/* MODAL: CRÉER INSCRIPTION (GESTIONNAIRE) */}
        <Modal
          open={insOpen}
          onClose={() => !busy && setInsOpen(false)}
          title="Inscrire un utilisateur"
          maxWidth="max-w-md"
        >
          <form onSubmit={(e) => void handleCreateManagedInscription(e)} className="space-y-4">
            {insError && <ErrorAlert message={insError} />}
            <Field label="Session" required>
              <select
                value={insForm.sessionId}
                onChange={(e) => setInsForm({ ...insForm, sessionId: e.target.value })}
                className={inputCls}
                required
              >
                <option value="">Sélectionner une session</option>
                {sessions.map((s) => (
                  <option key={s.id} value={s.id}>
                    #{s.id} — {s.formationTitre} ({s.dateDebut})
                  </option>
                ))}
              </select>
            </Field>
            <Field label="ID Utilisateur" required>
              <input
                type="number"
                min={1}
                step={1}
                list="training-users-list"
                value={insForm.userId}
                onChange={(e) => setInsForm({ ...insForm, userId: e.target.value })}
                placeholder="Ex. 5"
                className={inputCls}
                required
              />
            </Field>
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                disabled={busy}
                onClick={() => setInsOpen(false)}
                className={secondaryBtnCls}
              >
                Annuler
              </button>
              <button type="submit" disabled={busy} className={primaryBtnCls}>
                {busy ? 'Inscription…' : 'Inscrire'}
              </button>
            </div>
          </form>
        </Modal>

        {/* MODAL: MODIFIER PRÉSENCE */}
        <Modal
          open={!!editingPresence}
          onClose={() => !busy && setEditingPresence(null)}
          title={editingPresence ? `Modifier la présence #${editingPresence.id}` : 'Modifier la présence'}
          maxWidth="max-w-md"
        >
          <form onSubmit={(e) => void handleUpdatePresence(e)} className="space-y-4">
            {presenceEditError && <ErrorAlert message={presenceEditError} />}
            <Field label="Date de séance" required>
              <input
                type="date"
                min={attendanceSession?.dateDebut}
                max={attendanceSession?.dateFin}
                value={presenceEditForm.dateSeance}
                onChange={(e) =>
                  setPresenceEditForm({ ...presenceEditForm, dateSeance: e.target.value })
                }
                className={inputCls}
                required
              />
            </Field>
            <Field label="Statut" required>
              <select
                value={presenceEditForm.statut}
                onChange={(e) =>
                  setPresenceEditForm({
                    ...presenceEditForm,
                    statut: e.target.value as StatutPresence,
                  })
                }
                className={inputCls}
              >
                {ATTENDANCE_STATUSES.map((st) => (
                  <option key={st} value={st}>
                    {STATUT_PRESENCE_LABELS[st]}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Remarque">
              <textarea
                rows={3}
                maxLength={500}
                value={presenceEditForm.remarque}
                onChange={(e) =>
                  setPresenceEditForm({ ...presenceEditForm, remarque: e.target.value })
                }
                className={inputCls}
              />
            </Field>
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                disabled={busy}
                onClick={() => setEditingPresence(null)}
                className={secondaryBtnCls}
              >
                Annuler
              </button>
              <button type="submit" disabled={busy} className={primaryBtnCls}>
                {busy ? 'Enregistrement…' : 'Enregistrer'}
              </button>
            </div>
          </form>
        </Modal>

        {/* CONFIRM MODALS */}
        <ConfirmModal
          open={!!deleteFrm}
          onClose={() => setDeleteFrm(null)}
          onConfirm={() => void handleDeleteFormation()}
          title="Supprimer la formation"
          message={`Confirmez-vous la suppression de « ${deleteFrm?.titre} » ? Si des sessions y sont rattachées, le service refusera la suppression (vous pourrez l’archiver).`}
          confirmLabel="Supprimer"
          danger
        />
        <ConfirmModal
          open={!!deleteSes}
          onClose={() => setDeleteSes(null)}
          onConfirm={() => void handleDeleteSession()}
          title="Supprimer la session"
          message={`Confirmez-vous la suppression de la session #${deleteSes?.id} (« ${deleteSes?.formationTitre} ») ? Les inscriptions et présences liées seront également supprimées.`}
          confirmLabel="Supprimer"
          danger
        />
        <ConfirmModal
          open={!!cancelIns}
          onClose={() => setCancelIns(null)}
          onConfirm={() => void handleConfirmCancelInscription()}
          title="Annuler l’inscription"
          message={
            cancelIns?.statut === 'CONFIRMEE'
              ? `Confirmez-vous l’annulation de l’inscription #${cancelIns.id} ? La personne la plus ancienne sur liste d’attente sera automatiquement promue si elle existe.`
              : `Confirmez-vous l’annulation de l’inscription #${cancelIns?.id} ?`
          }
          confirmLabel="Annuler l’inscription"
          danger
        />
        <ConfirmModal
          open={!!deletePresence}
          onClose={() => setDeletePresence(null)}
          onConfirm={() => void handleDeletePresence()}
          title="Supprimer la présence"
          message={`Confirmez-vous la suppression de la présence #${deletePresence?.id} (${deletePresence?.dateSeance}) ?`}
          confirmLabel="Supprimer"
          danger
        />
      </>
    );
  }

  return (
    <div className="space-y-6">
      <TabBar tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />

      {/* TAB 1: FORMATIONS */}
      {activeTab === 'formations' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <SelectFilter
                label="Toutes les catégories"
                value={formationFilters.categorie}
                onChange={(v) => {
                  setFormationFilters((prev) => ({
                    ...prev,
                    categorie: v as CategorieFormation | '',
                  }));
                  setFormationPage(1);
                }}
                options={CATEGORIES.map((c) => ({ value: c, label: CATEGORIE_LABELS[c] }))}
              />
              <SelectFilter
                label="Tous les niveaux"
                value={formationFilters.niveau}
                onChange={(v) => {
                  setFormationFilters((prev) => ({
                    ...prev,
                    niveau: v as NiveauFormation | '',
                  }));
                  setFormationPage(1);
                }}
                options={LEVELS.map((l) => ({ value: l, label: NIVEAU_LABELS[l] }))}
              />
              <SelectFilter
                label="Tous les statuts"
                value={formationFilters.statut}
                onChange={(v) => {
                  setFormationFilters((prev) => ({
                    ...prev,
                    statut: v as StatutFormation | '',
                  }));
                  setFormationPage(1);
                }}
                options={FORMATION_STATUSES.map((s) => ({
                  value: s,
                  label: STATUT_FORMATION_LABELS[s],
                }))}
              />
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={formationsLoading}
                onClick={() => void loadFormations()}
                className={secondaryBtnCls}
              >
                <RefreshCw className={`w-4 h-4 ${formationsLoading ? 'animate-spin' : ''}`} />
                <span>Actualiser</span>
              </button>
              {isTrainingManager && (
                <button type="button" onClick={openCreateFormation} className={primaryBtnCls}>
                  <Plus className="w-4 h-4" />
                  <span>Ajouter une formation</span>
                </button>
              )}
            </div>
          </div>

          {formationsError && (
            <ErrorAlert message={formationsError} onRetry={() => void loadFormations()} />
          )}

          {formationsLoading ? (
            <div className={`${panelCls} p-8 text-center text-sm text-slate-500 dark:text-slate-400`}>
              Chargement des formations…
            </div>
          ) : formationsList.length === 0 ? (
            <EmptyState
              title="Aucune formation"
              description="Aucune formation ne correspond aux critères sélectionnés."
              actionLabel={isTrainingManager ? 'Ajouter une formation' : undefined}
              onAction={isTrainingManager ? openCreateFormation : undefined}
            />
          ) : (
            <>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {formationsList.map((frm) => (
                  <div
                    key={frm.id}
                    className={`${panelCls} p-5 flex flex-col justify-between`}
                  >
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <div className="text-xs text-slate-500 dark:text-slate-400">
                          {CATEGORIE_LABELS[frm.categorie]} · {NIVEAU_LABELS[frm.niveau]} ·{' '}
                          <span className="tabular-nums">{frm.dureeHeures} h</span>
                        </div>
                        <StatusBadge label={STATUT_FORMATION_LABELS[frm.statut]} />
                      </div>
                      <h3 className="mt-2 font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                        {frm.titre}
                      </h3>
                      <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 line-clamp-3">
                        {frm.description || 'Aucune description renseignée.'}
                      </p>
                    </div>
                    <div className="mt-5 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
                      <button
                        type="button"
                        onClick={() => void openFormationDetail(frm)}
                        className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                      >
                        Consulter
                      </button>
                      {isTrainingManager && (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            aria-label={`Modifier ${frm.titre}`}
                            onClick={() => openEditFormation(frm)}
                            className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Supprimer ${frm.titre}`}
                            onClick={() => setDeleteFrm(frm)}
                            className="p-1 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                ))}
              </div>
              <Pagination
                currentPage={formationPage}
                totalItems={totalFormations}
                pageSize={FORMATIONS_PAGE_SIZE}
                onPageChange={setFormationPage}
              />
            </>
          )}
        </div>
      )}

      {/* TAB 2: SESSIONS */}
      {activeTab === 'sessions' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="inline-flex rounded-lg border border-slate-200 dark:border-slate-700 p-0.5 bg-white dark:bg-slate-900">
              <button
                type="button"
                onClick={() => setSessionView('list')}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md cursor-pointer ${
                  sessionView === 'list'
                    ? 'bg-slate-100 dark:bg-slate-800 text-slate-900 dark:text-slate-100'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <List className="w-3.5 h-3.5" />
                <span>Liste</span>
              </button>
              <button
                type="button"
                onClick={() => setSessionView('calendar')}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md cursor-pointer ${
                  sessionView === 'calendar'
                    ? 'bg-slate-100 dark:bg-slate-800 text-slate-900 dark:text-slate-100'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <Calendar className="w-3.5 h-3.5" />
                <span>Calendrier</span>
              </button>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={sessionsLoading}
                onClick={() => void loadSessions()}
                className={secondaryBtnCls}
              >
                <RefreshCw className={`w-4 h-4 ${sessionsLoading ? 'animate-spin' : ''}`} />
                <span>Actualiser</span>
              </button>
              {isTrainingManager && (
                <button
                  type="button"
                  disabled={allFormations.length === 0}
                  onClick={openCreateSession}
                  className={primaryBtnCls}
                >
                  <Plus className="w-4 h-4" />
                  <span>Planifier une session</span>
                </button>
              )}
            </div>
          </div>

          {sessionsError && (
            <ErrorAlert message={sessionsError} onRetry={() => void loadSessions()} />
          )}

          {sessionsLoading ? (
            <div className={`${panelCls} p-8 text-center text-sm text-slate-500 dark:text-slate-400`}>
              Chargement des sessions…
            </div>
          ) : sessions.length === 0 ? (
            <EmptyState
              title="Aucune session"
              description="Aucune session de formation n’est planifiée pour le moment."
              actionLabel={
                isTrainingManager && allFormations.length > 0
                  ? 'Planifier une session'
                  : undefined
              }
              onAction={
                isTrainingManager && allFormations.length > 0 ? openCreateSession : undefined
              }
            />
          ) : sessionView === 'list' ? (
            <div className={`${panelCls} overflow-hidden`}>
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                      <th className="py-3 px-4">Formation</th>
                      <th className="py-3 px-4">Formateur</th>
                      <th className="py-3 px-4">Dates & Horaires</th>
                      <th className="py-3 px-4">Salle</th>
                      <th className="py-3 px-4">Mode</th>
                      <th className="py-3 px-4">Capacité</th>
                      <th className="py-3 px-4">Statut</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {sessions.map((s) => (
                      <tr key={s.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                          {s.formationTitre}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                          {s.formateurNom || `Formateur #${s.formateurId}`}
                        </td>
                        <td className="py-3 px-4 text-xs text-slate-600 dark:text-slate-300 tabular-nums whitespace-nowrap">
                          {s.dateDebut}
                          {s.dateFin !== s.dateDebut ? ` → ${s.dateFin}` : ''} (
                          {shortTime(s.heureDebut)}–{shortTime(s.heureFin)})
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300 tabular-nums">
                          Salle #{s.salleId}
                        </td>
                        <td className="py-3 px-4">
                          <StatusBadge label={MODE_SESSION_LABELS[s.mode]} />
                        </td>
                        <td className="py-3 px-4 tabular-nums text-slate-700 dark:text-slate-300">
                          {s.nbInscrits} / {s.capaciteMax}
                        </td>
                        <td className="py-3 px-4">
                          <StatusBadge label={STATUT_SESSION_LABELS[s.statut]} />
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <div className="inline-flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => openSessionDetail(s)}
                              className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                            >
                              Consulter
                            </button>
                            {isTrainingManager && (
                              <>
                                <button
                                  type="button"
                                  aria-label={`Modifier session #${s.id}`}
                                  onClick={() => openEditSession(s)}
                                  className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                                >
                                  <Pencil className="w-4 h-4" />
                                </button>
                                <button
                                  type="button"
                                  aria-label={`Supprimer session #${s.id}`}
                                  onClick={() => setDeleteSes(s)}
                                  className="p-1 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                                >
                                  <Trash2 className="w-4 h-4" />
                                </button>
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {sessions.map((s) => (
                <div key={s.id} className={`${panelCls} p-5 space-y-3`}>
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono text-xs font-medium text-blue-700 dark:text-blue-400 tabular-nums">
                      {s.dateDebut} · {shortTime(s.heureDebut)}–{shortTime(s.heureFin)}
                    </span>
                    <StatusBadge label={STATUT_SESSION_LABELS[s.statut]} />
                  </div>
                  <div className="font-display font-semibold text-slate-900 dark:text-slate-100">
                    {s.formationTitre}
                  </div>
                  <div className="text-xs text-slate-500 dark:text-slate-400">
                    {s.formateurNom || `Formateur #${s.formateurId}`} · Salle #{s.salleId} (
                    {MODE_SESSION_LABELS[s.mode]})
                  </div>
                  <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                    {s.nbInscrits} / {s.capaciteMax} inscrits
                  </div>
                  <div className="pt-2 flex items-center justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => openSessionDetail(s)}
                      className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                    >
                      Ouvrir la fiche session →
                    </button>
                    {isTrainingManager && (
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          aria-label={`Modifier session #${s.id}`}
                          onClick={() => openEditSession(s)}
                          className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                        >
                          <Pencil className="w-4 h-4" />
                        </button>
                        <button
                          type="button"
                          aria-label={`Supprimer session #${s.id}`}
                          onClick={() => setDeleteSes(s)}
                          className="p-1 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 3: MES INSCRIPTIONS */}
      {activeTab === 'my-inscriptions' && (
        <div className="space-y-4">
          {!currentUserId ? (
            <EmptyState
              title="Compte Campus Fix non lié"
              description="Votre session Keycloak doit être liée à un compte User (keycloakId) pour afficher et gérer vos inscriptions."
            />
          ) : (
            <>
              <div className="flex justify-end">
                <button
                  type="button"
                  disabled={myInscriptionsLoading}
                  onClick={() => void loadMyInscriptions()}
                  className={secondaryBtnCls}
                >
                  <RefreshCw
                    className={`w-4 h-4 ${myInscriptionsLoading ? 'animate-spin' : ''}`}
                  />
                  <span>Actualiser</span>
                </button>
              </div>
              {myInscriptionsError && (
                <ErrorAlert
                  message={myInscriptionsError}
                  onRetry={() => void loadMyInscriptions()}
                />
              )}
              <div className={`${panelCls} overflow-hidden`}>
                {myInscriptionsLoading ? (
                  <div className="p-8 text-center text-sm text-slate-500 dark:text-slate-400">
                    Chargement de vos inscriptions…
                  </div>
                ) : myInscriptions.length === 0 ? (
                  <div className="p-6">
                    <EmptyState
                      title="Aucune inscription"
                      description="Vous n’êtes inscrit à aucune session de formation."
                      actionLabel="Voir les sessions"
                      onAction={() => setActiveTab('sessions')}
                    />
                  </div>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse">
                      <thead>
                        <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                          <th className="py-3 px-4">Session / Formation</th>
                          <th className="py-3 px-4">Date de début</th>
                          <th className="py-3 px-4">Inscrit le</th>
                          <th className="py-3 px-4">Statut</th>
                          <th className="py-3 px-4 text-right">Actions</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                        {myInscriptions.map((ins) => {
                          const ses = sessionsById.get(ins.sessionId);
                          return (
                            <tr key={ins.id}>
                              <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                                {ses?.formationTitre || `Session #${ins.sessionId}`}
                              </td>
                              <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">
                                {ses?.dateDebut || '—'}
                              </td>
                              <td className="py-3 px-4 tabular-nums text-xs text-slate-500 dark:text-slate-400">
                                {formatDateTime(ins.dateInscription)}
                              </td>
                              <td className="py-3 px-4">
                                <StatusBadge label={STATUT_INSCRIPTION_LABELS[ins.statut]} />
                              </td>
                              <td className="py-3 px-4 text-right whitespace-nowrap space-x-3">
                                {ses && (
                                  <button
                                    type="button"
                                    onClick={() => openSessionDetail(ses)}
                                    className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                                  >
                                    Consulter
                                  </button>
                                )}
                                {ins.statut !== 'ANNULEE' && (
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => setCancelIns(ins)}
                                    className="text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                                  >
                                    Annuler
                                  </button>
                                )}
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </>
          )}
        </div>
      )}

      {/* TAB 4: GESTION DES INSCRIPTIONS (GESTIONNAIRES) */}
      {activeTab === 'manage-inscriptions' && isTrainingManager && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <select
              aria-label="Filtrer par session"
              value={inscriptionFilterSessionId}
              onChange={(e) => setInscriptionFilterSessionId(e.target.value)}
              className="px-3 py-2 text-sm bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg text-slate-700 dark:text-slate-200"
            >
              <option value="all">Toutes les sessions</option>
              {sessions.map((s) => (
                <option key={s.id} value={String(s.id)}>
                  #{s.id} — {s.formationTitre} ({s.dateDebut})
                </option>
              ))}
            </select>
            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={managedInscriptionsLoading}
                onClick={() => void loadManagedInscriptions()}
                className={secondaryBtnCls}
              >
                <RefreshCw
                  className={`w-4 h-4 ${managedInscriptionsLoading ? 'animate-spin' : ''}`}
                />
                <span>Actualiser</span>
              </button>
              <button
                type="button"
                disabled={sessions.length === 0}
                onClick={() => openCreateInscription()}
                className={primaryBtnCls}
              >
                <UserPlus className="w-4 h-4" />
                <span>Inscrire un utilisateur</span>
              </button>
            </div>
          </div>

          {managedInscriptionsError && (
            <ErrorAlert
              message={managedInscriptionsError}
              onRetry={() => void loadManagedInscriptions()}
            />
          )}

          <div className={`${panelCls} overflow-hidden`}>
            {managedInscriptionsLoading ? (
              <div className="p-8 text-center text-sm text-slate-500 dark:text-slate-400">
                Chargement des inscriptions…
              </div>
            ) : managedInscriptions.length === 0 ? (
              <div className="p-6">
                <EmptyState
                  title="Aucune inscription"
                  description="Aucune inscription trouvée pour la sélection actuelle."
                  actionLabel={sessions.length > 0 ? 'Inscrire un utilisateur' : undefined}
                  onAction={sessions.length > 0 ? () => openCreateInscription() : undefined}
                />
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                      <th className="py-3 px-4">ID</th>
                      <th className="py-3 px-4">Session / Formation</th>
                      <th className="py-3 px-4">Utilisateur</th>
                      <th className="py-3 px-4">Inscrit le</th>
                      <th className="py-3 px-4">Statut</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {managedInscriptions.map((ins) => {
                      const ses = sessionsById.get(ins.sessionId);
                      return (
                        <tr key={ins.id}>
                          <td className="py-3 px-4 tabular-nums text-xs text-slate-500 dark:text-slate-400">
                            #{ins.id}
                          </td>
                          <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                            {ses?.formationTitre || `Session #${ins.sessionId}`}
                          </td>
                          <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                            {resolveUserName(ins.userId)}{' '}
                            <span className="text-xs text-slate-400 tabular-nums">
                              (#{ins.userId})
                            </span>
                          </td>
                          <td className="py-3 px-4 tabular-nums text-xs text-slate-500 dark:text-slate-400">
                            {formatDateTime(ins.dateInscription)}
                          </td>
                          <td className="py-3 px-4">
                            <StatusBadge label={STATUT_INSCRIPTION_LABELS[ins.statut]} />
                          </td>
                          <td className="py-3 px-4 text-right whitespace-nowrap space-x-3">
                            {ses && (
                              <button
                                type="button"
                                onClick={() => openSessionDetail(ses)}
                                className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                              >
                                Consulter
                              </button>
                            )}
                            {ins.statut !== 'ANNULEE' && (
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => setCancelIns(ins)}
                                className="text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                              >
                                Annuler
                              </button>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 5: FEUILLE DE PRÉSENCE (GESTIONNAIRES) */}
      {activeTab === 'attendance' && isTrainingManager && (
        <div className="space-y-4">
          <div className={`${panelCls} p-4 grid grid-cols-1 sm:grid-cols-2 gap-4`}>
            <Field label="Session de formation">
              <select
                value={attendanceSessionId}
                onChange={(e) => {
                  const ses = sessionsById.get(Number(e.target.value));
                  setAttendanceSessionId(e.target.value);
                  if (ses) setAttendanceDate(ses.dateDebut);
                }}
                className={inputCls}
              >
                {sessions.length === 0 && <option value="">Aucune session disponible</option>}
                {sessions.map((s) => (
                  <option key={s.id} value={String(s.id)}>
                    #{s.id} — {s.formationTitre} ({s.dateDebut} → {s.dateFin})
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Date de séance">
              <input
                type="date"
                min={attendanceSession?.dateDebut}
                max={attendanceSession?.dateFin}
                value={attendanceDate}
                onChange={(e) => setAttendanceDate(e.target.value)}
                disabled={!attendanceSession}
                className={inputCls}
              />
            </Field>
          </div>

          {attendanceError && (
            <ErrorAlert
              message={attendanceError}
              onRetry={() => void loadAttendanceData(attendanceSessionId)}
            />
          )}

          {!attendanceSession ? (
            <EmptyState
              title="Aucune session sélectionnée"
              description="Planifiez d’abord une session pour saisir les présences."
            />
          ) : (
            <>
              <div className={`${panelCls} overflow-hidden`}>
                <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                      Feuille de présence ({attendanceDate || '—'})
                    </h3>
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      Période autorisée : {attendanceSession.dateDebut} → {attendanceSession.dateFin}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      disabled={attendanceLoading}
                      onClick={() => void loadAttendanceData(attendanceSessionId)}
                      className={secondaryBtnCls}
                    >
                      <RefreshCw
                        className={`w-4 h-4 ${attendanceLoading ? 'animate-spin' : ''}`}
                      />
                      <span>Actualiser</span>
                    </button>
                    <button
                      type="button"
                      disabled={busy || confirmedAttendanceInscriptions.length === 0}
                      onClick={() => void saveAllAttendanceRows()}
                      className={primaryBtnCls}
                    >
                      Enregistrer les présences
                    </button>
                  </div>
                </div>
                {attendanceLoading ? (
                  <div className="p-8 text-center text-sm text-slate-500 dark:text-slate-400">
                    Chargement de la feuille de présence…
                  </div>
                ) : confirmedAttendanceInscriptions.length === 0 ? (
                  <div className="p-6 text-sm text-slate-500 dark:text-slate-400">
                    Aucune inscription confirmée pour cette session.
                  </div>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse">
                      <thead>
                        <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                          <th className="py-3 px-4">Participant confirmé</th>
                          <th className="py-3 px-4">Statut</th>
                          <th className="py-3 px-4">Remarque</th>
                          <th className="py-3 px-4 text-right">Action</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                        {confirmedAttendanceInscriptions.map((ins) => {
                          const existing = findPresenceFor(ins.id, attendanceDate);
                          const draft = getDraftFor(ins.id, attendanceDate);
                          const dirty = isRowDirty(ins.id, attendanceDate);
                          return (
                            <tr key={ins.id}>
                              <td className="py-3 px-4">
                                <div className="font-medium text-slate-900 dark:text-slate-100">
                                  {resolveUserName(ins.userId)}
                                </div>
                                <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                                  Inscription #{ins.id} ·{' '}
                                  {existing ? (dirty ? 'Modifié' : 'Enregistré') : 'Non saisi'}
                                </div>
                              </td>
                              <td className="py-3 px-4">
                                <select
                                  value={draft.statut}
                                  onChange={(e) =>
                                    updateAttendanceDraft(ins.id, attendanceDate, {
                                      statut: e.target.value as StatutPresence,
                                    })
                                  }
                                  className="px-3 py-1.5 text-xs font-medium bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 border border-slate-200 dark:border-slate-700 rounded-lg"
                                >
                                  {ATTENDANCE_STATUSES.map((st) => (
                                    <option key={st} value={st}>
                                      {STATUT_PRESENCE_LABELS[st]}
                                    </option>
                                  ))}
                                </select>
                              </td>
                              <td className="py-3 px-4">
                                <input
                                  type="text"
                                  maxLength={500}
                                  value={draft.remarque}
                                  onChange={(e) =>
                                    updateAttendanceDraft(ins.id, attendanceDate, {
                                      remarque: e.target.value,
                                    })
                                  }
                                  placeholder="Ajouter une remarque..."
                                  className={inputCls}
                                />
                              </td>
                              <td className="py-3 px-4 text-right whitespace-nowrap space-x-3">
                                <button
                                  type="button"
                                  disabled={busy || (Boolean(existing) && !dirty)}
                                  onClick={() => void saveAttendanceRow(ins.id)}
                                  className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline disabled:opacity-40 cursor-pointer"
                                >
                                  {existing ? 'Mettre à jour' : 'Enregistrer'}
                                </button>
                                {existing && (
                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() => setDeletePresence(existing)}
                                    className="text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                                  >
                                    Supprimer
                                  </button>
                                )}
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>

              {/* Historique des présences de la session */}
              <div className={`${panelCls} overflow-hidden`}>
                <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800">
                  <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                    Présences enregistrées pour cette session ({attendancePresences.length})
                  </h3>
                </div>
                {attendancePresences.length === 0 ? (
                  <div className="p-6 text-sm text-slate-500 dark:text-slate-400">
                    Aucune présence enregistrée pour cette session.
                  </div>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse">
                      <thead>
                        <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                          <th className="py-3 px-4">Date</th>
                          <th className="py-3 px-4">Participant</th>
                          <th className="py-3 px-4">Statut</th>
                          <th className="py-3 px-4">Remarque</th>
                          <th className="py-3 px-4 text-right">Actions</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                        {attendancePresences.map((p) => (
                          <tr key={p.id}>
                            <td className="py-3 px-4 tabular-nums text-xs text-slate-600 dark:text-slate-300">
                              {p.dateSeance}
                            </td>
                            <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                              {resolveUserName(p.userId)}{' '}
                              <span className="text-xs text-slate-400 tabular-nums">
                                (#{p.userId})
                              </span>
                            </td>
                            <td className="py-3 px-4">
                              <StatusBadge label={STATUT_PRESENCE_LABELS[p.statut]} />
                            </td>
                            <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                              {p.remarque || '—'}
                            </td>
                            <td className="py-3 px-4 text-right whitespace-nowrap">
                              <div className="inline-flex items-center gap-2">
                                <button
                                  type="button"
                                  aria-label={`Modifier présence #${p.id}`}
                                  onClick={() => openEditPresence(p)}
                                  className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                                >
                                  <Pencil className="w-4 h-4" />
                                </button>
                                <button
                                  type="button"
                                  aria-label={`Supprimer présence #${p.id}`}
                                  onClick={() => setDeletePresence(p)}
                                  className="p-1 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                                >
                                  <Trash2 className="w-4 h-4" />
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </>
          )}
        </div>
      )}

      {renderModals()}
    </div>
  );
}
