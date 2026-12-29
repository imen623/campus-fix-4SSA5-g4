import React, { useCallback, useEffect, useState } from 'react';
import { ArrowLeft, Check, Pencil, Plus, Trash2, X } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  LOST_CATEGORIES,
  createLostClaim,
  createLostItem,
  deleteLostItem as removeLostItem,
  loadLostFound,
  processLostClaim,
  updateLostItem,
  updateLostItemStatus,
} from '../../lib/lostFoundApi';
import { LostClaim, LostItem, LostItemStatus, LostType } from '../../types/campus';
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

const SAMPLE_IMAGES = [
  { label: 'Ordinateur portable', url: '/src/assets/images/lost_laptop_1796464212671.jpg' },
  { label: 'Casque audio', url: '/src/assets/images/lost_headphones_1796464213398.jpg' },
  { label: 'Portefeuille & badge', url: '/src/assets/images/lost_wallet_badge_1796464213635.jpg' },
  { label: 'Calculatrice & gourde', url: '/src/assets/images/lost_calculator_bottle_1796464213521.jpg' },
];

export function LostFoundModule() {
  const {
    currentUser,
    resources,
    events,
    getUserName,
    getResourceName,
    getEventTitle,
    showToast,
    requestedTab,
    setRequestedTab,
  } = useCampus();

  const role = currentUser.role;
  const isLostManager = role === 'GESTIONNAIRE_OBJETS_TROUVES' || role === 'ADMIN';

  const [lostItems, setLostItems] = useState<LostItem[]>([]);
  const [lostClaims, setLostClaims] = useState<LostClaim[]>([]);

  const reload = useCallback(async () => {
    try {
      const data = await loadLostFound(currentUser.id, isLostManager);
      setLostItems(data.items);
      setLostClaims(data.claims);
    } catch (error) {
      showToast('error', error instanceof Error ? error.message : 'Le service ne répond pas.');
    }
  }, [currentUser.id, isLostManager, showToast]);

  useEffect(() => {
    void reload();
  }, [reload]);

  // Exécute l'appel, recharge les données et affiche le message d'erreur renvoyé par le service.
  const run = async (action: () => Promise<unknown>, success: string) => {
    try {
      await action();
      showToast('success', success);
      return true;
    } catch (error) {
      showToast('error', error instanceof Error ? error.message : 'Le service ne répond pas.');
      return false;
    } finally {
      await reload();
    }
  };

  const [activeTab, setActiveTab] = useState<string>('catalog');
  const [selectedItem, setSelectedItem] = useState<LostItem | null>(null);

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
  const [statusFilter, setStatusFilter] = useState('');
  const [locFilter, setLocFilter] = useState('');

  // Declaration Form
  const [itemFormOpen, setItemFormOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<LostItem | null>(null);
  const [deleteItem, setDeleteItem] = useState<LostItem | null>(null);
  const [itemForm, setItemForm] = useState({
    titre: '',
    description: '',
    categorie: LOST_CATEGORIES.AUTRE,
    typeDeclaration: 'Perdu' as LostType,
    lieu: '',
    date: '2026-12-05',
    resourceId: '',
    eventId: '',
    image: SAMPLE_IMAGES[0].url,
    statut: 'En recherche' as LostItemStatus,
  });

  // Claim Form Modal
  const [claimItem, setClaimItem] = useState<LostItem | null>(null);
  const [claimMessage, setClaimMessage] = useState('');

  const categories = Array.from(new Set(lostItems.map((i) => i.categorie)));
  const locations = Array.from(new Set(lostItems.map((i) => i.lieu)));
  const statuses: LostItemStatus[] = ['En recherche', 'Disponible', 'Réclamé', 'Restitué', 'Fermé', 'Archivé'];

  const tabs = [
    { id: 'catalog', label: 'Objets perdus et trouvés', count: lostItems.length },
    {
      id: 'my-declarations',
      label: 'Mes déclarations',
      count: lostItems.filter((i) => i.auteurId === currentUser.id).length,
    },
    {
      id: 'my-claims',
      label: 'Mes réclamations',
      count: lostClaims.filter((c) => c.userId === currentUser.id).length,
    },
    ...(isLostManager
      ? [
          { id: 'manage-items', label: 'Gestion des déclarations', count: lostItems.length },
          {
            id: 'claims',
            label: 'Traitement des réclamations',
            count: lostClaims.filter((c) => c.statut === 'En attente').length,
          },
        ]
      : []),
  ];

  const filterItems = (list: LostItem[]) =>
    list.filter((i) => {
      const q = search.trim().toLowerCase();
      const matchesSearch =
        !q ||
        i.titre.toLowerCase().includes(q) ||
        i.description.toLowerCase().includes(q) ||
        i.lieu.toLowerCase().includes(q);
      const matchesType = !typeFilter || i.typeDeclaration === typeFilter;
      const matchesCat = !catFilter || i.categorie === catFilter;
      const matchesStatus = !statusFilter || i.statut === statusFilter;
      const matchesLoc = !locFilter || i.lieu === locFilter;
      return matchesSearch && matchesType && matchesCat && matchesStatus && matchesLoc;
    });

  const openCreateDeclaration = () => {
    setEditingItem(null);
    setItemForm({
      titre: '',
      description: '',
      categorie: LOST_CATEGORIES.AUTRE,
      typeDeclaration: isLostManager ? 'Trouvé' : 'Perdu',
      lieu: '',
      date: '2026-12-05',
      resourceId: '',
      eventId: '',
      image: SAMPLE_IMAGES[2].url,
      statut: isLostManager ? 'Disponible' : 'En recherche',
    });
    setItemFormOpen(true);
  };

  const openEditDeclaration = (item: LostItem) => {
    setEditingItem(item);
    setItemForm({
      titre: item.titre,
      description: item.description,
      categorie: item.categorie,
      typeDeclaration: item.typeDeclaration,
      lieu: item.lieu,
      date: item.date,
      resourceId: item.resourceId || '',
      eventId: item.eventId || '',
      image: item.image || SAMPLE_IMAGES[0].url,
      statut: item.statut,
    });
    setItemFormOpen(true);
  };

  const handleSaveItem = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!itemForm.titre.trim() || !itemForm.lieu.trim()) {
      showToast('error', 'Veuillez indiquer le titre et le lieu.');
      return;
    }
    const saved = editingItem
      ? await run(async () => {
          const statusChanged = itemForm.statut !== editingItem.statut;
          // Un objet restitué n'est plus modifiable : seul son statut peut encore évoluer.
          if (editingItem.statut !== 'Restitué' || !statusChanged) await updateLostItem(editingItem.id, itemForm);
          if (statusChanged) await updateLostItemStatus(editingItem.id, itemForm.statut);
        }, 'Déclaration mise à jour.')
      : await run(() => createLostItem(itemForm), 'Déclaration enregistrée.');
    if (saved) setItemFormOpen(false);
  };

  const handleSubmitClaim = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!claimItem || !claimMessage.trim()) {
      showToast('error', 'Veuillez décrire un élément permettant d’identifier votre objet.');
      return;
    }
    const sent = await run(
      () => createLostClaim(claimItem.id, claimMessage.trim()),
      'Votre réclamation a été transmise au service des objets trouvés.'
    );
    if (sent) {
      setClaimItem(null);
      setClaimMessage('');
      setSelectedItem(null);
    }
  };

  const handleProcessClaim = (claim: LostClaim, decision: 'Acceptée' | 'Rejetée') =>
    run(() => processLostClaim(claim.id, decision === 'Acceptée'), `Réclamation ${decision.toLowerCase()}.`);

  // Partagé par le catalogue et la fiche, où se trouve le bouton « Réclamer cet objet ».
  const claimModal = (
    <Modal
      open={!!claimItem}
      onClose={() => setClaimItem(null)}
      title="Réclamer cet objet"
      subtitle={claimItem?.titre}
    >
      <form onSubmit={handleSubmitClaim} className="space-y-4">
        <Field label="Message de vérification" required>
          <textarea
            rows={3}
            value={claimMessage}
            onChange={(e) => setClaimMessage(e.target.value)}
            placeholder="Indiquez des détails précis (contenu, marque, signe distinctif) prouvant que cet objet vous appartient..."
            className={inputCls}
          />
        </Field>
        <div className="flex justify-end gap-3">
          <button
            type="button"
            onClick={() => setClaimItem(null)}
            className="px-4 py-2 text-sm text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
          >
            Annuler
          </button>
          <button type="submit" className="px-4 py-2 text-sm text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer">
            Envoyer la réclamation
          </button>
        </div>
      </form>
    </Modal>
  );

  // Fiche déclaration
  if (selectedItem) {
    return (
      <div className="space-y-6">
        <button
          type="button"
          onClick={() => setSelectedItem(null)}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Retour au catalogue</span>
        </button>

        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden grid grid-cols-1 lg:grid-cols-12">
          <div className="lg:col-span-5 bg-slate-100 dark:bg-slate-800 min-h-[260px]">
            <ResponsiveImage
              src={selectedItem.image}
              alt={selectedItem.titre}
              className="w-full h-full object-cover"
              fallbackTitle={selectedItem.titre}
            />
          </div>
          <div className="lg:col-span-7 p-6 sm:p-8 flex flex-col justify-between space-y-6">
            <div>
              <div className="flex flex-wrap items-center justify-between gap-2 pb-4 border-b border-slate-200 dark:border-slate-800">
                <div className="flex items-center gap-2">
                  <StatusBadge label={selectedItem.typeDeclaration} />
                  <span className="text-xs text-slate-500 dark:text-slate-400">{selectedItem.categorie}</span>
                </div>
                <StatusBadge label={selectedItem.statut} />
              </div>

              <h2 className="mt-4 font-display text-2xl font-bold text-slate-900 dark:text-slate-100">
                {selectedItem.titre}
              </h2>
              <p className="mt-3 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                {selectedItem.description}
              </p>

              <dl className="mt-6 grid grid-cols-1 sm:grid-cols-2 gap-4 pt-4 border-t border-slate-100 dark:border-slate-800 text-sm">
                <div>
                  <dt className="text-xs text-slate-500 dark:text-slate-400">Lieu</dt>
                  <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">{selectedItem.lieu}</dd>
                </div>
                <div>
                  <dt className="text-xs text-slate-500 dark:text-slate-400">Date</dt>
                  <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100 tabular-nums">
                    {selectedItem.date}
                  </dd>
                </div>
                {selectedItem.resourceId && (
                  <div>
                    <dt className="text-xs text-slate-500 dark:text-slate-400">Salle associée</dt>
                    <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                      {getResourceName(selectedItem.resourceId)}
                    </dd>
                  </div>
                )}
                {selectedItem.eventId && (
                  <div>
                    <dt className="text-xs text-slate-500 dark:text-slate-400">Événement associé</dt>
                    <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                      {getEventTitle(selectedItem.eventId)}
                    </dd>
                  </div>
                )}
              </dl>
            </div>

            {(selectedItem.statut === 'Disponible' || selectedItem.statut === 'Réclamé') &&
              selectedItem.auteurId !== currentUser.id && (
              <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex justify-end">
                <button
                  type="button"
                  onClick={() => setClaimItem(selectedItem)}
                  className="px-5 py-2.5 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
                >
                  Réclamer cet objet
                </button>
              </div>
            )}
          </div>
        </div>
        {claimModal}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <TabBar tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />

      {/* CATALOGUE */}
      {activeTab === 'catalog' && (
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5 flex-1">
              <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un objet ou lieu..." />
              <SelectFilter
                label="Type"
                value={typeFilter}
                onChange={setTypeFilter}
                options={[
                  { value: 'Perdu', label: 'Perdu' },
                  { value: 'Trouvé', label: 'Trouvé' },
                ]}
              />
              <SelectFilter
                label="Catégorie"
                value={catFilter}
                onChange={setCatFilter}
                options={categories.map((c) => ({ value: c, label: c }))}
              />
              <SelectFilter
                label="Statut"
                value={statusFilter}
                onChange={setStatusFilter}
                options={statuses.map((s) => ({ value: s, label: s }))}
              />
              <SelectFilter
                label="Lieu"
                value={locFilter}
                onChange={setLocFilter}
                options={locations.map((l) => ({ value: l, label: l }))}
              />
            </div>
            <button
              type="button"
              onClick={openCreateDeclaration}
              className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 whitespace-nowrap cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Nouvelle déclaration</span>
            </button>
          </div>

          {filterItems(lostItems).length === 0 ? (
            <EmptyState
              title="Aucun objet correspondant"
              description="Modifiez vos filtres ou déclarez un nouvel objet perdu ou trouvé."
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
              {filterItems(lostItems).map((item) => (
                <div
                  key={item.id}
                  className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden flex flex-col justify-between"
                >
                  <div>
                    <div className="h-40 bg-slate-100 dark:bg-slate-800">
                      <ResponsiveImage
                        src={item.image}
                        alt={item.titre}
                        className="w-full h-full object-cover"
                        fallbackTitle={item.titre}
                      />
                    </div>
                    <div className="p-4">
                      <div className="flex items-center justify-between gap-2">
                        <StatusBadge label={item.typeDeclaration} />
                        <StatusBadge label={item.statut} />
                      </div>
                      <h3 className="mt-2 font-display text-sm font-semibold text-slate-900 dark:text-slate-100 line-clamp-2">
                        {item.titre}
                      </h3>
                      <div className="mt-2 text-xs text-slate-500 dark:text-slate-400 space-y-0.5">
                        <div>{item.categorie} · {item.lieu}</div>
                        <div className="tabular-nums">{item.date}</div>
                      </div>
                    </div>
                  </div>
                  <div className="px-4 py-3 border-t border-slate-100 dark:border-slate-800 flex justify-end">
                    <button
                      type="button"
                      onClick={() => setSelectedItem(item)}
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

      {/* MES DÉCLARATIONS & GESTION DES DÉCLARATIONS */}
      {(activeTab === 'my-declarations' || activeTab === 'manage-items') && (
        <div className="space-y-4">
          <div className="flex justify-end">
            <button
              type="button"
              onClick={openCreateDeclaration}
              className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>Ajouter une déclaration</span>
            </button>
          </div>
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <th className="py-3 px-4">Objet</th>
                    <th className="py-3 px-4">Type</th>
                    <th className="py-3 px-4">Catégorie</th>
                    <th className="py-3 px-4">Lieu</th>
                    <th className="py-3 px-4">Date</th>
                    <th className="py-3 px-4">Statut</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {lostItems
                    .filter((i) =>
                      activeTab === 'my-declarations' ? i.auteurId === currentUser.id : true
                    )
                    .map((item) => (
                      <tr key={item.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                        <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">{item.titre}</td>
                        <td className="py-3 px-4">
                          <StatusBadge label={item.typeDeclaration} />
                        </td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{item.categorie}</td>
                        <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{item.lieu}</td>
                        <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">{item.date}</td>
                        <td className="py-3 px-4">
                          <StatusBadge label={item.statut} />
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap space-x-2">
                          <button
                            type="button"
                            onClick={() => setSelectedItem(item)}
                            className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                          >
                            Consulter
                          </button>
                          <button
                            type="button"
                            onClick={() => openEditDeclaration(item)}
                            className="p-1 text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => setDeleteItem(item)}
                            className="p-1 text-slate-500 dark:text-slate-400 hover:text-rose-700 dark:hover:text-rose-400 cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* MES RÉCLAMATIONS */}
      {activeTab === 'my-claims' && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
          {lostClaims.filter((c) => c.userId === currentUser.id).length === 0 ? (
            <div className="p-6">
              <EmptyState
                title="Aucune réclamation"
                description="Vous n’avez soumis aucune réclamation d’objet pour le moment."
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    <th className="py-3 px-4">Objet</th>
                    <th className="py-3 px-4">Date</th>
                    <th className="py-3 px-4">Message</th>
                    <th className="py-3 px-4">Statut</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                  {lostClaims
                    .filter((c) => c.userId === currentUser.id)
                    .map((clm) => {
                      const item = lostItems.find((i) => i.id === clm.itemId);
                      return (
                        <tr key={clm.id}>
                          <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                            {item?.titre || 'Objet'}
                          </td>
                          <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">{clm.date}</td>
                          <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{clm.message}</td>
                          <td className="py-3 px-4">
                            <StatusBadge label={clm.statut} />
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

      {/* TRAITEMENT DES RÉCLAMATIONS (GESTIONNAIRE / ADMIN) */}
      {activeTab === 'claims' && isLostManager && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                  <th className="py-3 px-4">Déclaration</th>
                  <th className="py-3 px-4">Réclamant</th>
                  <th className="py-3 px-4">Message</th>
                  <th className="py-3 px-4">Date</th>
                  <th className="py-3 px-4">Statut</th>
                  <th className="py-3 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                {lostClaims.map((clm) => {
                  const item = lostItems.find((i) => i.id === clm.itemId);
                  return (
                    <tr key={clm.id}>
                      <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100">
                        {item?.titre || 'Objet'}
                      </td>
                      <td className="py-3 px-4 text-slate-700 dark:text-slate-300">{getUserName(clm.userId)}</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300 max-w-xs">{clm.message}</td>
                      <td className="py-3 px-4 tabular-nums text-slate-600 dark:text-slate-300">{clm.date}</td>
                      <td className="py-3 px-4">
                        <StatusBadge label={clm.statut} />
                      </td>
                      <td className="py-3 px-4 text-right whitespace-nowrap space-x-2">
                        {clm.statut === 'En attente' && (
                          <>
                            <button
                              type="button"
                              onClick={() => handleProcessClaim(clm, 'Acceptée')}
                              className="inline-flex items-center gap-1 px-2.5 py-1 text-xs font-medium text-emerald-700 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/60 border border-emerald-200 dark:border-emerald-800 rounded-md hover:bg-emerald-100 dark:hover:bg-emerald-950 cursor-pointer"
                            >
                              <Check className="w-3.5 h-3.5" />
                              <span>Accepter</span>
                            </button>
                            <button
                              type="button"
                              onClick={() => handleProcessClaim(clm, 'Rejetée')}
                              className="inline-flex items-center gap-1 px-2.5 py-1 text-xs font-medium text-rose-700 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/60 border border-rose-200 dark:border-rose-800 rounded-md hover:bg-rose-100 dark:hover:bg-rose-950 cursor-pointer"
                            >
                              <X className="w-3.5 h-3.5" />
                              <span>Rejeter</span>
                            </button>
                          </>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* MODAL: FORMULAIRE DÉCLARATION */}
      <Modal
        open={itemFormOpen}
        onClose={() => setItemFormOpen(false)}
        title={editingItem ? 'Modifier la déclaration' : 'Nouvelle déclaration'}
      >
        <form onSubmit={handleSaveItem} className="space-y-4">
          <Field label="Titre de l’objet" required>
            <input
              type="text"
              value={itemForm.titre}
              onChange={(e) => setItemForm({ ...itemForm, titre: e.target.value })}
              placeholder="Ex. Trousseau de clés avec porte-clé bleu"
              className={inputCls}
            />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Type" required>
              <select
                value={itemForm.typeDeclaration}
                onChange={(e) =>
                  setItemForm({ ...itemForm, typeDeclaration: e.target.value as LostType })
                }
                className={inputCls}
              >
                <option value="Perdu">Perdu</option>
                <option value="Trouvé">Trouvé</option>
              </select>
            </Field>
            <Field label="Catégorie" required>
              <select
                value={itemForm.categorie}
                onChange={(e) => setItemForm({ ...itemForm, categorie: e.target.value })}
                className={inputCls}
              >
                {Object.values(LOST_CATEGORIES).map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Lieu" required>
              <input
                type="text"
                value={itemForm.lieu}
                onChange={(e) => setItemForm({ ...itemForm, lieu: e.target.value })}
                placeholder="Ex. Bibliothèque Universitaire"
                className={inputCls}
              />
            </Field>
            <Field label="Date de perte ou découverte" required>
              <input
                type="date"
                value={itemForm.date}
                onChange={(e) => setItemForm({ ...itemForm, date: e.target.value })}
                className={inputCls}
              />
            </Field>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Salle associée (optionnel)">
              <select
                value={itemForm.resourceId}
                onChange={(e) => setItemForm({ ...itemForm, resourceId: e.target.value })}
                className={inputCls}
              >
                <option value="">Aucune</option>
                {resources
                  .filter((r) => r.type === 'Salle')
                  .map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.nom}
                    </option>
                  ))}
              </select>
            </Field>
            <Field label="Événement associé (optionnel)">
              <select
                value={itemForm.eventId}
                onChange={(e) => setItemForm({ ...itemForm, eventId: e.target.value })}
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
          </div>
          <Field label="Illustration / Image">
            <select
              value={itemForm.image}
              onChange={(e) => setItemForm({ ...itemForm, image: e.target.value })}
              className={inputCls}
            >
              {SAMPLE_IMAGES.map((img) => (
                <option key={img.url} value={img.url}>
                  {img.label}
                </option>
              ))}
            </select>
          </Field>
          {isLostManager && editingItem && (
            <Field label="Statut">
              <select
                value={itemForm.statut}
                onChange={(e) =>
                  setItemForm({ ...itemForm, statut: e.target.value as LostItemStatus })
                }
                className={inputCls}
              >
                {statuses.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </Field>
          )}
          <Field label="Description">
            <textarea
              rows={2}
              value={itemForm.description}
              onChange={(e) => setItemForm({ ...itemForm, description: e.target.value })}
              className={inputCls}
            />
          </Field>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setItemFormOpen(false)}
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

      {claimModal}

      <ConfirmModal
        open={!!deleteItem}
        onClose={() => setDeleteItem(null)}
        onConfirm={() => {
          if (deleteItem) {
            void run(() => removeLostItem(deleteItem.id), 'Déclaration supprimée.');
          }
        }}
        title="Supprimer la déclaration"
        message={`Confirmez-vous la suppression de « ${deleteItem?.titre} » ?`}
        confirmLabel="Supprimer"
        danger
      />
    </div>
  );
}
