import React, { useEffect, useState } from 'react';
import { ArrowLeft, Calendar, List, Pencil, Plus, Trash2 } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  AttendanceStatus,
  Formation,
  FormationCategory,
  FormationLevel,
  FormationStatus,
  SessionFormation,
  SessionMode,
  SessionStatus,
} from '../../types/campus';
import {
  ConfirmModal,
  EmptyState,
  Field,
  Modal,
  StatusBadge,
  TabBar,
  inputCls,
} from '../ui/CommonUI';

const CATEGORIES: FormationCategory[] = ['Soft skills', 'Outils', 'Langues'];
const LEVELS: FormationLevel[] = ['Débutant', 'Intermédiaire', 'Avancé'];
const ATT_STATUSES: AttendanceStatus[] = ['Présent', 'Absent', 'Retard', 'Excusé'];

export function TrainingsModule() {
  const {
    currentUser,
    users,
    resources,
    events,
    formations,
    setFormations,
    sessions,
    setSessions,
    inscriptions,
    setInscriptions,
    presences,
    setPresences,
    getUserName,
    getResourceName,
    getEventTitle,
    showToast,
    requestedTab,
    setRequestedTab,
  } = useCampus();

  const role = currentUser.role;
  const isTrainingManager = role === 'RESPONSABLE_EVENEMENT' || role === 'ADMIN';

  const [activeTab, setActiveTab] = useState<string>('formations');
  const [sessionView, setSessionView] = useState<'list' | 'calendar'>('list');
  const [selectedFormation, setSelectedFormation] = useState<Formation | null>(null);
  const [selectedSession, setSelectedSession] = useState<SessionFormation | null>(null);

  useEffect(() => {
    if (requestedTab) {
      setActiveTab(requestedTab);
      setRequestedTab(null);
    }
  }, [requestedTab, setRequestedTab]);

  // Formation Form
  const [frmOpen, setFrmOpen] = useState(false);
  const [editingFrm, setEditingFrm] = useState<Formation | null>(null);
  const [deleteFrm, setDeleteFrm] = useState<Formation | null>(null);
  const [frmForm, setFrmForm] = useState<Omit<Formation, 'id'>>({
    titre: '',
    description: '',
    categorie: 'Outils',
    niveau: 'Intermédiaire',
    dureeHeures: 10,
    statut: 'Active',
  });

  // Session Form
  const [sesOpen, setSesOpen] = useState(false);
  const [editingSes, setEditingSes] = useState<SessionFormation | null>(null);
  const [sesForm, setSesForm] = useState<Omit<SessionFormation, 'id'>>({
    formationId: formations[0]?.id || '',
    dateDebut: '2026-12-18',
    dateFin: '2026-12-18',
    heureDebut: '09:00',
    heureFin: '12:30',
    formateurId: users[0]?.id || '',
    resourceId: resources[0]?.id || '',
    eventId: '',
    mode: 'Présentiel',
    capaciteMax: 24,
    statut: 'Planifiée',
  });

  // Feuille de présence state
  const [attendanceSessionId, setAttendanceSessionId] = useState(sessions[0]?.id || '');
  const [attendanceDate, setAttendanceDate] = useState(sessions[0]?.dateDebut || '2026-12-10');

  const tabs = [
    { id: 'formations', label: 'Formations', count: formations.length },
    { id: 'sessions', label: 'Sessions', count: sessions.length },
    {
      id: 'my-inscriptions',
      label: 'Mes inscriptions',
      count: inscriptions.filter((i) => i.userId === currentUser.id && i.statut === 'Confirmée')
        .length,
    },
    ...(isTrainingManager
      ? [
          { id: 'manage-inscriptions', label: 'Gestion des inscriptions', count: inscriptions.length },
          { id: 'attendance', label: 'Présences' },
        ]
      : []),
  ];

  const getFormation = (id: string) => formations.find((f) => f.id === id);

  const isSessionRegistered = (sessionId: string) =>
    inscriptions.some(
      (i) => i.sessionId === sessionId && i.userId === currentUser.id && i.statut === 'Confirmée'
    );

  const countSessionInscrits = (sessionId: string) =>
    inscriptions.filter((i) => i.sessionId === sessionId && i.statut === 'Confirmée').length;

  const handleToggleSessionReg = (sessionId: string) => {
    const existing = inscriptions.find(
      (i) => i.sessionId === sessionId && i.userId === currentUser.id
    );
    if (existing && existing.statut === 'Confirmée') {
      setInscriptions((prev) =>
        prev.map((i) => (i.id === existing.id ? { ...i, statut: 'Annulée' } : i))
      );
      showToast('info', 'Votre inscription à la session a été annulée.');
    } else if (existing) {
      setInscriptions((prev) =>
        prev.map((i) => (i.id === existing.id ? { ...i, statut: 'Confirmée' } : i))
      );
      showToast('success', 'Inscription confirmée.');
    } else {
      setInscriptions((prev) => [
        ...prev,
        {
          id: `ins-${Date.now()}`,
          sessionId,
          userId: currentUser.id,
          dateInscription: '2026-12-05',
          statut: 'Confirmée',
        },
      ]);
      showToast('success', 'Vous êtes inscrit à cette session de formation.');
    }
  };

  const handleSaveFormation = (e: React.FormEvent) => {
    e.preventDefault();
    if (!frmForm.titre.trim() || !frmForm.description.trim()) {
      showToast('error', 'Veuillez remplir le titre et la description de la formation.');
      return;
    }
    if (editingFrm) {
      setFormations((prev) =>
        prev.map((f) => (f.id === editingFrm.id ? { ...frmForm, id: editingFrm.id } : f))
      );
      showToast('success', 'Formation mise à jour.');
    } else {
      setFormations((prev) => [{ ...frmForm, id: `frm-${Date.now()}` }, ...prev]);
      showToast('success', 'Formation ajoutée au catalogue.');
    }
    setFrmOpen(false);
  };

  const handleSaveSession = (e: React.FormEvent) => {
    e.preventDefault();
    const payload = { ...sesForm, eventId: sesForm.eventId || undefined };
    if (editingSes) {
      setSessions((prev) =>
        prev.map((s) => (s.id === editingSes.id ? { ...payload, id: editingSes.id } : s))
      );
      showToast('success', 'Session modifiée.');
    } else {
      setSessions((prev) => [{ ...payload, id: `ses-${Date.now()}` }, ...prev]);
      showToast('success', 'Session planifiée.');
    }
    setSesOpen(false);
  };

  const handleAttendanceUpdate = (userId: string, statut: AttendanceStatus, remarque: string) => {
    setPresences((prev) => {
      const idx = prev.findIndex(
        (p) =>
          p.sessionId === attendanceSessionId &&
          p.dateSeance === attendanceDate &&
          p.userId === userId
      );
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = { ...next[idx], statut, remarque };
        return next;
      }
      return [
        ...prev,
        {
          id: `prs-${Date.now()}-${userId}`,
          sessionId: attendanceSessionId,
          dateSeance: attendanceDate,
          userId,
          statut,
          remarque,
        },
      ];
    });
  };

  // Fiche session
  if (selectedSession) {
    const frm = getFormation(selectedSession.formationId);
    const registered = isSessionRegistered(selectedSession.id);
    const sessionInscrits = inscriptions.filter(
      (i) => i.sessionId === selectedSession.id && i.statut === 'Confirmée'
    );
    return (
      <div className="space-y-6">
        <button
          type="button"
          onClick={() => setSelectedSession(null)}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Retour aux sessions</span>
        </button>

        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6 sm:p-8 space-y-6">
          <div className="flex flex-wrap items-start justify-between gap-4 pb-4 border-b border-slate-200 dark:border-slate-800">
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">
                {frm?.categorie} · {frm?.niveau} · <span className="tabular-nums">{frm?.dureeHeures} h</span>
              </div>
              <h2 className="mt-1 font-display text-2xl font-bold text-slate-900 dark:text-slate-100">{frm?.titre}</h2>
            </div>
            <StatusBadge label={selectedSession.statut} />
          </div>

          <p className="text-sm text-slate-600 dark:text-slate-300">{frm?.description}</p>

          <dl className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 pt-4 border-t border-slate-100 dark:border-slate-800 text-sm">
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Planning</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {selectedSession.dateDebut} → {selectedSession.dateFin}
              </dd>
              <dd className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                {selectedSession.heureDebut} – {selectedSession.heureFin}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Formateur</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                {getUserName(selectedSession.formateurId)}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Salle & Mode</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                {getResourceName(selectedSession.resourceId)}
              </dd>
              <dd className="text-xs text-slate-500 dark:text-slate-400">{selectedSession.mode}</dd>
            </div>
            <div>
              <dt className="text-xs text-slate-500 dark:text-slate-400">Capacité</dt>
              <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {sessionInscrits.length} / {selectedSession.capaciteMax} inscrits
              </dd>
              {selectedSession.eventId && (
                <dd className="text-xs text-blue-700 dark:text-blue-400 mt-0.5">
                  Événement : {getEventTitle(selectedSession.eventId)}
                </dd>
              )}
            </div>
          </dl>

          <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex justify-end">
            <button
              type="button"
              onClick={() => handleToggleSessionReg(selectedSession.id)}
              className={`px-5 py-2.5 text-sm font-medium rounded-lg cursor-pointer ${
                registered
                  ? 'text-rose-700 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/60 border border-rose-200 dark:border-rose-800'
                  : 'text-white bg-blue-700 hover:bg-blue-800'
              }`}
            >
              {registered ? 'Annuler mon inscription' : 'S’inscrire à cette session'}
            </button>
          </div>

          {isTrainingManager && (
            <div className="pt-6 border-t border-slate-200 dark:border-slate-800">
              <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100 mb-3">
                Liste des inscrits ({sessionInscrits.length})
              </h3>
              <div className="divide-y divide-slate-100 dark:divide-slate-800 border border-slate-200 dark:border-slate-800 rounded-lg">
                {sessionInscrits.map((ins) => (
                  <div key={ins.id} className="px-4 py-2.5 flex items-center justify-between text-sm">
                    <span className="font-medium text-slate-900 dark:text-slate-100">{getUserName(ins.userId)}</span>
                    <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                      Inscrit le {ins.dateInscription}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <TabBar tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />

      {/* TAB 1: FORMATIONS */}
      {activeTab === 'formations' && (
        <div className="space-y-4">
          {isTrainingManager && (
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => {
                  setEditingFrm(null);
                  setFrmForm({
                    titre: '',
                    description: '',
                    categorie: 'Outils',
                    niveau: 'Débutant',
                    dureeHeures: 8,
                    statut: 'Active',
                  });
                  setFrmOpen(true);
                }}
                className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>Ajouter une formation</span>
              </button>
            </div>
          )}

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {formations.map((frm) => (
              <div
                key={frm.id}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 flex flex-col justify-between"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <div className="text-xs text-slate-500 dark:text-slate-400">
                      {frm.categorie} · {frm.niveau} · <span className="tabular-nums">{frm.dureeHeures} h</span>
                    </div>
                    <StatusBadge label={frm.statut} />
                  </div>
                  <h3 className="mt-2 font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                    {frm.titre}
                  </h3>
                  <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 line-clamp-3">{frm.description}</p>
                </div>
                <div className="mt-5 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => setSelectedFormation(frm)}
                    className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                  >
                    Consulter
                  </button>
                  {isTrainingManager && (
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingFrm(frm);
                          setFrmForm({
                            titre: frm.titre,
                            description: frm.description,
                            categorie: frm.categorie,
                            niveau: frm.niveau,
                            dureeHeures: frm.dureeHeures,
                            statut: frm.statut,
                          });
                          setFrmOpen(true);
                        }}
                        className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                      >
                        <Pencil className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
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
                  sessionView === 'list' ? 'bg-slate-100 dark:bg-slate-800 text-slate-900 dark:text-slate-100' : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <List className="w-3.5 h-3.5" />
                <span>Liste</span>
              </button>
              <button
                type="button"
                onClick={() => setSessionView('calendar')}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md cursor-pointer ${
                  sessionView === 'calendar' ? 'bg-slate-100 dark:bg-slate-800 text-slate-900 dark:text-slate-100' : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <Calendar className="w-3.5 h-3.5" />
                <span>Calendrier</span>
              </button>
            </div>

            {isTrainingManager && (
              <button
                type="button"
                onClick={() => {
                  setEditingSes(null);
                  setSesForm({
                    formationId: formations[0]?.id || '',
                    dateDebut: '2026-12-18',
                    dateFin: '2026-12-18',
                    heureDebut: '09:00',
                    heureFin: '12:30',
                    formateurId: users[0]?.id || '',
                    resourceId: resources[0]?.id || '',
                    eventId: '',
                    mode: 'Présentiel',
                    capaciteMax: 24,
                    statut: 'Planifiée',
                  });
                  setSesOpen(true);
                }}
                className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>Planifier une session</span>
              </button>
            )}
          </div>

          {sessionView === 'list' ? (
            <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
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
                          {getFormation(s.formationId)?.titre || 'Formation'}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getUserName(s.formateurId)}</td>
                        <td className="py-3 px-4 text-xs text-slate-600 dark:text-slate-300 tabular-nums whitespace-nowrap">
                          {s.dateDebut} ({s.heureDebut}–{s.heureFin})
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getResourceName(s.resourceId)}</td>
                        <td className="py-3 px-4">
                          <StatusBadge label={s.mode} />
                        </td>
                        <td className="py-3 px-4 tabular-nums text-slate-700 dark:text-slate-300">
                          {countSessionInscrits(s.id)} / {s.capaciteMax}
                        </td>
                        <td className="py-3 px-4">
                          <StatusBadge label={s.statut} />
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <button
                            type="button"
                            onClick={() => setSelectedSession(s)}
                            className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                          >
                            Consulter
                          </button>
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
                <div key={s.id} className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="font-mono text-xs font-medium text-blue-700 dark:text-blue-400 tabular-nums">
                      {s.dateDebut} · {s.heureDebut}–{s.heureFin}
                    </span>
                    <StatusBadge label={s.statut} />
                  </div>
                  <div className="font-display font-semibold text-slate-900 dark:text-slate-100">
                    {getFormation(s.formationId)?.titre}
                  </div>
                  <div className="text-xs text-slate-500 dark:text-slate-400">
                    {getUserName(s.formateurId)} · {getResourceName(s.resourceId)} ({s.mode})
                  </div>
                  <button
                    type="button"
                    onClick={() => setSelectedSession(s)}
                    className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                  >
                    Ouvrir la fiche session →
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 3: MES INSCRIPTIONS & GESTION INSCRIPTIONS */}
      {(activeTab === 'my-inscriptions' || activeTab === 'manage-inscriptions') && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
          {inscriptions.filter((i) =>
            activeTab === 'my-inscriptions' ? i.userId === currentUser.id : true
          ).length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="Aucune inscription"
                description="Aucune inscription de formation trouvée."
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
                    <th className="py-3 px-4">Utilisateur</th>
                    <th className="py-3 px-4">Date de début</th>
                    <th className="py-3 px-4">Statut</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {inscriptions
                    .filter((i) =>
                      activeTab === 'my-inscriptions' ? i.userId === currentUser.id : true
                    )
                    .map((ins) => {
                      const ses = sessions.find((s) => s.id === ins.sessionId);
                      const frm = ses ? getFormation(ses.formationId) : undefined;
                      return (
                        <tr key={ins.id}>
                          <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                            {frm?.titre || 'Session'}
                          </td>
                          <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getUserName(ins.userId)}</td>
                          <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">
                            {ses?.dateDebut || '—'}
                          </td>
                          <td className="py-3 px-4">
                            <StatusBadge label={ins.statut} />
                          </td>
                          <td className="py-3 px-4 text-right whitespace-nowrap space-x-3">
                            {ses && (
                              <button
                                type="button"
                                onClick={() => setSelectedSession(ses)}
                                className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                              >
                                Consulter
                              </button>
                            )}
                            {ins.statut === 'Confirmée' && (
                              <button
                                type="button"
                                onClick={() => {
                                  setInscriptions((prev) =>
                                    prev.map((x) =>
                                      x.id === ins.id ? { ...x, statut: 'Annulée' } : x
                                    )
                                  );
                                  showToast('info', 'Inscription annulée.');
                                }}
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
      )}

      {/* TAB 4: FEUILLE DE PRÉSENCE */}
      {activeTab === 'attendance' && isTrainingManager && (
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Session de formation">
              <select
                value={attendanceSessionId}
                onChange={(e) => {
                  const ses = sessions.find((s) => s.id === e.target.value);
                  setAttendanceSessionId(e.target.value);
                  if (ses) setAttendanceDate(ses.dateDebut);
                }}
                className={inputCls}
              >
                {sessions.map((s) => (
                  <option key={s.id} value={s.id}>
                    {getFormation(s.formationId)?.titre} ({s.dateDebut})
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Date de séance">
              <input
                type="date"
                value={attendanceDate}
                onChange={(e) => setAttendanceDate(e.target.value)}
                className={inputCls}
              />
            </Field>
          </div>

          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
            <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                Feuille de présence
              </h3>
              <button
                type="button"
                onClick={() => showToast('success', 'Feuille de présence enregistrée.')}
                className="px-4 py-2 text-xs font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
              >
                Enregistrer les présences
              </button>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <th className="py-3 px-4">Participant inscrit</th>
                    <th className="py-3 px-4">Statut</th>
                    <th className="py-3 px-4">Remarque</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {inscriptions
                    .filter((i) => i.sessionId === attendanceSessionId && i.statut === 'Confirmée')
                    .map((ins) => {
                      const row = presences.find(
                        (p) =>
                          p.sessionId === attendanceSessionId &&
                          p.dateSeance === attendanceDate &&
                          p.userId === ins.userId
                      );
                      const status = row?.statut || 'Présent';
                      const remark = row?.remarque || '';
                      return (
                        <tr key={ins.id}>
                          <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                            {getUserName(ins.userId)}
                          </td>
                          <td className="py-3 px-4">
                            <select
                              value={status}
                              onChange={(e) =>
                                handleAttendanceUpdate(
                                  ins.userId,
                                  e.target.value as AttendanceStatus,
                                  remark
                                )
                              }
                              className="px-3 py-1.5 text-xs font-medium bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 border border-slate-200 dark:border-slate-700 rounded-lg"
                            >
                              {ATT_STATUSES.map((st) => (
                                <option key={st} value={st}>
                                  {st}
                                </option>
                              ))}
                            </select>
                          </td>
                          <td className="py-3 px-4">
                            <input
                              type="text"
                              value={remark}
                              onChange={(e) =>
                                handleAttendanceUpdate(ins.userId, status, e.target.value)
                              }
                              placeholder="Ajouter une remarque..."
                              className={inputCls}
                            />
                          </td>
                        </tr>
                      );
                    })}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* MODAL: DÉTAIL FORMATION */}
      <Modal
        open={!!selectedFormation}
        onClose={() => setSelectedFormation(null)}
        title={selectedFormation?.titre || 'Formation'}
      >
        {selectedFormation && (
          <div className="space-y-4 text-sm">
            <div className="flex items-center justify-between">
              <span className="text-xs text-slate-500 dark:text-slate-400">
                {selectedFormation.categorie} · {selectedFormation.niveau} ·{' '}
                {selectedFormation.dureeHeures} h
              </span>
              <StatusBadge label={selectedFormation.statut} />
            </div>
            <p className="text-slate-600 dark:text-slate-300 leading-relaxed">{selectedFormation.description}</p>
            <div className="pt-3 border-t border-slate-200 dark:border-slate-800">
              <div className="text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">Sessions associées</div>
              {sessions
                .filter((s) => s.formationId === selectedFormation.id)
                .map((s) => (
                  <div key={s.id} className="py-2 flex items-center justify-between text-slate-800 dark:text-slate-200">
                    <span className="tabular-nums">
                      {s.dateDebut} ({s.mode})
                    </span>
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedFormation(null);
                        setActiveTab('sessions');
                        setSelectedSession(s);
                      }}
                      className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                    >
                      Voir la session →
                    </button>
                  </div>
                ))}
            </div>
          </div>
        )}
      </Modal>

      {/* MODAL: FORMULAIRE FORMATION */}
      <Modal
        open={frmOpen}
        onClose={() => setFrmOpen(false)}
        title={editingFrm ? 'Modifier la formation' : 'Nouvelle formation'}
      >
        <form onSubmit={handleSaveFormation} className="space-y-4">
          <Field label="Titre" required>
            <input
              type="text"
              value={frmForm.titre}
              onChange={(e) => setFrmForm({ ...frmForm, titre: e.target.value })}
              className={inputCls}
            />
          </Field>
          <Field label="Description" required>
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
                  setFrmForm({ ...frmForm, categorie: e.target.value as FormationCategory })
                }
                className={inputCls}
              >
                {CATEGORIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Niveau" required>
              <select
                value={frmForm.niveau}
                onChange={(e) =>
                  setFrmForm({ ...frmForm, niveau: e.target.value as FormationLevel })
                }
                className={inputCls}
              >
                {LEVELS.map((l) => (
                  <option key={l} value={l}>
                    {l}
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
                value={frmForm.dureeHeures}
                onChange={(e) =>
                  setFrmForm({ ...frmForm, dureeHeures: Number(e.target.value) || 1 })
                }
                className={inputCls}
              />
            </Field>
            <Field label="Statut" required>
              <select
                value={frmForm.statut}
                onChange={(e) =>
                  setFrmForm({ ...frmForm, statut: e.target.value as FormationStatus })
                }
                className={inputCls}
              >
                <option value="Active">Active</option>
                <option value="Archivée">Archivée</option>
              </select>
            </Field>
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setFrmOpen(false)}
              className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              Annuler
            </button>
            <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL: FORMULAIRE SESSION */}
      <Modal
        open={sesOpen}
        onClose={() => setSesOpen(false)}
        title={editingSes ? 'Modifier la session' : 'Planifier une session'}
      >
        <form onSubmit={handleSaveSession} className="space-y-4">
          <Field label="Formation" required>
            <select
              value={sesForm.formationId}
              onChange={(e) => setSesForm({ ...sesForm, formationId: e.target.value })}
              className={inputCls}
            >
              {formations.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.titre}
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
              />
            </Field>
            <Field label="Date de fin" required>
              <input
                type="date"
                value={sesForm.dateFin}
                onChange={(e) => setSesForm({ ...sesForm, dateFin: e.target.value })}
                className={inputCls}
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
              />
            </Field>
            <Field label="Heure de fin" required>
              <input
                type="time"
                value={sesForm.heureFin}
                onChange={(e) => setSesForm({ ...sesForm, heureFin: e.target.value })}
                className={inputCls}
              />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Formateur" required>
              <select
                value={sesForm.formateurId}
                onChange={(e) => setSesForm({ ...sesForm, formateurId: e.target.value })}
                className={inputCls}
              >
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.prenom} {u.nom}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Salle" required>
              <select
                value={sesForm.resourceId}
                onChange={(e) => setSesForm({ ...sesForm, resourceId: e.target.value })}
                className={inputCls}
              >
                {resources
                  .filter((r) => r.type === 'Salle')
                  .map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.nom}
                    </option>
                  ))}
              </select>
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Field label="Mode" required>
              <select
                value={sesForm.mode}
                onChange={(e) => setSesForm({ ...sesForm, mode: e.target.value as SessionMode })}
                className={inputCls}
              >
                <option value="Présentiel">Présentiel</option>
                <option value="En ligne">En ligne</option>
              </select>
            </Field>
            <Field label="Capacité max" required>
              <input
                type="number"
                min={1}
                value={sesForm.capaciteMax}
                onChange={(e) =>
                  setSesForm({ ...sesForm, capaciteMax: Number(e.target.value) || 1 })
                }
                className={inputCls}
              />
            </Field>
            <Field label="Statut" required>
              <select
                value={sesForm.statut}
                onChange={(e) =>
                  setSesForm({ ...sesForm, statut: e.target.value as SessionStatus })
                }
                className={inputCls}
              >
                <option value="Planifiée">Planifiée</option>
                <option value="En cours">En cours</option>
                <option value="Terminée">Terminée</option>
                <option value="Annulée">Annulée</option>
              </select>
            </Field>
          </div>
          <Field label="Événement associé (optionnel)">
            <select
              value={sesForm.eventId}
              onChange={(e) => setSesForm({ ...sesForm, eventId: e.target.value })}
              className={inputCls}
            >
              <option value="">Aucun</option>
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>
                  {ev.titre}
                </option>
              ))}
            </select>
          </Field>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setSesOpen(false)}
              className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              Annuler
            </button>
            <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={!!deleteFrm}
        onClose={() => setDeleteFrm(null)}
        onConfirm={() => {
          if (deleteFrm) {
            setFormations((prev) => prev.filter((f) => f.id !== deleteFrm.id));
            showToast('success', 'Formation supprimée.');
          }
        }}
        title="Supprimer la formation"
        message={`Confirmez-vous la suppression de « ${deleteFrm?.titre} » ?`}
        confirmLabel="Supprimer"
        danger
      />
    </div>
  );
}
