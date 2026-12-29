import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  CalendarClock,
  Check,
  Eye,
  LayoutGrid,
  List,
  Pencil,
  Plus,
  RefreshCw,
  Trash2,
  X,
} from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  RESERVATION_STATUS_LABELS,
  RESSOURCE_STATUS_LABELS,
  RESSOURCE_TYPE_LABELS,
  ReservationForm,
  ReservationResponse,
  ReservationStatus,
  RessourceForm,
  RessourceResponse,
  RessourceStatus,
  RessourceType,
  roomResourceApi,
  roomResourceErrorMessage,
  toReservationRequest,
  toRessourceRequest,
} from '../../lib/roomResourceApi';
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

const RES_TYPES: RessourceType[] = ['SALLE', 'EQUIPEMENT'];
const RES_STATUSES: RessourceStatus[] = ['ACTIVE', 'EN_MAINTENANCE', 'INACTIVE'];
const RSV_STATUSES: ReservationStatus[] = ['EN_ATTENTE', 'CONFIRMEE', 'REFUSEE', 'ANNULEE'];

const panelCls = 'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl';
const secondaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium border border-slate-200 dark:border-slate-700 rounded-lg bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';
const primaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';

const emptyRessourceForm = (): RessourceForm => ({
  nom: '',
  type: 'SALLE',
  categorie: 'Salle de cours',
  description: '',
  localisation: '',
  capacite: '20',
  codeInventaire: '',
  statut: 'ACTIVE',
});

const formatDate = (value: string) => {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
};

function defaultSlot(): { debut: string; fin: string } {
  const start = new Date(Date.now() + 24 * 60 * 60 * 1000);
  start.setMinutes(0, 0, 0);
  start.setHours(Math.max(9, start.getHours()));
  const end = new Date(start.getTime() + 2 * 60 * 60 * 1000);
  const toLocalInput = (d: Date) => {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  };
  return { debut: toLocalInput(start), fin: toLocalInput(end) };
}

function ErrorAlert({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div
      role="alert"
      className="flex items-start gap-2.5 rounded-xl border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/50 px-4 py-3 text-sm text-rose-800 dark:text-rose-200"
    >
      <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" />
      <span className="flex-1">{message}</span>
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

export function ResourcesModule() {
  const { profile, users, hasRole, showToast, requestedTab, setRequestedTab } = useCampus();

  const canManageResources = hasRole('RESPONSABLE_MAINTENANCE', 'ADMIN');
  const canManageReservations = hasRole('RESPONSABLE_MAINTENANCE', 'RESPONSABLE_EVENEMENT', 'ADMIN');
  const isTechOnly = hasRole('TECHNICIEN') && !canManageResources && !canManageReservations;
  const userId = profile && /^[1-9]\d*$/.test(profile.id) ? Number(profile.id) : null;

  const [activeTab, setActiveTab] = useState<string>('catalog');
  const [viewMode, setViewMode] = useState<'cards' | 'table'>('cards');

  const [resources, setResources] = useState<RessourceResponse[]>([]);
  const [resourcesLoading, setResourcesLoading] = useState(true);
  const [resourcesError, setResourcesError] = useState('');

  const [reservations, setReservations] = useState<ReservationResponse[]>([]);
  const [reservationsLoading, setReservationsLoading] = useState(false);
  const [reservationsError, setReservationsError] = useState('');

  const [busy, setBusy] = useState(false);

  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [catFilter, setCatFilter] = useState('');
  const [locFilter, setLocFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [rsvStatusFilter, setRsvStatusFilter] = useState('');
  const [page, setPage] = useState(1);

  const [availDebut, setAvailDebut] = useState('');
  const [availFin, setAvailFin] = useState('');
  const [availFilterActive, setAvailFilterActive] = useState(false);
  const [availIds, setAvailIds] = useState<Set<number> | null>(null);
  const [availError, setAvailError] = useState('');
  const [availLoading, setAvailLoading] = useState(false);

  const [detailRes, setDetailRes] = useState<RessourceResponse | null>(null);
  const [resFormOpen, setResFormOpen] = useState(false);
  const [editingRes, setEditingRes] = useState<RessourceResponse | null>(null);
  const [deleteRes, setDeleteRes] = useState<RessourceResponse | null>(null);
  const [resForm, setResForm] = useState<RessourceForm>(emptyRessourceForm);
  const [resFormError, setResFormError] = useState('');

  const [rsvFormOpen, setRsvFormOpen] = useState(false);
  const [detailRsv, setDetailRsv] = useState<ReservationResponse | null>(null);
  const [rsvForm, setRsvForm] = useState<ReservationForm>(() => {
    const slot = defaultSlot();
    return {
      ressourceIds: [],
      dateDebut: slot.debut,
      dateFin: slot.fin,
      motif: '',
      userId: '',
      eventId: '',
    };
  });
  const [rsvFormError, setRsvFormError] = useState('');

  const loadResources = useCallback(async (signal?: AbortSignal) => {
    setResourcesLoading(true);
    try {
      const list = await roomResourceApi.listRessources(undefined, signal);
      if (signal?.aborted) return;
      setResources([...list].sort((a, b) => a.nom.localeCompare(b.nom)));
      setResourcesError('');
    } catch (reason) {
      if (!signal?.aborted) setResourcesError(roomResourceErrorMessage(reason));
    } finally {
      if (!signal?.aborted) setResourcesLoading(false);
    }
  }, []);

  const loadReservations = useCallback(async (signal?: AbortSignal) => {
    if (isTechOnly && !canManageReservations) return;
    setReservationsLoading(true);
    try {
      const list = canManageReservations
        ? await roomResourceApi.listReservations(undefined, signal)
        : await roomResourceApi.listMyReservations(signal);
      if (signal?.aborted) return;
      setReservations([...list].sort((a, b) => b.dateDebut.localeCompare(a.dateDebut)));
      setReservationsError('');
    } catch (reason) {
      if (!signal?.aborted) setReservationsError(roomResourceErrorMessage(reason));
    } finally {
      if (!signal?.aborted) setReservationsLoading(false);
    }
  }, [canManageReservations, isTechOnly]);

  useEffect(() => {
    const controller = new AbortController();
    void loadResources(controller.signal);
    return () => controller.abort();
  }, [loadResources]);

  useEffect(() => {
    const controller = new AbortController();
    void loadReservations(controller.signal);
    return () => controller.abort();
  }, [loadReservations]);

  useEffect(() => {
    if (!requestedTab) return;
    const valid = [
      'catalog',
      ...(!isTechOnly ? ['my-reservations'] : []),
      ...(canManageResources ? ['manage-resources'] : []),
      ...(canManageReservations ? ['manage-reservations'] : []),
    ];
    if (valid.includes(requestedTab)) setActiveTab(requestedTab);
    setRequestedTab(null);
  }, [requestedTab, isTechOnly, canManageResources, canManageReservations, setRequestedTab]);

  const userName = (id: number, mine?: boolean) => {
    if (mine) return 'Moi';
    if (!id) return '—';
    const found = [profile, ...users].find((u) => u && Number(u.id) === id);
    return (found && `${found.prenom} ${found.nom}`.trim()) || `Utilisateur #${id}`;
  };

  const myReservations = useMemo(
    () => reservations.filter((r) => r.mine || (userId !== null && r.userId === userId)),
    [reservations, userId],
  );

  const categories = useMemo(
    () => Array.from(new Set(resources.map((r) => r.categorie))).sort(),
    [resources],
  );
  const locations = useMemo(
    () => Array.from(new Set(resources.map((r) => r.localisation))).sort(),
    [resources],
  );

  const filteredResources = useMemo(() => {
    const q = search.trim().toLowerCase();
    return resources.filter((r) => {
      const matchesSearch =
        !q ||
        r.nom.toLowerCase().includes(q) ||
        (r.codeInventaire ?? '').toLowerCase().includes(q) ||
        r.localisation.toLowerCase().includes(q);
      const matchesType = !typeFilter || r.type === typeFilter;
      const matchesCat = !catFilter || r.categorie === catFilter;
      const matchesLoc = !locFilter || r.localisation === locFilter;
      const matchesStatus = !statusFilter || r.statut === statusFilter;
      const matchesAvail = !availFilterActive || !availIds || availIds.has(r.id);
      return matchesSearch && matchesType && matchesCat && matchesLoc && matchesStatus && matchesAvail;
    });
  }, [resources, search, typeFilter, catFilter, locFilter, statusFilter, availFilterActive, availIds]);

  const pageSize = 6;
  const paginatedRes = filteredResources.slice((page - 1) * pageSize, page * pageSize);

  const displayedReservations = useMemo(() => {
    const baseList = activeTab === 'my-reservations' ? myReservations : reservations;
    return baseList
      .filter((r) => !rsvStatusFilter || r.statut === rsvStatusFilter)
      .sort((a, b) => Number(b.statut === 'EN_ATTENTE') - Number(a.statut === 'EN_ATTENTE'));
  }, [activeTab, myReservations, reservations, rsvStatusFilter]);

  const pendingCount = reservations.filter((r) => r.statut === 'EN_ATTENTE').length;

  const tabs = [
    { id: 'catalog', label: 'Catalogue', count: resources.length },
    ...(!isTechOnly ? [{ id: 'my-reservations', label: 'Mes réservations', count: myReservations.length }] : []),
    ...(canManageResources ? [{ id: 'manage-resources', label: 'Gérer les ressources' }] : []),
    ...(canManageReservations
      ? [{ id: 'manage-reservations', label: 'Demandes à traiter', count: pendingCount }]
      : []),
  ];

  const tabHelp: Record<string, string> = {
    catalog: 'Choisissez une salle ou un équipement, puis cliquez sur « Réserver ».',
    'my-reservations': 'Vos demandes et leur état. Une demande reste « En attente » jusqu’à sa validation.',
    'manage-resources': 'Ajoutez, modifiez ou retirez des salles et des équipements.',
    'manage-reservations': 'Confirmez ou refusez les demandes. Celles en attente sont affichées en premier.',
  };

  const summary = [
    { label: 'Ressources', value: resources.length },
    { label: 'Disponibles à la réservation', value: resources.filter((r) => r.statut === 'ACTIVE').length },
    { label: 'En maintenance', value: resources.filter((r) => r.statut === 'EN_MAINTENANCE').length },
    ...(!isTechOnly
      ? [
          {
            label: canManageReservations ? 'Demandes en attente' : 'Mes demandes en attente',
            value: (canManageReservations ? reservations : myReservations).filter((r) => r.statut === 'EN_ATTENTE')
              .length,
          },
        ]
      : []),
  ];

  async function refreshAll() {
    await Promise.all([loadResources(), loadReservations()]);
  }

  async function handleCheckAvailability(e: React.FormEvent) {
    e.preventDefault();
    if (!availDebut || !availFin) {
      setAvailError('Veuillez renseigner une date de début et une date de fin.');
      return;
    }
    setAvailLoading(true);
    setAvailError('');
    try {
      const available = await roomResourceApi.listAvailableRessources(availDebut, availFin);
      setAvailIds(new Set(available.map((r) => r.id)));
      setAvailFilterActive(true);
      setPage(1);
      showToast('info', `${available.length} ressource(s) disponible(s) sur cette période.`);
    } catch (reason) {
      setAvailError(roomResourceErrorMessage(reason));
      setAvailFilterActive(false);
      setAvailIds(null);
    } finally {
      setAvailLoading(false);
    }
  }

  function clearAvailabilityFilter() {
    setAvailFilterActive(false);
    setAvailIds(null);
    setAvailError('');
    setAvailDebut('');
    setAvailFin('');
    setPage(1);
  }

  function openResourceForm(resource: RessourceResponse | null) {
    setEditingRes(resource);
    setResFormError('');
    setResForm(
      resource
        ? {
            nom: resource.nom,
            type: resource.type,
            categorie: resource.categorie,
            description: resource.description ?? '',
            localisation: resource.localisation,
            capacite: resource.capacite != null ? String(resource.capacite) : '',
            codeInventaire: resource.codeInventaire ?? '',
            statut: resource.statut,
          }
        : emptyRessourceForm(),
    );
    setResFormOpen(true);
  }

  async function handleSaveResource(e: React.FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setResFormError('');
    try {
      const body = toRessourceRequest(resForm);
      if (editingRes) {
        await roomResourceApi.updateRessource(editingRes.id, body);
        showToast('success', `Ressource « ${body.nom} » mise à jour.`);
      } else {
        await roomResourceApi.createRessource(body);
        showToast('success', `Ressource « ${body.nom} » ajoutée.`);
      }
      setResFormOpen(false);
      await loadResources();
    } catch (reason) {
      setResFormError(roomResourceErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  async function handleDeleteResource() {
    if (!deleteRes || busy) return;
    setBusy(true);
    try {
      await roomResourceApi.deleteRessource(deleteRes.id);
      showToast('success', `Ressource « ${deleteRes.nom} » supprimée.`);
      await loadResources();
    } catch (reason) {
      showToast('error', roomResourceErrorMessage(reason));
    } finally {
      setBusy(false);
      setDeleteRes(null);
    }
  }

  async function handleChangeResourceStatus(resource: RessourceResponse, statut: RessourceStatus) {
    if (busy || resource.statut === statut) return;
    setBusy(true);
    try {
      await roomResourceApi.updateRessourceStatus(resource.id, statut);
      showToast('success', `« ${resource.nom} » est maintenant ${RESSOURCE_STATUS_LABELS[statut]}.`);
      await loadResources();
    } catch (reason) {
      showToast('error', roomResourceErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  function openReserveModal(preselectedId?: number) {
    const slot = defaultSlot();
    const initialDebut = availFilterActive && availDebut ? availDebut : slot.debut;
    const initialFin = availFilterActive && availFin ? availFin : slot.fin;
    setRsvFormError('');
    setRsvForm({
      ressourceIds:
        preselectedId !== undefined
          ? [preselectedId]
          : resources.find((r) => r.statut === 'ACTIVE')
            ? [resources.find((r) => r.statut === 'ACTIVE')!.id]
            : [],
      dateDebut: initialDebut,
      dateFin: initialFin,
      motif: '',
      userId: userId !== null ? String(userId) : '',
      eventId: '',
    });
    setRsvFormOpen(true);
  }

  const toggleResourceInRsv = (id: number) => {
    setRsvForm((prev) => ({
      ...prev,
      ressourceIds: prev.ressourceIds.includes(id)
        ? prev.ressourceIds.filter((x) => x !== id)
        : [...prev.ressourceIds, id],
    }));
  };

  async function handleSaveReservation(e: React.FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setRsvFormError('');
    try {
      const body = toReservationRequest(rsvForm);
      await roomResourceApi.createReservation(body);
      setRsvFormOpen(false);
      showToast('success', 'Demande de réservation enregistrée (En attente).');
      await loadReservations();
    } catch (reason) {
      setRsvFormError(roomResourceErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  async function handleReservationStatus(id: number, statut: ReservationStatus) {
    if (busy) return;
    setBusy(true);
    try {
      if (statut === 'ANNULEE') {
        await roomResourceApi.cancelReservation(id);
      } else {
        await roomResourceApi.updateReservationStatus(id, statut);
      }
      showToast('success', `Réservation marquée comme « ${RESERVATION_STATUS_LABELS[statut]} ».`);
      await loadReservations();
    } catch (reason) {
      showToast('error', roomResourceErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-xl font-bold text-slate-900 dark:text-slate-100">
            Salles et équipements
          </h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            Consultez l’inventaire, vérifiez les disponibilités et gérez les réservations.
          </p>
        </div>
        <button
          type="button"
          disabled={resourcesLoading || reservationsLoading || busy}
          onClick={() => void refreshAll()}
          className={secondaryBtnCls}
        >
          <RefreshCw className={'w-4 h-4' + (resourcesLoading || reservationsLoading ? ' animate-spin' : '')} />
          <span>Actualiser</span>
        </button>
      </div>

      <dl className="grid grid-cols-2 lg:grid-cols-4 gap-3">
        {summary.map((item) => (
          <div key={item.label} className={panelCls + ' p-4'}>
            <dt className="text-xs text-slate-500 dark:text-slate-400">{item.label}</dt>
            <dd className="mt-1 font-display text-2xl font-bold text-slate-900 dark:text-slate-100 tabular-nums">
              {item.value}
            </dd>
          </div>
        ))}
      </dl>

      <TabBar
        tabs={tabs}
        activeTab={activeTab}
        onChange={(id) => {
          setActiveTab(id);
          setPage(1);
        }}
      />

      <p className="text-sm text-slate-600 dark:text-slate-400">{tabHelp[activeTab]}</p>

      {resourcesError && <ErrorAlert message={resourcesError} onRetry={() => void loadResources()} />}
      {reservationsError && (activeTab === 'my-reservations' || activeTab === 'manage-reservations') && (
        <ErrorAlert message={reservationsError} onRetry={() => void loadReservations()} />
      )}

      {(activeTab === 'catalog' || activeTab === 'manage-resources') && (
        <div className="space-y-4">
          <div className={panelCls + ' p-4 space-y-3'}>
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
                  options={RES_TYPES.map((t) => ({ value: t, label: RESSOURCE_TYPE_LABELS[t] }))}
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
                  options={RES_STATUSES.map((s) => ({ value: s, label: RESSOURCE_STATUS_LABELS[s] }))}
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
                        viewMode === 'cards'
                          ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 shadow-xs'
                          : 'text-slate-500 dark:text-slate-400'
                      }`}
                    >
                      <LayoutGrid className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setViewMode('table')}
                      aria-label="Vue tableau"
                      className={`p-1.5 rounded-md cursor-pointer ${
                        viewMode === 'table'
                          ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 shadow-xs'
                          : 'text-slate-500 dark:text-slate-400'
                      }`}
                    >
                      <List className="w-4 h-4" />
                    </button>
                  </div>
                )}

                {activeTab === 'manage-resources' && canManageResources && (
                  <button
                    type="button"
                    onClick={() => openResourceForm(null)}
                    className={primaryBtnCls + ' whitespace-nowrap'}
                  >
                    <Plus className="w-4 h-4" />
                    <span>Ajouter une ressource</span>
                  </button>
                )}

                {activeTab === 'catalog' && !isTechOnly && (
                  <button
                    type="button"
                    disabled={resources.length === 0}
                    onClick={() => openReserveModal()}
                    className={primaryBtnCls + ' whitespace-nowrap'}
                  >
                    <Plus className="w-4 h-4" />
                    <span>Nouvelle réservation</span>
                  </button>
                )}
              </div>
            </div>

            {activeTab === 'catalog' && (
              <form
                onSubmit={(e) => void handleCheckAvailability(e)}
                className="pt-3 border-t border-slate-100 dark:border-slate-800 flex flex-wrap items-end gap-3"
              >
                <div className="flex items-center gap-2 text-xs font-medium text-slate-600 dark:text-slate-400 self-center">
                  <CalendarClock className="w-4 h-4 text-blue-700 dark:text-blue-400" />
                  <span>Libre entre deux dates ?</span>
                </div>
                <div>
                  <label className="block text-xs text-slate-500 dark:text-slate-400 mb-1">Début</label>
                  <input
                    type="datetime-local"
                    value={availDebut}
                    onChange={(e) => setAvailDebut(e.target.value)}
                    className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-1.5 text-xs text-slate-900 dark:text-slate-100"
                  />
                </div>
                <div>
                  <label className="block text-xs text-slate-500 dark:text-slate-400 mb-1">Fin</label>
                  <input
                    type="datetime-local"
                    value={availFin}
                    onChange={(e) => setAvailFin(e.target.value)}
                    className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-1.5 text-xs text-slate-900 dark:text-slate-100"
                  />
                </div>
                <button type="submit" disabled={availLoading} className={secondaryBtnCls + ' py-1.5 text-xs'}>
                  {availLoading ? 'Vérification…' : 'Voir les ressources libres'}
                </button>
                {availFilterActive && (
                  <button
                    type="button"
                    onClick={clearAvailabilityFilter}
                    className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline py-2 cursor-pointer"
                  >
                    Réinitialiser
                  </button>
                )}
                {availError && <p className="w-full text-xs text-rose-700 dark:text-rose-300">{availError}</p>}
              </form>
            )}
          </div>

          {resourcesLoading && resources.length === 0 ? (
            <p role="status" className="text-sm text-slate-500 dark:text-slate-400">
              Chargement des ressources…
            </p>
          ) : filteredResources.length === 0 ? (
            !resourcesError && (
              <EmptyState
                title="Aucune ressource trouvée"
                description="Aucune salle ou équipement ne correspond à votre recherche."
              />
            )
          ) : activeTab === 'catalog' && viewMode === 'cards' ? (
            <div className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {paginatedRes.map((r) => (
                  <div key={r.id} className={panelCls + ' p-5 flex flex-col justify-between'}>
                    <div>
                      <div className="flex items-start justify-between gap-3">
                        <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1.5">
                          <span>{RESSOURCE_TYPE_LABELS[r.type]}</span>
                          <span aria-hidden="true">·</span>
                          <span>{r.categorie}</span>
                        </div>
                        <StatusBadge label={RESSOURCE_STATUS_LABELS[r.statut]} />
                      </div>
                      <h3 className="mt-2 font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                        {r.nom}
                      </h3>
                      <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{r.localisation}</p>
                      {r.description && (
                        <p className="mt-2.5 text-sm text-slate-600 dark:text-slate-300 line-clamp-2">
                          {r.description}
                        </p>
                      )}
                    </div>

                    <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
                      <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                        {r.capacite != null
                          ? r.type === 'SALLE'
                            ? `${r.capacite} places`
                            : `Qté : ${r.capacite}`
                          : r.codeInventaire || '—'}
                      </span>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setDetailRes(r)}
                          className="px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                        >
                          Consulter
                        </button>
                        {!isTechOnly && (
                          <button
                            type="button"
                            disabled={r.statut !== 'ACTIVE'}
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
            <div className={panelCls + ' overflow-hidden'}>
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
                          {r.codeInventaire || '—'}
                        </td>
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">{r.nom}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                          {RESSOURCE_TYPE_LABELS[r.type]} · {r.categorie}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{r.localisation}</td>
                        <td className="py-3 px-4 tabular-nums text-slate-700 dark:text-slate-300">
                          {r.capacite ?? '—'}
                        </td>
                        <td className="py-3 px-4">
                          {activeTab === 'manage-resources' && canManageResources ? (
                            <select
                              aria-label={`Statut de ${r.nom}`}
                              value={r.statut}
                              disabled={busy}
                              onChange={(e) => void handleChangeResourceStatus(r, e.target.value as RessourceStatus)}
                              className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-2 py-1 text-xs text-slate-700 dark:text-slate-200"
                            >
                              {RES_STATUSES.map((s) => (
                                <option key={s} value={s}>
                                  {RESSOURCE_STATUS_LABELS[s]}
                                </option>
                              ))}
                            </select>
                          ) : (
                            <StatusBadge label={RESSOURCE_STATUS_LABELS[r.statut]} />
                          )}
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
                                  onClick={() => openResourceForm(r)}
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
                              !isTechOnly && (
                                <button
                                  type="button"
                                  disabled={r.statut !== 'ACTIVE'}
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

      {(activeTab === 'my-reservations' || activeTab === 'manage-reservations') && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <SelectFilter
              label="Tous les statuts"
              value={rsvStatusFilter}
              onChange={setRsvStatusFilter}
              options={RSV_STATUSES.map((s) => ({ value: s, label: RESERVATION_STATUS_LABELS[s] }))}
            />
            {activeTab === 'my-reservations' && (
              <button
                type="button"
                disabled={resources.length === 0}
                onClick={() => openReserveModal()}
                className={primaryBtnCls}
              >
                <Plus className="w-4 h-4" />
                <span>Réserver une ressource</span>
              </button>
            )}
          </div>

          {reservationsLoading && displayedReservations.length === 0 ? (
            <p role="status" className="text-sm text-slate-500 dark:text-slate-400">
              Chargement des réservations…
            </p>
          ) : displayedReservations.length === 0 ? (
            !reservationsError && (
              <EmptyState
                title="Aucune réservation"
                description="Aucune réservation n’est enregistrée dans cette vue."
                actionLabel={resources.length > 0 ? 'Créer une réservation' : undefined}
                onAction={resources.length > 0 ? () => openReserveModal() : undefined}
              />
            )
          ) : (
            <div className={panelCls + ' overflow-hidden'}>
              <div className="hidden lg:block overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                      <th className="py-3 px-4">Ressources</th>
                      <th className="py-3 px-4">Utilisateur</th>
                      <th className="py-3 px-4">Période</th>
                      <th className="py-3 px-4">Motif</th>
                      <th className="py-3 px-4">Événement</th>
                      <th className="py-3 px-4">Statut</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {displayedReservations.map((rsv) => (
                      <tr key={rsv.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                          {rsv.ressources.map((res) => res.nom).join(', ') || '—'}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                          {userName(rsv.userId, rsv.mine)}
                        </td>
                        <td className="py-3 px-4 text-xs text-slate-600 dark:text-slate-300 tabular-nums whitespace-nowrap">
                          {formatDate(rsv.dateDebut)} → {formatDate(rsv.dateFin)}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300 max-w-[200px] truncate">
                          {rsv.motif}
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">
                          {rsv.eventId ? `#${rsv.eventId}` : '—'}
                        </td>
                        <td className="py-3 px-4">
                          <StatusBadge label={RESERVATION_STATUS_LABELS[rsv.statut]} />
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
                            {activeTab === 'manage-reservations' && rsv.statut === 'EN_ATTENTE' && (
                              <>
                                <button
                                  type="button"
                                  disabled={busy}
                                  onClick={() => void handleReservationStatus(rsv.id, 'CONFIRMEE')}
                                  className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700 dark:text-emerald-400 hover:underline disabled:opacity-50 cursor-pointer"
                                >
                                  <Check className="w-3.5 h-3.5" />
                                  <span>Confirmer</span>
                                </button>
                                <button
                                  type="button"
                                  disabled={busy}
                                  onClick={() => void handleReservationStatus(rsv.id, 'REFUSEE')}
                                  className="inline-flex items-center gap-1 text-xs font-medium text-rose-700 dark:text-rose-400 hover:underline disabled:opacity-50 cursor-pointer"
                                >
                                  <X className="w-3.5 h-3.5" />
                                  <span>Refuser</span>
                                </button>
                              </>
                            )}
                            {(rsv.mine || (userId !== null && rsv.userId === userId) || canManageReservations) &&
                              rsv.statut !== 'ANNULEE' &&
                              rsv.statut !== 'REFUSEE' && (
                                <button
                                  type="button"
                                  disabled={busy}
                                  onClick={() => void handleReservationStatus(rsv.id, 'ANNULEE')}
                                  className="text-xs font-medium text-slate-600 dark:text-slate-300 hover:text-rose-700 dark:hover:text-rose-400 disabled:opacity-50 cursor-pointer"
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
                        {rsv.ressources.map((res) => res.nom).join(', ') || '—'}
                      </div>
                      <StatusBadge label={RESERVATION_STATUS_LABELS[rsv.statut]} />
                    </div>
                    <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                      {formatDate(rsv.dateDebut)} → {formatDate(rsv.dateFin)}
                    </div>
                    <div className="text-xs text-slate-600 dark:text-slate-300">{rsv.motif}</div>
                    <div className="pt-1 flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => setDetailRsv(rsv)}
                        className="px-3 py-1.5 text-xs font-medium text-blue-700 dark:text-blue-400 border border-blue-200 dark:border-blue-800 rounded-lg cursor-pointer"
                      >
                        Consulter
                      </button>
                      {activeTab === 'manage-reservations' && rsv.statut === 'EN_ATTENTE' && (
                        <>
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => void handleReservationStatus(rsv.id, 'CONFIRMEE')}
                            className="px-3 py-1.5 text-xs font-medium text-emerald-700 dark:text-emerald-400 border border-emerald-200 dark:border-emerald-800 rounded-lg cursor-pointer"
                          >
                            Confirmer
                          </button>
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => void handleReservationStatus(rsv.id, 'REFUSEE')}
                            className="px-3 py-1.5 text-xs font-medium text-rose-700 dark:text-rose-400 border border-rose-200 dark:border-rose-800 rounded-lg cursor-pointer"
                          >
                            Refuser
                          </button>
                        </>
                      )}
                      {(rsv.mine || (userId !== null && rsv.userId === userId) || canManageReservations) &&
                        rsv.statut !== 'ANNULEE' &&
                        rsv.statut !== 'REFUSEE' && (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => void handleReservationStatus(rsv.id, 'ANNULEE')}
                            className="px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 rounded-lg cursor-pointer"
                          >
                            Annuler
                          </button>
                        )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      <Modal open={!!detailRes} onClose={() => setDetailRes(null)} title="Fiche ressource">
        {detailRes && (
          <div className="space-y-4 text-sm">
            <div className="flex items-start justify-between gap-3 pb-3 border-b border-slate-200 dark:border-slate-800">
              <div>
                <div className="font-mono text-xs text-slate-500 dark:text-slate-400">
                  {detailRes.codeInventaire || `#${detailRes.id}`}
                </div>
                <h4 className="font-display text-lg font-bold text-slate-900 dark:text-slate-100">
                  {detailRes.nom}
                </h4>
              </div>
              <StatusBadge label={RESSOURCE_STATUS_LABELS[detailRes.statut]} />
            </div>
            {detailRes.description && <p className="text-slate-600 dark:text-slate-300">{detailRes.description}</p>}
            <dl className="grid grid-cols-2 gap-4 pt-2">
              <div>
                <dt className="text-xs text-slate-500 dark:text-slate-400">Type</dt>
                <dd className="font-medium text-slate-900 dark:text-slate-100">
                  {RESSOURCE_TYPE_LABELS[detailRes.type]}
                </dd>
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
                <dd className="font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                  {detailRes.capacite ?? '—'}
                </dd>
              </div>
            </dl>
          </div>
        )}
      </Modal>

      <Modal
        open={resFormOpen}
        onClose={() => setResFormOpen(false)}
        title={editingRes ? 'Modifier la ressource' : 'Ajouter une ressource'}
      >
        <form onSubmit={(e) => void handleSaveResource(e)} noValidate className="space-y-4">
          {resFormError && <ErrorAlert message={resFormError} />}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Nom" required>
              <input
                type="text"
                value={resForm.nom}
                onChange={(e) => setResForm({ ...resForm, nom: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Code inventaire">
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
                onChange={(e) => setResForm({ ...resForm, type: e.target.value as RessourceType })}
                className={inputCls}
              >
                {RES_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {RESSOURCE_TYPE_LABELS[t]}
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
                onChange={(e) => setResForm({ ...resForm, statut: e.target.value as RessourceStatus })}
                className={inputCls}
              >
                {RES_STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {RESSOURCE_STATUS_LABELS[s]}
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
            <Field label="Capacité (facultatif)">
              <input
                type="number"
                min={1}
                value={resForm.capacite}
                onChange={(e) => setResForm({ ...resForm, capacite: e.target.value })}
                placeholder="Ex. 30"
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
            <button type="button" onClick={() => setResFormOpen(false)} className={secondaryBtnCls}>
              Annuler
            </button>
            <button type="submit" disabled={busy} className={primaryBtnCls}>
              {busy ? 'Enregistrement…' : 'Enregistrer'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal open={rsvFormOpen} onClose={() => setRsvFormOpen(false)} title="Nouvelle réservation">
        <form onSubmit={(e) => void handleSaveReservation(e)} noValidate className="space-y-4">
          {rsvFormError && <ErrorAlert message={rsvFormError} />}
          <Field label="Ressource(s) sélectionnée(s)" required>
            <div className="max-h-40 overflow-y-auto border border-slate-200 dark:border-slate-700 rounded-lg divide-y divide-slate-100 dark:divide-slate-800">
              {resources.map((r) => {
                const disabled = r.statut !== 'ACTIVE';
                return (
                  <label
                    key={r.id}
                    className={`flex items-center gap-2.5 px-3 py-2 text-sm ${
                      disabled ? 'opacity-50 cursor-not-allowed' : 'cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800'
                    }`}
                  >
                    <input
                      type="checkbox"
                      disabled={disabled}
                      checked={rsvForm.ressourceIds.includes(r.id)}
                      onChange={() => toggleResourceInRsv(r.id)}
                    />
                    <span className="font-medium text-slate-900 dark:text-slate-100">{r.nom}</span>
                    <span className="text-xs text-slate-500 dark:text-slate-400">
                      ({RESSOURCE_TYPE_LABELS[r.type]})
                    </span>
                    {disabled && (
                      <span className="ml-auto text-xs text-rose-600 dark:text-rose-400">
                        {RESSOURCE_STATUS_LABELS[r.statut]}
                      </span>
                    )}
                  </label>
                );
              })}
            </div>
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Date et heure de début" required>
              <input
                type="datetime-local"
                value={rsvForm.dateDebut}
                onChange={(e) => setRsvForm({ ...rsvForm, dateDebut: e.target.value })}
                className={inputCls}
              />
            </Field>
            <Field label="Date et heure de fin" required>
              <input
                type="datetime-local"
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
          <div className="grid grid-cols-1 gap-4">
            <Field label="Événement associé (ID, optionnel)">
              <input
                inputMode="numeric"
                value={rsvForm.eventId}
                onChange={(e) => setRsvForm({ ...rsvForm, eventId: e.target.value })}
                placeholder="Ex. 501"
                className={inputCls}
              />
            </Field>
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setRsvFormOpen(false)} className={secondaryBtnCls}>
              Annuler
            </button>
            <button type="submit" disabled={busy} className={primaryBtnCls}>
              {busy ? 'Envoi…' : 'Soumettre la demande'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal open={!!detailRsv} onClose={() => setDetailRsv(null)} title="Détail de la réservation">
        {detailRsv && (
          <div className="space-y-4 text-sm">
            <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-slate-800">
              <span className="font-medium text-slate-900 dark:text-slate-100">
                {userName(detailRsv.userId, detailRsv.mine)}
              </span>
              <StatusBadge label={RESERVATION_STATUS_LABELS[detailRsv.statut]} />
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Ressources</div>
              <div className="font-medium text-slate-900 dark:text-slate-100">
                {detailRsv.ressources.map((res) => res.nom).join(', ') || '—'}
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Période</div>
              <div className="font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                {formatDate(detailRsv.dateDebut)} → {formatDate(detailRsv.dateFin)}
              </div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Motif</div>
              <div className="text-slate-700 dark:text-slate-300">{detailRsv.motif}</div>
            </div>
            <div>
              <div className="text-xs text-slate-500 dark:text-slate-400">Date de création</div>
              <div className="text-slate-700 dark:text-slate-300 tabular-nums">
                {formatDate(detailRsv.dateCreation)}
              </div>
            </div>
            {detailRsv.eventId && (
              <div>
                <div className="text-xs text-slate-500 dark:text-slate-400">Événement associé</div>
                <div className="font-medium text-blue-700 dark:text-blue-400">
                  Événement #{detailRsv.eventId}
                </div>
              </div>
            )}
          </div>
        )}
      </Modal>

      <ConfirmModal
        open={!!deleteRes}
        onClose={() => setDeleteRes(null)}
        onConfirm={() => void handleDeleteResource()}
        title="Supprimer la ressource"
        message={`Confirmez-vous la suppression de « ${deleteRes?.nom ?? ''} » ?`}
        confirmLabel="Supprimer"
        danger
      />
    </div>
  );
}
