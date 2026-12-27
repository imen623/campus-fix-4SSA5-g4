import React, { useEffect, useState } from 'react';
import { ArrowLeft, Pencil, Plus, Trash2, Users } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { CampusEvent, Club, EventStatus } from '../../types/campus';
import {
  ConfirmModal,
  EmptyState,
  Field,
  Modal,
  ResponsiveImage,
  SearchInput,
  SelectFilter,
  StatusBadge,
  TabBar,
  inputCls,
} from '../ui/CommonUI';

export function EventsModule() {
  const {
    currentUser,
    users,
    resources,
    clubs,
    setClubs,
    events,
    setEvents,
    eventParticipants,
    setEventParticipants,
    getClubName,
    getResourceName,
    getUserName,
    showToast,
    requestedTab,
    setRequestedTab,
    focusedRecordId,
    setFocusedRecordId,
  } = useCampus();

  const role = currentUser.role;
  const isEventManager = role === 'RESPONSABLE_EVENEMENT' || role === 'ADMIN';

  const [activeTab, setActiveTab] = useState<string>('catalog');
  const [selectedEventId, setSelectedEventId] = useState<string | null>(null);
  const [participantsModalEvent, setParticipantsModalEvent] = useState<CampusEvent | null>(null);

  useEffect(() => {
    if (requestedTab) {
      setActiveTab(requestedTab);
      setRequestedTab(null);
    }
    if (focusedRecordId) {
      setSelectedEventId(focusedRecordId);
      setFocusedRecordId(null);
    }
  }, [requestedTab, focusedRecordId, setRequestedTab, setFocusedRecordId]);

  const [search, setSearch] = useState('');
  const [clubFilter, setClubFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  // Event Form
  const [evFormOpen, setEvFormOpen] = useState(false);
  const [editingEv, setEditingEv] = useState<CampusEvent | null>(null);
  const [deleteEv, setDeleteEv] = useState<CampusEvent | null>(null);
  const [evForm, setEvForm] = useState({
    titre: '',
    description: '',
    dateDebut: '2026-12-20 14:00',
    dateFin: '2026-12-20 18:00',
    clubId: clubs[0]?.id || '',
    resourceId: resources.find((r) => r.type === 'Salle')?.id || resources[0]?.id || '',
    organisateurId: currentUser.id,
    capaciteMax: 60,
    statut: 'Publié' as EventStatus,
  });

  // Club Form
  const [clubFormOpen, setClubFormOpen] = useState(false);
  const [editingClub, setEditingClub] = useState<Club | null>(null);
  const [detailClub, setDetailClub] = useState<Club | null>(null);
  const [deleteClub, setDeleteClub] = useState<Club | null>(null);
  const [clubForm, setClubForm] = useState({ nom: '', description: '' });

  const tabs = [
    { id: 'catalog', label: 'Événements', count: events.filter((e) => e.statut === 'Publié').length },
    {
      id: 'participations',
      label: 'Mes participations',
      count: eventParticipants.filter((p) => p.userId === currentUser.id && p.statut === 'Confirmée')
        .length,
    },
    ...(isEventManager
      ? [
          { id: 'clubs', label: 'Clubs', count: clubs.length },
          { id: 'manage', label: 'Gestion des événements', count: events.length },
        ]
      : []),
  ];

  const isRegistered = (eventId: string) =>
    eventParticipants.some(
      (p) => p.eventId === eventId && p.userId === currentUser.id && p.statut === 'Confirmée'
    );

  const countParticipants = (eventId: string) =>
    eventParticipants.filter((p) => p.eventId === eventId && p.statut === 'Confirmée').length;

  const handleToggleRegistration = (eventId: string) => {
    const existing = eventParticipants.find(
      (p) => p.eventId === eventId && p.userId === currentUser.id
    );
    if (existing && existing.statut === 'Confirmée') {
      setEventParticipants((prev) =>
        prev.map((p) => (p.id === existing.id ? { ...p, statut: 'Annulée' } : p))
      );
      showToast('info', 'Votre inscription à l’événement a été annulée.');
    } else if (existing) {
      setEventParticipants((prev) =>
        prev.map((p) => (p.id === existing.id ? { ...p, statut: 'Confirmée' } : p))
      );
      showToast('success', 'Inscription confirmée.');
    } else {
      setEventParticipants((prev) => [
        ...prev,
        {
          id: `ep-${Date.now()}`,
          eventId,
          userId: currentUser.id,
          dateInscription: '2026-12-05',
          statut: 'Confirmée',
        },
      ]);
      showToast('success', 'Inscription à l’événement confirmée.');
    }
  };

  const handleSaveEvent = (e: React.FormEvent) => {
    e.preventDefault();
    if (!evForm.titre.trim() || !evForm.description.trim()) {
      showToast('error', 'Veuillez renseigner le titre et la description de l’événement.');
      return;
    }
    if (editingEv) {
      setEvents((prev) => prev.map((ev) => (ev.id === editingEv.id ? { ...editingEv, ...evForm } : ev)));
      showToast('success', 'Événement mis à jour.');
    } else {
      const created: CampusEvent = {
        id: `evt-${Date.now()}`,
        ...evForm,
      };
      setEvents((prev) => [created, ...prev]);
      showToast('success', 'Événement créé.');
    }
    setEvFormOpen(false);
  };

  const handleSaveClub = (e: React.FormEvent) => {
    e.preventDefault();
    if (!clubForm.nom.trim() || !clubForm.description.trim()) {
      showToast('error', 'Veuillez remplir le nom et la description du club.');
      return;
    }
    if (editingClub) {
      setClubs((prev) => prev.map((c) => (c.id === editingClub.id ? { ...editingClub, ...clubForm } : c)));
      showToast('success', 'Club modifié.');
    } else {
      setClubs((prev) => [...prev, { id: `club-${Date.now()}`, ...clubForm }]);
      showToast('success', 'Club ajouté.');
    }
    setClubFormOpen(false);
  };

  const selectedEvent = events.find((e) => e.id === selectedEventId) || null;

  // Fiche événement
  if (selectedEvent) {
    const registered = isRegistered(selectedEvent.id);
    const totalReg = countParticipants(selectedEvent.id);
    return (
      <div className="space-y-6">
        <button
          type="button"
          onClick={() => setSelectedEventId(null)}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Retour aux événements</span>
        </button>

        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
          {selectedEvent.image && (
            <div className="h-64 bg-slate-100 dark:bg-slate-800">
              <ResponsiveImage
                src={selectedEvent.image}
                alt={selectedEvent.titre}
                className="w-full h-full object-cover"
              />
            </div>
          )}
          <div className="p-6 sm:p-8 space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4 pb-4 border-b border-slate-200 dark:border-slate-800">
              <div>
                <div className="text-xs text-slate-500 dark:text-slate-400 flex flex-wrap items-center gap-2">
                  <span>{getClubName(selectedEvent.clubId)}</span>
                  <span aria-hidden="true">·</span>
                  <span>Organisé par {getUserName(selectedEvent.organisateurId)}</span>
                </div>
                <h2 className="mt-1 font-display text-2xl font-bold text-slate-900 dark:text-slate-100">
                  {selectedEvent.titre}
                </h2>
              </div>
              <StatusBadge label={selectedEvent.statut} />
            </div>

            <p className="text-sm sm:text-base text-slate-600 dark:text-slate-300 leading-relaxed">
              {selectedEvent.description}
            </p>

            <dl className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 pt-4 border-t border-slate-100 dark:border-slate-800 text-sm">
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Début</dt>
                <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                  {selectedEvent.dateDebut}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Fin</dt>
                <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                  {selectedEvent.dateFin}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Salle</dt>
                <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                  {getResourceName(selectedEvent.resourceId)}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Capacité</dt>
                <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                  {totalReg} / {selectedEvent.capaciteMax} inscrits
                </dd>
              </div>
            </dl>

            {selectedEvent.statut === 'Publié' && (
              <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex items-center justify-end gap-3">
                <button
                  type="button"
                  onClick={() => handleToggleRegistration(selectedEvent.id)}
                  className={`px-5 py-2.5 text-sm font-medium rounded-lg cursor-pointer ${
                    registered
                      ? 'text-rose-700 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/60 border border-rose-200 dark:border-rose-800 hover:bg-rose-100 dark:hover:bg-rose-950'
                      : 'text-white bg-blue-700 hover:bg-blue-800'
                  }`}
                >
                  {registered ? 'Annuler mon inscription' : 'S’inscrire à l’événement'}
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  const catalogEvents = events.filter((e) => {
    const q = search.trim().toLowerCase();
    const matchesSearch = !q || e.titre.toLowerCase().includes(q) || e.description.toLowerCase().includes(q);
    const matchesClub = !clubFilter || e.clubId === clubFilter;
    const matchesStatus = activeTab === 'catalog' ? e.statut === 'Publié' : !statusFilter || e.statut === statusFilter;
    return matchesSearch && matchesClub && matchesStatus;
  });

  const myParticipations = eventParticipants.filter((p) => p.userId === currentUser.id);

  return (
    <div className="space-y-6">
      <TabBar tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />

      {/* TAB 1: CATALOGUE ÉVÉNEMENTS */}
      {activeTab === 'catalog' && (
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 flex flex-wrap items-center gap-3">
            <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un événement..." />
            <SelectFilter
              label="Tous les clubs"
              value={clubFilter}
              onChange={setClubFilter}
              options={clubs.map((c) => ({ value: c.id, label: c.nom }))}
            />
          </div>

          {catalogEvents.length === 0 ? (
            <EmptyState
              title="Aucun événement publié"
              description="Aucun événement ne correspond aux critères sélectionnés."
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {catalogEvents.map((ev) => (
                <div
                  key={ev.id}
                  className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden flex flex-col justify-between"
                >
                  <div>
                    {ev.image && (
                      <div className="h-40 bg-slate-100 dark:bg-slate-800">
                        <ResponsiveImage
                          src={ev.image}
                          alt={ev.titre}
                          className="w-full h-full object-cover"
                        />
                      </div>
                    )}
                    <div className="p-5">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs text-slate-500 dark:text-slate-400">{getClubName(ev.clubId)}</span>
                        <StatusBadge label={ev.statut} />
                      </div>
                      <h3 className="mt-2 font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                        {ev.titre}
                      </h3>
                      <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-300 line-clamp-2">{ev.description}</p>
                      <div className="mt-3 text-xs text-slate-500 dark:text-slate-400 space-y-1">
                        <div className="tabular-nums">Date : {ev.dateDebut}</div>
                        <div>Salle : {getResourceName(ev.resourceId)}</div>
                      </div>
                    </div>
                  </div>
                  <div className="px-5 py-3.5 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between">
                    <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                      {countParticipants(ev.id)} / {ev.capaciteMax} places
                    </span>
                    <button
                      type="button"
                      onClick={() => setSelectedEventId(ev.id)}
                      className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                    >
                      Consulter
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 2: MES PARTICIPATIONS */}
      {activeTab === 'participations' && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
          {myParticipations.length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="Aucune participation enregistrée"
                description="Explorez le catalogue pour vous inscrire aux prochains événements du campus."
                actionLabel="Voir les événements"
                onAction={() => setActiveTab('catalog')}
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <th className="py-3 px-4">Événement</th>
                    <th className="py-3 px-4">Date</th>
                    <th className="py-3 px-4">Salle</th>
                    <th className="py-3 px-4">Statut de participation</th>
                    <th className="py-3 px-4 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {myParticipations.map((part) => {
                    const ev = events.find((e) => e.id === part.eventId);
                    if (!ev) return null;
                    return (
                      <tr key={part.id}>
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">{ev.titre}</td>
                        <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">{ev.dateDebut}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getResourceName(ev.resourceId)}</td>
                        <td className="py-3 px-4">
                          <StatusBadge label={part.statut} />
                        </td>
                        <td className="py-3 px-4 text-right">
                          {part.statut === 'Confirmée' && (
                            <button
                              type="button"
                              onClick={() => handleToggleRegistration(ev.id)}
                              className="text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                            >
                              Annuler mon inscription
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

      {/* TAB 3: CLUBS */}
      {activeTab === 'clubs' && isEventManager && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button
              type="button"
              onClick={() => {
                setEditingClub(null);
                setClubForm({ nom: '', description: '' });
                setClubFormOpen(true);
              }}
              className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Ajouter un club</span>
            </button>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {clubs.map((c) => (
              <div
                key={c.id}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 flex flex-col justify-between"
              >
                <div>
                  <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">{c.nom}</h3>
                  <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">{c.description}</p>
                </div>
                <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-end gap-3 text-xs">
                  <button
                    type="button"
                    onClick={() => setDetailClub(c)}
                    className="font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                  >
                    Consulter
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingClub(c);
                      setClubForm({ nom: c.nom, description: c.description });
                      setClubFormOpen(true);
                    }}
                    className="font-medium text-slate-700 dark:text-slate-300 hover:underline cursor-pointer"
                  >
                    Modifier
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteClub(c)}
                    className="font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                  >
                    Supprimer
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 4: GESTION DES ÉVÉNEMENTS */}
      {activeTab === 'manage' && isEventManager && (
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5 flex-1">
              <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un événement..." />
              <SelectFilter
                label="Tous les clubs"
                value={clubFilter}
                onChange={setClubFilter}
                options={clubs.map((c) => ({ value: c.id, label: c.nom }))}
              />
              <SelectFilter
                label="Tous les statuts"
                value={statusFilter}
                onChange={setStatusFilter}
                options={[
                  { value: 'Brouillon', label: 'Brouillon' },
                  { value: 'Publié', label: 'Publié' },
                  { value: 'Annulé', label: 'Annulé' },
                ]}
              />
            </div>
            <button
              type="button"
              onClick={() => {
                setEditingEv(null);
                setEvForm({
                  titre: '',
                  description: '',
                  dateDebut: '2026-12-20 14:00',
                  dateFin: '2026-12-20 18:00',
                  clubId: clubs[0]?.id || '',
                  resourceId: resources.find((r) => r.type === 'Salle')?.id || resources[0]?.id || '',
                  organisateurId: currentUser.id,
                  capaciteMax: 60,
                  statut: 'Brouillon',
                });
                setEvFormOpen(true);
              }}
              className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 whitespace-nowrap cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Créer un événement</span>
            </button>
          </div>

          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <th className="py-3 px-4">Titre</th>
                    <th className="py-3 px-4">Club</th>
                    <th className="py-3 px-4">Salle</th>
                    <th className="py-3 px-4">Début</th>
                    <th className="py-3 px-4">Inscrits</th>
                    <th className="py-3 px-4">Statut</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {catalogEvents.map((ev) => (
                    <tr key={ev.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                      <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">{ev.titre}</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getClubName(ev.clubId)}</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{getResourceName(ev.resourceId)}</td>
                      <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300 whitespace-nowrap">
                        {ev.dateDebut}
                      </td>
                      <td className="py-3 px-4 tabular-nums text-slate-700 dark:text-slate-300">
                        {countParticipants(ev.id)} / {ev.capaciteMax}
                      </td>
                      <td className="py-3 px-4">
                        <StatusBadge label={ev.statut} />
                      </td>
                      <td className="py-3 px-4 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => setParticipantsModalEvent(ev)}
                            title="Participants"
                            className="inline-flex items-center gap-1 text-xs font-medium text-slate-700 dark:text-slate-300 hover:text-blue-700 dark:hover:text-blue-400 cursor-pointer"
                          >
                            <Users className="w-3.5 h-3.5" />
                            <span>Participants</span>
                          </button>
                          {ev.statut !== 'Publié' && (
                            <button
                              type="button"
                              onClick={() => {
                                setEvents((prev) =>
                                  prev.map((x) => (x.id === ev.id ? { ...x, statut: 'Publié' } : x))
                                );
                                showToast('success', 'Événement publié.');
                              }}
                              className="text-xs font-medium text-emerald-700 dark:text-emerald-400 hover:underline cursor-pointer"
                            >
                              Publier
                            </button>
                          )}
                          {ev.statut !== 'Annulé' && (
                            <button
                              type="button"
                              onClick={() => {
                                setEvents((prev) =>
                                  prev.map((x) => (x.id === ev.id ? { ...x, statut: 'Annulé' } : x))
                                );
                                showToast('info', 'Événement annulé.');
                              }}
                              className="text-xs font-medium text-amber-700 dark:text-amber-400 hover:underline cursor-pointer"
                            >
                              Annuler
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => {
                              setEditingEv(ev);
                              setEvForm({
                                titre: ev.titre,
                                description: ev.description,
                                dateDebut: ev.dateDebut,
                                dateFin: ev.dateFin,
                                clubId: ev.clubId,
                                resourceId: ev.resourceId,
                                organisateurId: ev.organisateurId,
                                capaciteMax: ev.capaciteMax,
                                statut: ev.statut,
                              });
                              setEvFormOpen(true);
                            }}
                            className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => setDeleteEv(ev)}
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
          </div>
        </div>
      )}

      {/* MODAL: PARTICIPANTS */}
      <Modal
        open={!!participantsModalEvent}
        onClose={() => setParticipantsModalEvent(null)}
        title="Participants inscrits"
        subtitle={participantsModalEvent?.titre}
        maxWidth="max-w-2xl"
      >
        {participantsModalEvent && (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                  <th className="py-2.5 px-3">Nom</th>
                  <th className="py-2.5 px-3">Email</th>
                  <th className="py-2.5 px-3">Date d’inscription</th>
                  <th className="py-2.5 px-3">Statut</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                {eventParticipants
                  .filter((p) => p.eventId === participantsModalEvent.id)
                  .map((p) => {
                    const u = users.find((x) => x.id === p.userId);
                    return (
                      <tr key={p.id}>
                        <td className="py-2.5 px-3 font-medium text-slate-900 dark:text-slate-100">
                          {u ? `${u.prenom} ${u.nom}` : 'Utilisateur'}
                        </td>
                        <td className="py-2.5 px-3 text-slate-600 dark:text-slate-300">{u?.email || '—'}</td>
                        <td className="py-2.5 px-3 tabular-nums text-slate-600 dark:text-slate-300">{p.dateInscription}</td>
                        <td className="py-2.5 px-3">
                          <StatusBadge label={p.statut} />
                        </td>
                      </tr>
                    );
                  })}
              </tbody>
            </table>
          </div>
        )}
      </Modal>

      {/* MODAL: FORMULAIRE ÉVÉNEMENT */}
      <Modal
        open={evFormOpen}
        onClose={() => setEvFormOpen(false)}
        title={editingEv ? 'Modifier l’événement' : 'Nouvel événement'}
      >
        <form onSubmit={handleSaveEvent} className="space-y-4">
          <Field label="Titre" required>
            <input
              type="text"
              value={evForm.titre}
              onChange={(e) => setEvForm({ ...evForm, titre: e.target.value })}
              className={inputCls}
            />
          </Field>
          <Field label="Description" required>
            <textarea
              rows={3}
              value={evForm.description}
              onChange={(e) => setEvForm({ ...evForm, description: e.target.value })}
              className={inputCls}
            />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Date et heure de début" required>
              <input
                type="text"
                value={evForm.dateDebut}
                onChange={(e) => setEvForm({ ...evForm, dateDebut: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Date et heure de fin" required>
              <input
                type="text"
                value={evForm.dateFin}
                onChange={(e) => setEvForm({ ...evForm, dateFin: e.target.value })}
                className={inputCls}
              />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Club organisateur" required>
              <select
                value={evForm.clubId}
                onChange={(e) => setEvForm({ ...evForm, clubId: e.target.value })}
                className={inputCls}
              >
                {clubs.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nom}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Salle" required>
              <select
                value={evForm.resourceId}
                onChange={(e) => setEvForm({ ...evForm, resourceId: e.target.value })}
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
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Organisateur" required>
              <select
                value={evForm.organisateurId}
                onChange={(e) => setEvForm({ ...evForm, organisateurId: e.target.value })}
                className={inputCls}
              >
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.prenom} {u.nom}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Capacité maximale" required>
              <input
                type="number"
                min={1}
                value={evForm.capaciteMax}
                onChange={(e) => setEvForm({ ...evForm, capaciteMax: Number(e.target.value) || 1 })}
                className={inputCls}
              />
            </Field>
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setEvFormOpen(false)}
              className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              Annuler
            </button>
            <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL: CLUBS */}
      <Modal
        open={clubFormOpen}
        onClose={() => setClubFormOpen(false)}
        title={editingClub ? 'Modifier le club' : 'Ajouter un club'}
      >
        <form onSubmit={handleSaveClub} className="space-y-4">
          <Field label="Nom du club" required>
            <input
              type="text"
              value={clubForm.nom}
              onChange={(e) => setClubForm({ ...clubForm, nom: e.target.value })}
              className={inputCls}
            />
          </Field>
          <Field label="Description" required>
            <textarea
              rows={3}
              value={clubForm.description}
              onChange={(e) => setClubForm({ ...clubForm, description: e.target.value })}
              className={inputCls}
            />
          </Field>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setClubFormOpen(false)}
              className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              Annuler
            </button>
            <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer">
              Enregistrer
            </button>
          </div>
        </form>
      </Modal>

      <Modal open={!!detailClub} onClose={() => setDetailClub(null)} title={detailClub?.nom || 'Club'}>
        {detailClub && (
          <div className="space-y-4 text-sm">
            <p className="text-slate-600 dark:text-slate-300">{detailClub.description}</p>
            <div className="pt-3 border-t border-slate-200 dark:border-slate-800">
              <div className="text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2">Événements associés</div>
              {events
                .filter((e) => e.clubId === detailClub.id)
                .map((e) => (
                  <div key={e.id} className="py-1.5 flex items-center justify-between text-slate-800 dark:text-slate-200">
                    <span>{e.titre}</span>
                    <StatusBadge label={e.statut} />
                  </div>
                ))}
            </div>
          </div>
        )}
      </Modal>

      <ConfirmModal
        open={!!deleteEv}
        onClose={() => setDeleteEv(null)}
        onConfirm={() => {
          if (deleteEv) {
            setEvents((prev) => prev.filter((e) => e.id !== deleteEv.id));
            showToast('success', 'Événement supprimé.');
          }
        }}
        title="Supprimer l’événement"
        message={`Confirmez-vous la suppression de « ${deleteEv?.titre} » ?`}
        confirmLabel="Supprimer"
        danger
      />

      <ConfirmModal
        open={!!deleteClub}
        onClose={() => setDeleteClub(null)}
        onConfirm={() => {
          if (deleteClub) {
            setClubs((prev) => prev.filter((c) => c.id !== deleteClub.id));
            showToast('success', 'Club supprimé.');
          }
        }}
        title="Supprimer le club"
        message={`Confirmez-vous la suppression du club « ${deleteClub?.nom} » ?`}
        confirmLabel="Supprimer"
        danger
      />
    </div>
  );
}
