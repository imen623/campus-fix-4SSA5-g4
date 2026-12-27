import React, { useEffect, useState } from 'react';
import { Check, Eye, LayoutGrid, List, Pencil, Plus, Trash2, X } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  Reservation,
  ReservationStatus,
  Resource,
  ResourceStatus,
  ResourceType,
} from '../../types/campus';
import {
  ConfirmModal,
  EmptyState,
  Field,
  Modal,
  Pagination,
  SearchInput,
  SelectFilter,
  StatusBadge,
  TabBar,
  inputCls,
} from '../ui/CommonUI';

const RES_TYPES: ResourceType[] = ['Salle', 'Équipement'];
const RES_STATUSES: ResourceStatus[] = ['Disponible', 'Occupée', 'En maintenance', 'Hors service'];

export function ResourcesModule() {
  const {
    currentUser,
    users,
    resources,
    setResources,
    reservations,
    setReservations,
    events,
    getUserName,
    getResourceName,
    getEventTitle,
    showToast,
    requestedTab,
    setRequestedTab,
  } = useCampus();

  const role = currentUser.role;
  const isTech = role === 'TECHNICIEN';
  const canManageResources = role === 'RESPONSABLE_MAINTENANCE' || role === 'ADMIN';
  const canManageReservations =
    role === 'RESPONSABLE_MAINTENANCE' || role === 'RESPONSABLE_EVENEMENT' || role === 'ADMIN';

  const [activeTab, setActiveTab] = useState<string>('catalog');
  const [viewMode, setViewMode] = useState<'cards' | 'table'>('cards');

  useEffect(() => {
    if (requestedTab) {
      setActiveTab(requestedTab);
      setRequestedTab(null);
    }
  }, [requestedTab, setRequestedTab]);

  // Filters
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [catFilter, setCatFilter] = useState('');
  const [locFilter, setLocFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(1);

  // Modals
  const [detailRes, setDetailRes] = useState<Resource | null>(null);
  const [resFormOpen, setResFormOpen] = useState(false);
  const [editingRes, setEditingRes] = useState<Resource | null>(null);
  const [deleteRes, setDeleteRes] = useState<Resource | null>(null);
  const [resForm, setResForm] = useState<Omit<Resource, 'id'>>({
    nom: '',
    type: 'Salle',
    categorie: 'Salle de cours',
    description: '',
    localisation: '',
    capacite: 20,
    codeInventaire: '',
    statut: 'Disponible',
  });

  // Reservation Form Modal
  const [rsvFormOpen, setRsvFormOpen] = useState(false);
  const [detailRsv, setDetailRsv] = useState<Reservation | null>(null);
  const [rsvForm, setRsvForm] = useState({
    resourceIds: [] as string[],
    dateDebut: '2026-12-09 09:00',
    dateFin: '2026-12-09 11:00',
    motif: '',
    userId: currentUser.id,
    eventId: '',
  });

  const categories = Array.from(new Set(resources.map((r) => r.categorie)));
  const locations = Array.from(new Set(resources.map((r) => r.localisation)));

  const filteredResources = resources.filter((r) => {
    const q = search.trim().toLowerCase();
    const matchesSearch =
      !q ||
      r.nom.toLowerCase().includes(q) ||
      r.codeInventaire.toLowerCase().includes(q) ||
      r.localisation.toLowerCase().includes(q);
    const matchesType = !typeFilter || r.type === typeFilter;
    const matchesCat = !catFilter || r.categorie === catFilter;
    const matchesLoc = !locFilter || r.localisation === locFilter;
    const matchesStatus = !statusFilter || r.statut === statusFilter;
    return matchesSearch && matchesType && matchesCat && matchesLoc && matchesStatus;
  });

  const pageSize = 6;
  const paginatedRes = filteredResources.slice((page - 1) * pageSize, page * pageSize);

  const tabs = [
    { id: 'catalog', label: 'Ressources', count: resources.length },
    ...(!isTech
      ? [
          {
            id: 'my-reservations',
            label: 'Mes réservations',
            count: reservations.filter((r) => r.userId === currentUser.id).length,
          },
        ]
      : []),
    ...(canManageResources ? [{ id: 'manage-resources', label: 'Gestion des ressources' }] : []),
    ...(canManageReservations
      ? [{ id: 'manage-reservations', label: 'Gestion des réservations', count: reservations.length }]
      : []),
  ];

  const openReserveModal = (preselectedId?: string) => {
    setRsvForm({
      resourceIds: preselectedId ? [preselectedId] : resources[0] ? [resources[0].id] : [],
      dateDebut: '2026-12-09 09:00',
      dateFin: '2026-12-09 11:00',
      motif: '',
      userId: currentUser.id,
      eventId: '',
    });
    setRsvFormOpen(true);
  };

  const toggleResourceInRsv = (id: string) => {
    setRsvForm((prev) => ({
      ...prev,
      resourceIds: prev.resourceIds.includes(id)
        ? prev.resourceIds.filter((x) => x !== id)
        : [...prev.resourceIds, id],
    }));
  };

  const handleSaveReservation = (e: React.FormEvent) => {
    e.preventDefault();
    if (rsvForm.resourceIds.length === 0 || !rsvForm.motif.trim()) {
      showToast('error', 'Veuillez sélectionner au moins une ressource et préciser le motif.');
      return;
    }
    const created: Reservation = {
      id: `rsv-${Date.now()}`,
      resourceIds: rsvForm.resourceIds,
      userId: rsvForm.userId,
      dateDebut: rsvForm.dateDebut,
      dateFin: rsvForm.dateFin,
      motif: rsvForm.motif.trim(),
      statut: 'En attente',
      eventId: rsvForm.eventId || undefined,
    };
    setReservations((prev) => [created, ...prev]);
    setRsvFormOpen(false);
    showToast('success', 'Demande de réservation enregistrée.');
  };

  const updateReservationStatus = (id: string, statut: ReservationStatus) => {
    setReservations((prev) => prev.map((r) => (r.id === id ? { ...r, statut } : r)));
    showToast('success', `Réservation marquée comme « ${statut} ».`);
  };

  const handleSaveResource = (e: React.FormEvent) => {
    e.preventDefault();
    if (!resForm.nom.trim() || !resForm.codeInventaire.trim() || !resForm.localisation.trim()) {
      showToast('error', 'Veuillez remplir le nom, le code inventaire et la localisation.');
      return;
    }
    if (editingRes) {
      setResources((prev) =>
        prev.map((r) => (r.id === editingRes.id ? { ...resForm, id: editingRes.id } : r))
      );
      showToast('success', `Ressource ${resForm.nom} mise à jour.`);
    } else {
      const created: Resource = { ...resForm, id: `res-${Date.now()}` };
      setResources((prev) => [created, ...prev]);
      showToast('success', `Ressource ${resForm.nom} ajoutée.`);
    }
    setResFormOpen(false);
  };

  const displayedReservations =
    activeTab === 'my-reservations'
      ? reservations.filter((r) => r.userId === currentUser.id)
      : reservations;

  return (
    <div className="space-y-6">
      <TabBar
        tabs={tabs}
        activeTab={activeTab}
        onChange={(id) => {
          setActiveTab(id);
          setPage(1);
        }}
      />

      {/* CATALOGUE & GESTION DES RESSOURCES */}
      {(activeTab === 'catalog' || activeTab === 'manage-resources') && (
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 space-y-3">
            <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-2.5 flex-1">
                <SearchInput
                  value={search}
                  onChange={(v) => {
                    setSearch(v);
                    setPage(1);
                  }}
                  placeholder="Rechercher une salle, un équipement ou un code..."
                />
                <SelectFilter
                  label="Salle / Équipement"
                  value={typeFilter}
                  onChange={(v) => {
                    setTypeFilter(v);
                    setPage(1);
                  }}
                  options={RES_TYPES.map((t) => ({ value: t, label: t }))}
                />
                <SelectFilter
                  label="Catégorie"
                  value={catFilter}
                  onChange={(v) => {
                    setCatFilter(v);
                    setPage(1);
                  }}
                  options={categories.map((c) => ({ value: c, label: c }))}
                />
                <SelectFilter
                  label="Localisation"
                  value={locFilter}
                  onChange={(v) => {
                    setLocFilter(v);
                    setPage(1);
                  }}
                  options={locations.map((l) => ({ value: l, label: l }))}
                />
                <SelectFilter
                  label="Statut"
                  value={statusFilter}
                  onChange={(v) => {
                    setStatusFilter(v);
                    setPage(1);
                  }}
                  options={RES_STATUSES.map((s) => ({ value: s, label: s }))}
                />
              </div>

              <div className="flex items-center gap-2 shrink-0">
                {activeTab === 'catalog' && (
                  <div className="inline-flex rounded-lg border border-slate-200 dark:border-slate-700 p-0.5 bg-slate-50 dark:bg-slate-800">
                    <button
                      type="button"
                      onClick={() => setViewMode('cards')}
                      aria-label="Vue cartes"
                      className={`p-1.5 rounded-md cursor-pointer ${
                        viewMode === 'cards' ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 shadow-xs' : 'text-slate-500 dark:text-slate-400'
                      }`}
                    >
                      <LayoutGrid className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setViewMode('table')}
                      aria-label="Vue tableau"
                      className={`p-1.5 rounded-md cursor-pointer ${
                        viewMode === 'table' ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 shadow-xs' : 'text-slate-500 dark:text-slate-400'
                      }`}
                    >
                      <List className="w-4 h-4" />
                    </button>
                  </div>
                )}

                {activeTab === 'manage-resources' && canManageResources && (
                  <button
                    type="button"
                    onClick={() => {
                      setEditingRes(null);
                      setResForm({
                        nom: '',
                        type: 'Salle',
                        categorie: 'Salle de cours',
                        description: '',
                        localisation: '',
                        capacite: 20,
                        codeInventaire: '',
                        statut: 'Disponible',
                      });
                      setResFormOpen(true);
                    }}
                    className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 whitespace-nowrap cursor-pointer"
                  >
                    <Plus className="w-4 h-4" />
                    <span>Ajouter une ressource</span>
                  </button>
                )}

                {activeTab === 'catalog' && !isTech && (
                  <button
                    type="button"
                    onClick={() => openReserveModal()}
                    className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 whitespace-nowrap cursor-pointer"
                  >
                    <Plus className="w-4 h-4" />
                    <span>Nouvelle réservation</span>
                  </button>
                )}
              </div>
            </div>
          </div>

          {filteredResources.length === 0 ? (
            <EmptyState
              title="Aucune ressource trouvée"
              description="Aucune salle ou équipement ne correspond à votre recherche."
            />
          ) : activeTab === 'catalog' && viewMode === 'cards' ? (
            <div className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {paginatedRes.map((r) => (
                  <div
                    key={r.id}
                    className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 flex flex-col justify-between"
                  >
                    <div>
                      <div className="flex items-start justify-between gap-3">
                        <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1.5">
                          <span>{r.type}</span>
                          <span aria-hidden="true">·</span>
                          <span>{r.categorie}</span>
                        </div>
                        <StatusBadge label={r.statut} />
                      </div>
                      <h3 className="mt-2 font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                        {r.nom}
                      </h3>
                      <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{r.localisation}</p>
                      <p className="mt-2.5 text-sm text-slate-600 dark:text-slate-300 line-clamp-2">{r.description}</p>
                    </div>

                    <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
                      <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                        {r.type === 'Salle' ? `${r.capacite} places` : `Qté : ${r.capacite}`}
                      </span>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setDetailRes(r)}
                          className="px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                        >
                          Consulter
                        </button>
                        {!isTech && (
                          <button
                            type="button"
                            disabled={r.statut === 'Hors service' || r.statut === 'En maintenance'}
                            onClick={() => openReserveModal(r.id)}
                            className="px-3 py-1.5 text-xs font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
                          >
                            Réserver
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
              <Pagination
                currentPage={page}
                totalItems={filteredResources.length}
                pageSize={pageSize}
                onPageChange={setPage}
              />
            </div>
          ) : (
            <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                      <th className="py-3 px-4">Code</th>
                      <th className="py-3 px-4">Nom</th>
                      <th className="py-3 px-4">Type</th>
                      <th className="py-3 px-4">Localisation</th>
                      <th className="py-3 px-4">Capacité</th>
                      <th className="py-3 px-4">Statut</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {paginatedRes.map((r) => (
                      <tr key={r.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                        <td className="py-3 px-4 font-mono text-xs text-slate-600 dark:text-slate-300 whitespace-nowrap">
                          {r.codeInventaire}
                        </td>
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">{r.nom}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                          {r.type} · {r.categorie}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{r.localisation}</td>
                        <td className="py-3 px-4 tabular-nums text-slate-700 dark:text-slate-300">{r.capacite}</td>
                        <td className="py-3 px-4">
                          <StatusBadge label={r.statut} />
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => setDetailRes(r)}
                              title="Consulter"
                              className="p-1.5 text-slate-500 dark:text-slate-400 hover:text-blue-700 dark:hover:text-blue-400 cursor-pointer"
                            >
                              <Eye className="w-4 h-4" />
                            </button>
                            {activeTab === 'manage-resources' && canManageResources ? (
                              <>
                                <button
                                  type="button"
                                  onClick={() => {
                                    setEditingRes(r);
                                    setResForm({
                                      nom: r.nom,
                                      type: r.type,
                                      categorie: r.categorie,
                                      description: r.description,
                                      localisation: r.localisation,
                                      capacite: r.capacite,
                                      codeInventaire: r.codeInventaire,
                                      statut: r.statut,
                                    });
                                    setResFormOpen(true);
                                  }}
                                  title="Modifier"
                                  className="p-1.5 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                                >
                                  <Pencil className="w-4 h-4" />
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setDeleteRes(r)}
                                  title="Supprimer"
                                  className="p-1.5 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                                >
                                  <Trash2 className="w-4 h-4" />
                                </button>
                              </>
                            ) : (
                              !isTech && (
                                <button
                                  type="button"
                                  disabled={r.statut === 'Hors service' || r.statut === 'En maintenance'}
                                  onClick={() => openReserveModal(r.id)}
                                  className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline disabled:opacity-40 cursor-pointer"
                                >
                                  Réserver
                                </button>
                              )
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="px-4 pb-4">
                <Pagination
                  currentPage={page}
                  totalItems={filteredResources.length}
                  pageSize={pageSize}
                  onPageChange={setPage}
                />
              </div>
            </div>
          )}
        </div>
      )}

      {/* MES RÉSERVATIONS & GESTION DES RÉSERVATIONS */}
      {(activeTab === 'my-reservations' || activeTab === 'manage-reservations') && (
        <div className="space-y-4">
          {activeTab === 'my-reservations' && (
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => openReserveModal()}
                className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
              >
                <Plus className="w-4 h-4" />
                <span>Réserver une ressource</span>
              </button>
            </div>
          )}

          {displayedReservations.length === 0 ? (
            <EmptyState
              title="Aucune réservation"
              description="Aucune réservation n’est enregistrée dans cette vue."
              actionLabel="Créer une réservation"
              onAction={() => openReserveModal()}
            />
          ) : (
            <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
              <div className="hidden lg:block overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                      <th className="py-3 px-4">Ressources</th>
                      <th className="py-3 px-4">Utilisateur</th>
                      <th className="py-3 px-4">Période</th>
                      <th className="py-3 px-4">Motif</th>
                      <th className="py-3 px-4">Événement associé</th>
                      <th className="py-3 px-4">Statut</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {displayedReservations.map((rsv) => (
                      <tr key={rsv.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                          {rsv.resourceIds.map((id) => getResourceName(id)).join(', ')}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                          {getUserName(rsv.userId)}
                        </td>
                        <td className="py-3 px-4 text-xs text-slate-600 dark:text-slate-300 tabular-nums whitespace-nowrap">
                          {rsv.dateDebut} → {rsv.dateFin}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300 max-w-[200px] truncate">{rsv.motif}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                          {rsv.eventId ? getEventTitle(rsv.eventId) : '—'}
                        </td>
                        <td className="py-3 px-4">
                          <StatusBadge label={rsv.statut} />
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <div className="inline-flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => setDetailRsv(rsv)}
                              className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                            >
                              Consulter
                            </button>
                            {activeTab === 'manage-reservations' && rsv.statut === 'En attente' && (
                              <>
                                <button
                                  type="button"
                                  onClick={() => updateReservationStatus(rsv.id, 'Confirmée')}
                                  className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700 dark:text-emerald-400 hover:underline cursor-pointer"
                                >
                                  <Check className="w-3.5 h-3.5" />
                                  <span>Confirmer</span>
                                </button>
                                <button
                                  type="button"
                                  onClick={() => updateReservationStatus(rsv.id, 'Refusée')}
                                  className="inline-flex items-center gap-1 text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline cursor-pointer"
                                >
                                  <X className="w-3.5 h-3.5" />
                                  <span>Refuser</span>
                                </button>
                              </>
                            )}
                            {(rsv.userId === currentUser.id || canManageReservations) &&
                              rsv.statut !== 'Annulée' &&
                              rsv.statut !== 'Refusée' && (
                                <button
                                  type="button"
                                  onClick={() => updateReservationStatus(rsv.id, 'Annulée')}
                                  className="text-xs font-medium text-slate-600 dark:text-slate-300 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                                >
                                  Annuler
                                </button>
                              )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="lg:hidden divide-y divide-slate-200 dark:divide-slate-800">
                {displayedReservations.map((rsv) => (
                  <div key={rsv.id} className="p-4 space-y-2">
                    <div className="flex items-start justify-between gap-3">
                      <div className="font-medium text-slate-900 dark:text-slate-100 text-sm">
                        {rsv.resourceIds.map((id) => getResourceName(id)).join(', ')}
                      </div>
                      <StatusBadge label={rsv.statut} />
                    </div>
                    <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                      {rsv.dateDebut} → {rsv.dateFin}
                    </div>
                    <div className="text-xs text-slate-600 dark:text-slate-300">{rsv.motif}</div>
                    <div className="pt-1 flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => setDetailRsv(rsv)}
                        className="px-3 py-1.5 text-xs font-medium text-blue-700 dark:text-blue-400 border border-blue-200 dark:border-blue-800 rounded-lg"
                      >
                        Consulter
                      </button>
                      {activeTab === 'manage-reservations' && rsv.statut === 'En attente' && (
                        <>
                          <button
                            type="button"
                            onClick={() => updateReservationStatus(rsv.id, 'Confirmée')}
                            className="px-3 py-1.5 text-xs font-medium text-emerald-700 dark:text-emerald-400 border border-emerald-200 dark:border-emerald-800 rounded-lg"
                          >
                            Confirmer
                          </button>
                          <button
                            type="button"
                            onClick={() => updateReservationStatus(rsv.id, 'Refusée')}
                            className="px-3 py-1.5 text-xs font-medium text-rose-700 dark:text-rose-400 border border-rose-200 dark:border-rose-800 rounded-lg"
                          >
                            Refuser
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* MODAL: FICHE RESSOURCE */}
      <Modal open={!!detailRes} onClose={() => setDetailRes(null)} title="Fiche ressource">
        {detailRes && (
          <div className="space-y-4 text-sm">
            <div className="flex items-start justify-between gap-3 pb-3 border-b border-slate-200 dark:border-slate-800">
              <div>
                <div className="font-mono text-xs text-slate-500 dark:text-slate-400">{detailRes.codeInventaire}</div>
                <h4 className="font-display text-lg font-bold text-slate-900 dark:text-slate-100">{detailRes.nom}</h4>
              </div>
              <StatusBadge label={detailRes.statut} />
            </div>
            <p className="text-slate-600 dark:text-slate-300">{detailRes.description}</p>
            <dl className="grid grid-cols-2 gap-4 pt-2">
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Type</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100">{detailRes.type}</dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Catégorie</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100">{detailRes.categorie}</dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Localisation</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100">{detailRes.localisation}</dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Capacité</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100 tabular-nums">{detailRes.capacite}</dd>
              </div>
            </dl>
          </div>
        )}
      </Modal>

      {/* MODAL: FORMULAIRE RESSOURCE */}
      <Modal
        open={resFormOpen}
        onClose={() => setResFormOpen(false)}
        title={editingRes ? 'Modifier la ressource' : 'Ajouter une ressource'}
      >
        <form onSubmit={handleSaveResource} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Nom" required>
              <input
                type="text"
                value={resForm.nom}
                onChange={(e) => setResForm({ ...resForm, nom: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Code inventaire" required>
              <input
                type="text"
                value={resForm.codeInventaire}
                onChange={(e) => setResForm({ ...resForm, codeInventaire: e.target.value })}
                placeholder="SAL-B201"
                className={inputCls}
              />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Field label="Type" required>
              <select
                value={resForm.type}
                onChange={(e) => setResForm({ ...resForm, type: e.target.value as ResourceType })}
                className={inputCls}
              >
                {RES_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Catégorie" required>
              <input
                type="text"
                value={resForm.categorie}
                onChange={(e) => setResForm({ ...resForm, categorie: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Statut" required>
              <select
                value={resForm.statut}
                onChange={(e) =>
                  setResForm({ ...resForm, statut: e.target.value as ResourceStatus })
                }
                className={inputCls}
              >
                {RES_STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Localisation" required>
              <input
                type="text"
                value={resForm.localisation}
                onChange={(e) => setResForm({ ...resForm, localisation: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Capacité" required>
              <input
                type="number"
                min={1}
                value={resForm.capacite}
                onChange={(e) => setResForm({ ...resForm, capacite: Number(e.target.value) || 1 })}
                className={inputCls}
              />
            </Field>
          </div>
          <Field label="Description">
            <textarea
              rows={2}
              value={resForm.description}
              onChange={(e) => setResForm({ ...resForm, description: e.target.value })}
              className={inputCls}
            />
          </Field>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setResFormOpen(false)}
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

      {/* MODAL: FORMULAIRE RÉSERVATION */}
      <Modal
        open={rsvFormOpen}
        onClose={() => setRsvFormOpen(false)}
        title="Nouvelle réservation"
      >
        <form onSubmit={handleSaveReservation} className="space-y-4">
          <Field label="Ressource(s) sélectionnée(s)" required>
            <div className="max-h-36 overflow-y-auto border border-slate-200 dark:border-slate-700 rounded-lg divide-y divide-slate-100 dark:divide-slate-800">
              {resources.map((r) => (
                <label key={r.id} className="flex items-center gap-2.5 px-3 py-2 text-sm cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800">
                  <input
                    type="checkbox"
                    checked={rsvForm.resourceIds.includes(r.id)}
                    onChange={() => toggleResourceInRsv(r.id)}
                  />
                  <span className="font-medium text-slate-900 dark:text-slate-100">{r.nom}</span>
                  <span className="text-xs text-slate-500 dark:text-slate-400">({r.type})</span>
                </label>
              ))}
            </div>
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Date et heure de début" required>
              <input
                type="text"
                value={rsvForm.dateDebut}
                onChange={(e) => setRsvForm({ ...rsvForm, dateDebut: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Date et heure de fin" required>
              <input
                type="text"
                value={rsvForm.dateFin}
                onChange={(e) => setRsvForm({ ...rsvForm, dateFin: e.target.value })}
                className={inputCls}
              />
            </Field>
          </div>
          <Field label="Motif" required>
            <input
              type="text"
              value={rsvForm.motif}
              onChange={(e) => setRsvForm({ ...rsvForm, motif: e.target.value })}
              placeholder="Ex. Réunion de club ou travaux pratiques"
              className={inputCls}
            />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Utilisateur">
              <select
                disabled={!canManageReservations}
                value={rsvForm.userId}
                onChange={(e) => setRsvForm({ ...rsvForm, userId: e.target.value })}
                className={inputCls}
              >
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.prenom} {u.nom}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Événement associé (optionnel)">
              <select
                value={rsvForm.eventId}
                onChange={(e) => setRsvForm({ ...rsvForm, eventId: e.target.value })}
                className={inputCls}
              >
                <option value="">Aucun événement</option>
                {events.map((ev) => (
                  <option key={ev.id} value={ev.id}>
                    {ev.titre}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setRsvFormOpen(false)}
              className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              Annuler
            </button>
            <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg">
              Soumettre la demande
            </button>
          </div>
        </form>
      </Modal>

      {/* MODAL: DÉTAIL RÉSERVATION */}
      <Modal open={!!detailRsv} onClose={() => setDetailRsv(null)} title="Détail de la réservation">
        {detailRsv && (
          <div className="space-y-4 text-sm">
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-slate-800">
              <span className="font-medium text-slate-900 dark:text-slate-100">{getUserName(detailRsv.userId)}</span>
              <StatusBadge label={detailRsv.statut} />
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Ressources</div>
              <div className="font-medium text-slate-900 dark:text-slate-100">
                {detailRsv.resourceIds.map((id) => getResourceName(id)).join(', ')}
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Période</div>
              <div className="font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {detailRsv.dateDebut} → {detailRsv.dateFin}
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Motif</div>
              <div className="text-slate-700 dark:text-slate-300">{detailRsv.motif}</div>
            </div>
            {detailRsv.eventId && (
              <div>
                <div className="text-xs text-slate-500 dark:text-slate-400">Événement associé</div>
                <div className="font-medium text-blue-700 dark:text-blue-400">{getEventTitle(detailRsv.eventId)}</div>
              </div>
            )}
          </div>
        )}
      </Modal>

      <ConfirmModal
        open={!!deleteRes}
        onClose={() => setDeleteRes(null)}
        onConfirm={() => {
          if (deleteRes) {
            setResources((prev) => prev.filter((r) => r.id !== deleteRes.id));
            showToast('success', 'Ressource supprimée.');
          }
        }}
        title="Supprimer la ressource"
        message={`Confirmez-vous la suppression de « ${deleteRes?.nom} » ?`}
        confirmLabel="Supprimer"
        danger
      />
    </div>
  );
}
