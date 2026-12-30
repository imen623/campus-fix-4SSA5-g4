import React, { useCallback, useEffect, useState } from 'react';
import { ArrowLeft, MessageSquare, Plus, UserCheck } from 'lucide-react';

import { useCampus } from '../../context/CampusContext';
import { Ticket, TicketCategory, TicketPriority, TicketStatus } from '../../types/campus';
import { maintenanceApi, type BackendTicket } from '../../lib/maintenanceApi';
import { toFrontendComment, toFrontendTicket } from '../../lib/maintenanceAdapter';
import { parsePositiveInteger, roomResourceApi } from '../../lib/roomResourceApi';
import { getUser, toUserView } from '../../lib/userApi';
import {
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

const CATEGORIES: TicketCategory[] = ['Réseau', 'Équipement', 'Électricité', 'Plomberie'];
const PRIORITIES: TicketPriority[] = ['Faible', 'Moyenne', 'Élevée', 'Urgente'];
const STATUSES: TicketStatus[] = ['Ouvert', 'Affecté', 'En cours', 'Résolu', 'Fermé', 'Annulé'];

const CATEGORIE_TO_BACKEND: Record<TicketCategory, BackendTicket['categorie']> = {
    'Réseau': 'RESEAU',
    'Équipement': 'EQUIPEMENT',
    'Électricité': 'ELECTRICITE',
    'Plomberie': 'PLOMBERIE',
};

const PRIORITE_TO_BACKEND: Record<TicketPriority, BackendTicket['priorite']> = {
    'Faible': 'FAIBLE',
    'Moyenne': 'MOYENNE',
    'Élevée': 'ELEVEE',
    'Urgente': 'URGENTE',
};

export function MaintenanceModule() {
    const {
        currentUser,
        authSubject,
        hasRole,
        users,
        setUsers,
        resources,
        setResources,
        tickets,
        setTickets,
        interventions,
        dataLoading,
        dataErrors,
        getUserName,
        getResourceName,
        showToast,
        requestedTab,
        setRequestedTab,
        focusedRecordId,
        setFocusedRecordId,
        navigateToModule,
    } = useCampus();

    // ===== État API =====
    const [loading, setLoading] = useState(true);
    const [apiError, setApiError] = useState<string | null>(null);
    const [resourceError, setResourceError] = useState<string | null>(null);
    const [saving, setSaving] = useState(false);

    const isManager = hasRole('RESPONSABLE_MAINTENANCE', 'ADMIN');
    const isTech = hasRole('TECHNICIEN');
    const canCreateTicket = hasRole('ETUDIANT', 'RESPONSABLE_MAINTENANCE', 'ADMIN');
    const hasLinkedProfile = Number.isSafeInteger(Number(currentUser.id)) && Number(currentUser.id) > 0;
    const defaultTab = isManager ? 'manage' : isTech ? 'assigned' : 'mine';

    const [activeTab, setActiveTab] = useState<string>(defaultTab);
    const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);
    const [createOpen, setCreateOpen] = useState(false);

    useEffect(() => {
        setActiveTab(defaultTab);
        setSelectedTicketId(null);
        setCreateOpen(false);
    }, [defaultTab, authSubject]);

    useEffect(() => {
        if (requestedTab === 'create') {
            if (canCreateTicket) setCreateOpen(true);
            setRequestedTab(null);
        } else if (requestedTab) {
            if (requestedTab === 'mine' || (requestedTab === 'manage' && isManager) ||
                (requestedTab === 'assigned' && isTech)) setActiveTab(requestedTab);
            setRequestedTab(null);
        }
        if (focusedRecordId) {
            setSelectedTicketId(focusedRecordId);
            setFocusedRecordId(null);
        }
    }, [requestedTab, focusedRecordId, setRequestedTab, setFocusedRecordId, canCreateTicket, isManager, isTech]);

    // ===== Chargement des tickets depuis l'API =====
    const chargerTickets = useCallback(async (signal?: AbortSignal) => {
        try {
            setLoading(true);
            const backendTickets = isManager || isTech
                ? await maintenanceApi.getAllTickets(signal)
                : await maintenanceApi.getMyTickets(signal);
            if (signal?.aborted) return;
            setTickets(backendTickets.map(toFrontendTicket));
            setApiError(null);
        } catch (e) {
            if (!signal?.aborted) setApiError(e instanceof Error ? e.message : 'Erreur de chargement');
        } finally {
            if (!signal?.aborted) setLoading(false);
        }
    }, [isManager, isTech, setTickets]);

    useEffect(() => {
        const controller = new AbortController();
        setTickets([]);
        void chargerTickets(controller.signal);
        return () => controller.abort();
    }, [chargerTickets, authSubject, setTickets]);

    const chargerResources = useCallback(async (signal?: AbortSignal) => {
        try {
            const result = await roomResourceApi.listRessources(undefined, signal);
            if (signal?.aborted) return;
            setResources(result.map((resource) => ({
                id: String(resource.id), codeInventaire: resource.codeInventaire || '', nom: resource.nom,
                type: resource.type === 'SALLE' ? 'Salle' : 'Équipement', categorie: resource.categorie,
                description: resource.description || '', localisation: resource.localisation,
                capacite: resource.capacite ?? 0,
                statut: resource.statut === 'ACTIVE' ? 'Disponible'
                    : resource.statut === 'EN_MAINTENANCE' ? 'En maintenance' : 'Hors service',
            })));
            setResourceError(null);
        } catch (e) {
            if (!signal?.aborted) {
                setResources([]);
                setResourceError(e instanceof Error ? e.message : 'Impossible de charger les ressources.');
            }
        }
    }, [setResources]);

    useEffect(() => {
        const controller = new AbortController();
        void chargerResources(controller.signal);
        return () => controller.abort();
    }, [chargerResources, authSubject]);

    useEffect(() => {
        if (!isManager && !isTech) return;
        const ids = Array.from(new Set(tickets.flatMap((ticket) => [
            ticket.createurId, ticket.technicienId, ...ticket.commentaires.map((comment) => comment.auteurId),
        ]))).filter((id): id is string => !!id && id !== currentUser.id && !users.some((user) => user.id === id));
        if (!ids.length) return;
        let cancelled = false;
        void Promise.allSettled(ids.map(getUser)).then((results) => {
            if (cancelled) return;
            const loaded = results.flatMap((result) => result.status === 'fulfilled' ? [toUserView(result.value)] : []);
            if (loaded.length) setUsers((previous) => [
                ...previous, ...loaded.filter((user) => !previous.some((entry) => entry.id === user.id)),
            ]);
        });
        return () => { cancelled = true; };
    }, [tickets, users, currentUser.id, isManager, isTech, setUsers]);

    const [search, setSearch] = useState('');
    const [statusFilter, setStatusFilter] = useState('');
    const [priorityFilter, setPriorityFilter] = useState('');
    const [categoryFilter, setCategoryFilter] = useState('');
    const [techFilter, setTechFilter] = useState('');
    const [page, setPage] = useState(1);

    const [newTicket, setNewTicket] = useState({
        titre: '',
        description: '',
        categorie: 'Équipement' as TicketCategory,
        priorite: 'Moyenne' as TicketPriority,
        resourceId: '',
    });

    const [assignTicket, setAssignTicket] = useState<Ticket | null>(null);
    const [selectedTechId, setSelectedTechId] = useState('');
    const [commentText, setCommentText] = useState('');

    const technicians = users.filter((u) => u.role === 'TECHNICIEN' && u.statut === 'Actif');
    const ownTickets = hasLinkedProfile ? tickets.filter((ticket) => ticket.createurId === currentUser.id) : [];
    const assignedTickets = hasLinkedProfile ? tickets.filter((ticket) => ticket.technicienId === currentUser.id) : [];

    const tabs = [
        ...(isManager ? [{ id: 'manage', label: 'Gestion des tickets', count: tickets.length }] : []),
        ...(isTech
            ? [
                {
                    id: 'assigned',
                    label: 'Tickets affectés',
                    count: assignedTickets.length,
                },
            ]
            : []),
        {
            id: 'mine',
            label: 'Mes tickets',
            count: ownTickets.length,
        },
    ];

    const baseTickets =
        activeTab === 'manage'
            ? tickets
            : activeTab === 'assigned'
                ? assignedTickets
                : ownTickets;

    const filteredTickets = baseTickets.filter((t) => {
        const q = search.trim().toLowerCase();
        const matchesSearch =
            !q ||
            t.reference.toLowerCase().includes(q) ||
            t.titre.toLowerCase().includes(q) ||
            getResourceName(t.resourceId).toLowerCase().includes(q);
        const matchesStatus = !statusFilter || t.statut === statusFilter;
        const matchesPriority = !priorityFilter || t.priorite === priorityFilter;
        const matchesCategory = !categoryFilter || t.categorie === categoryFilter;
        const matchesTech = !techFilter || t.technicienId === techFilter;
        return matchesSearch && matchesStatus && matchesPriority && matchesCategory && matchesTech;
    });

    const pageSize = 6;
    useEffect(() => {
        setPage((current) => Math.min(current, Math.max(1, Math.ceil(filteredTickets.length / pageSize))));
    }, [filteredTickets.length]);
    const paginatedTickets = filteredTickets.slice((page - 1) * pageSize, page * pageSize);

    const selectedTicket = tickets.find((t) => t.id === selectedTicketId) || null;
    const linkedInterventions = selectedTicket
        ? interventions.filter((i) => i.ticketId === selectedTicket.id)
        : [];

    const updateStoredTicket = (backendTicket: BackendTicket) => {
        const updated = toFrontendTicket(backendTicket);
        setTickets((previous) => previous.some((ticket) => ticket.id === updated.id)
            ? previous.map((ticket) => ticket.id === updated.id ? updated : ticket)
            : [updated, ...previous]);
    };

    const resourceNotice = resourceError && (
        <div role="alert" className="p-3 rounded-lg border border-amber-200 dark:border-amber-800 text-sm text-amber-800 dark:text-amber-300">
            <p>Les ressources ne sont pas disponibles : {resourceError}</p>
            <button type="button" onClick={() => void chargerResources()} className="mt-1 underline">Réessayer le chargement des ressources</button>
        </div>
    );

    // ===== Création ticket via API (Ressource concernée optionnelle) =====
    const handleCreateTicket = async (e: React.FormEvent) => {
        e.preventDefault();
        if (saving || !canCreateTicket) return;
        if (!hasLinkedProfile) {
            showToast('error', 'Votre compte Campus Fix doit être lié à votre session pour créer un ticket.');
            return;
        }
        if (!newTicket.titre.trim() || !newTicket.description.trim()) {
            showToast('error', 'Veuillez remplir le titre et la description.');
            return;
        }
        setSaving(true);
        try {
            const created = await maintenanceApi.createTicket({
                titre: newTicket.titre.trim(),
                description: newTicket.description.trim(),
                categorie: CATEGORIE_TO_BACKEND[newTicket.categorie],
                priorite: PRIORITE_TO_BACKEND[newTicket.priorite],
                idUserCreateur: parsePositiveInteger(currentUser.id, 'Créateur'),
                idRessourceConcernee: newTicket.resourceId ? parsePositiveInteger(newTicket.resourceId, 'Ressource') : null,
            });
            updateStoredTicket(created);
            setCreateOpen(false);
            setSelectedTicketId(String(created.idTicket));
            setNewTicket({
                titre: '',
                description: '',
                categorie: 'Équipement',
                priorite: 'Moyenne',
                resourceId: '',
            });
            showToast('success', 'Ticket créé avec succès.');
        } catch (e) {
            showToast('error', e instanceof Error ? e.message : 'Erreur de création');
        } finally {
            setSaving(false);
        }
    };

    // ===== Affectation via API =====
    const handleAssignTech = async (e: React.FormEvent) => {
        e.preventDefault();
        if (saving || !isManager) return;
        if (!assignTicket || !selectedTechId) {
            showToast('error', 'Veuillez sélectionner un technicien.');
            return;
        }
        setSaving(true);
        try {
            const technicianId = parsePositiveInteger(selectedTechId, 'Technicien');
            const technician = toUserView(await getUser(technicianId));
            if (technician.role !== 'TECHNICIEN' || technician.statut !== 'Actif') {
                throw new Error('L’utilisateur sélectionné doit être un technicien actif.');
            }
            const updated = await maintenanceApi.affecterTechnicien(Number(assignTicket.id), technicianId);
            updateStoredTicket(updated);
            setUsers((previous) => [...previous.filter((user) => user.id !== technician.id), technician]);
            showToast('success', `Technicien affecté au ticket ${assignTicket.reference}.`);
            setAssignTicket(null);
        } catch (e) {
            showToast('error', e instanceof Error ? e.message : "Erreur d'affectation");
        } finally {
            setSaving(false);
        }
    };

    // ===== Clôture autorisée par l'API =====
    const handleCloseTicket = async (ticketId: string) => {
        if (saving || !isManager) return;
        setSaving(true);
        try {
            updateStoredTicket(await maintenanceApi.validerTicket(Number(ticketId)));
            showToast('success', 'Ticket clôturé.');
        } catch (e) {
            showToast('error', e instanceof Error ? e.message : 'Erreur de validation');
        } finally {
            setSaving(false);
        }
    };

    // ===== Commentaire via API =====
    const handleAddComment = async (e: React.FormEvent) => {
        e.preventDefault();
        if (saving || !selectedTicket || !commentText.trim()) return;
        if (!hasLinkedProfile) {
            showToast('error', 'Votre compte Campus Fix doit être lié à votre session pour commenter.');
            return;
        }
        setSaving(true);
        try {
            const created = await maintenanceApi.ajouterCommentaire(
                Number(selectedTicket.id), commentText.trim(), parsePositiveInteger(currentUser.id, 'Auteur'),
            );
            setTickets((previous) => previous.map((ticket) => ticket.id === selectedTicket.id
                ? { ...ticket, commentaires: [...ticket.commentaires, toFrontendComment(created)] } : ticket));
            setCommentText('');
            showToast('success', 'Commentaire ajouté.');
        } catch (e) {
            showToast('error', e instanceof Error ? e.message : 'Erreur de commentaire');
        } finally {
            setSaving(false);
        }
    };

    // ===== Rendu : chargement =====
    if (loading) {
        return <div className="p-6 text-sm text-slate-500">Chargement des tickets...</div>;
    }

    // ===== Rendu : erreur API =====
    if (apiError) {
        return (
            <div className="p-6 space-y-3">
                <div className="p-4 bg-red-50 border border-red-200 rounded-lg text-sm text-red-700">
                    {apiError}
                </div>
                <button
                    onClick={() => void chargerTickets()}
                    className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800"
                >
                    Réessayer
                </button>
            </div>
        );
    }

    // ===== Rendu : détail ticket =====
    if (selectedTicket) {
        const techUser = users.find((u) => u.id === selectedTicket.technicienId);
        const isClosed = selectedTicket.statut === 'Fermé' || selectedTicket.statut === 'Annulé';

        return (
            <div className="space-y-6">
                {resourceNotice}
                <div className="flex flex-wrap items-center justify-between gap-3">
                    <button
                        type="button"
                        onClick={() => setSelectedTicketId(null)}
                        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                    >
                        <ArrowLeft className="w-4 h-4" />
                        <span>Retour à la liste des tickets</span>
                    </button>

                    <div className="flex flex-wrap items-center gap-2">
                        {isManager && !isClosed && (
                            <button
                                type="button"
                                onClick={() => {
                                    setAssignTicket(selectedTicket);
                                    setSelectedTechId(selectedTicket.technicienId || technicians[0]?.id || '');
                                }}
                                className="inline-flex items-center gap-2 px-3.5 py-2 text-sm font-medium text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                            >
                                <UserCheck className="w-4 h-4" />
                                <span>Affecter un technicien</span>
                            </button>
                        )}
                        {isManager && !isClosed && (
                            <button
                                type="button"
                                disabled={saving}
                                onClick={() => void handleCloseTicket(selectedTicket.id)}
                                className="px-3 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50"
                            >
                                Clôturer le ticket
                            </button>
                        )}
                    </div>
                </div>

                <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
                    <div className="lg:col-span-8 space-y-6">
                        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6">
                            <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b border-slate-200 dark:border-slate-800">
                                <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-2">
                  <span className="font-mono font-medium text-slate-800 dark:text-slate-200">
                    {selectedTicket.reference}
                  </span>
                                    <span aria-hidden="true">·</span>
                                    <span>{selectedTicket.categorie}</span>
                                    <span aria-hidden="true">·</span>
                                    <span className="tabular-nums">Créé le {selectedTicket.dateCreation}</span>
                                </div>
                                <div className="flex items-center gap-2">
                                    <StatusBadge label={selectedTicket.priorite} />
                                    <StatusBadge label={selectedTicket.statut} />
                                </div>
                            </div>

                            <h2 className="mt-4 font-display text-xl font-bold text-slate-900 dark:text-slate-100">
                                {selectedTicket.titre}
                            </h2>
                            <p className="mt-3 text-sm text-slate-600 dark:text-slate-300 leading-relaxed whitespace-pre-line">
                                {selectedTicket.description}
                            </p>
                        </div>

                        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6">
                            <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100 flex items-center gap-2">
                                <MessageSquare className="w-4 h-4 text-slate-400" />
                                <span>Commentaires ({selectedTicket.commentaires.length})</span>
                            </h3>

                            <div className="mt-4 divide-y divide-slate-100 dark:divide-slate-800">
                                {selectedTicket.commentaires.length === 0 ? (
                                    <p className="py-4 text-sm text-slate-500 dark:text-slate-400">
                                        Aucun commentaire pour le moment.
                                    </p>
                                ) : (
                                    selectedTicket.commentaires.map((c) => (
                                        <div key={c.id} className="py-3.5">
                                            <div className="flex items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400">
                        <span className="font-medium text-slate-900 dark:text-slate-100">
                          {getUserName(c.auteurId)}
                        </span>
                                                <span className="tabular-nums">{c.date}</span>
                                            </div>
                                            <p className="mt-1.5 text-sm text-slate-700 dark:text-slate-300">{c.contenu}</p>
                                        </div>
                                    ))
                                )}
                            </div>

                            <form
                                onSubmit={handleAddComment}
                                className="mt-4 pt-4 border-t border-slate-200 dark:border-slate-800 space-y-3"
                            >
                <textarea
                    rows={2}
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    placeholder="Ajouter une précision technique ou un suivi..."
                    className={inputCls}
                />
                                <div className="flex justify-end">
                                    <button
                                        type="submit"
                                        disabled={saving || !hasLinkedProfile || !commentText.trim()}
                                        className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
                                    >
                                        Ajouter un commentaire
                                    </button>
                                </div>
                            </form>
                        </div>
                    </div>

                    <div className="lg:col-span-4 space-y-6">
                        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6 space-y-4">
                            <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                                Informations associées
                            </h3>
                            <dl className="space-y-3 text-sm">
                                <div>
                                    <dt className="text-xs text-slate-500 dark:text-slate-400">Ressource concernée</dt>
                                    <dd className="mt-0.5 font-medium text-blue-700 dark:text-blue-400">
                                        <button
                                            type="button"
                                            onClick={() => navigateToModule('resources', 'catalog')}
                                            className="hover:underline text-left cursor-pointer"
                                        >
                                            {getResourceName(selectedTicket.resourceId)}
                                        </button>
                                    </dd>
                                </div>
                                <div>
                                    <dt className="text-xs text-slate-500 dark:text-slate-400">Créateur</dt>
                                    <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                                        {getUserName(selectedTicket.createurId)}
                                    </dd>
                                </div>
                                <div>
                                    <dt className="text-xs text-slate-500 dark:text-slate-400">Technicien affecté</dt>
                                    <dd className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                                        {techUser ? `${techUser.prenom} ${techUser.nom}` : getUserName(selectedTicket.technicienId)}
                                    </dd>
                                    {techUser && (
                                        <dd className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                                            {techUser.email} · {techUser.telephone}
                                        </dd>
                                    )}
                                </div>
                            </dl>
                        </div>

                        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6">
                            <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">
                                Interventions associées
                            </h3>
                            {!isManager && !isTech ? (
                                <p className="mt-3 text-sm text-slate-500 dark:text-slate-400">
                                    Le suivi détaillé des interventions est réservé aux équipes de maintenance.
                                </p>
                            ) : dataLoading ? (
                                <p role="status" className="mt-3 text-sm text-slate-500 dark:text-slate-400">
                                    Chargement des interventions…
                                </p>
                            ) : dataErrors.interventions ? (
                                <p role="alert" className="mt-3 text-sm text-red-700 dark:text-red-400">
                                    {dataErrors.interventions}
                                </p>
                            ) : linkedInterventions.length === 0 ? (
                                <p className="mt-3 text-sm text-slate-500 dark:text-slate-400">
                                    Aucune intervention technique encore planifiée pour ce ticket.
                                </p>
                            ) : (
                                <div className="mt-3 divide-y divide-slate-100 dark:divide-slate-800">
                                    {linkedInterventions.map((intv) => (
                                        <div key={intv.id} className="py-3 space-y-1">
                                            <div className="flex items-center justify-between gap-2">
                        <span className="font-mono text-xs font-medium text-slate-800 dark:text-slate-200">
                          {intv.reference}
                        </span>
                                                <StatusBadge label={intv.statut} />
                                            </div>
                                            <p className="text-xs text-slate-600 dark:text-slate-300">{intv.description}</p>
                                            <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                                                Planifiée : {intv.datePlanifiee}
                                            </div>
                                            {(isTech || isManager) && (
                                                <button
                                                    type="button"
                                                    onClick={() => navigateToModule('interventions', 'list', intv.id)}
                                                    className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                                                >
                                                    Consulter l’intervention →
                                                </button>
                                            )}
                                        </div>
                                    ))}
                                </div>
                            )}
                        </div>
                    </div>
                </div>

                <Modal
                    open={!!assignTicket}
                    onClose={() => setAssignTicket(null)}
                    title="Affecter un technicien"
                    subtitle={assignTicket ? `${assignTicket.reference} — ${assignTicket.titre}` : ''}
                >
                    <form onSubmit={handleAssignTech} className="space-y-4">
                        <Field label="Identifiant du technicien" required>
                            <input
                                type="number"
                                min="1"
                                step="1"
                                required
                                value={selectedTechId}
                                onChange={(event) => setSelectedTechId(event.target.value)}
                                className={inputCls}
                            />
                        </Field>
                        <p className="text-xs text-slate-500 dark:text-slate-400">Sélectionnez un technicien connu ou indiquez son identifiant Campus Fix.</p>
                        <div className="space-y-2">
                            {technicians.map((tech) => (
                                <label
                                    key={tech.id}
                                    className={`flex items-start gap-3 p-3.5 rounded-lg border cursor-pointer ${
                                        selectedTechId === tech.id
                                            ? 'border-blue-700 dark:border-blue-500 bg-blue-50/50 dark:bg-blue-950/50'
                                            : 'border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800'
                                    }`}
                                >
                                    <input
                                        type="radio"
                                        name="techId"
                                        value={tech.id}
                                        checked={selectedTechId === tech.id}
                                        onChange={() => setSelectedTechId(tech.id)}
                                        className="mt-1"
                                    />
                                    <div>
                                        <div className="text-sm font-medium text-slate-900 dark:text-slate-100">
                                            {tech.prenom} {tech.nom}
                                        </div>
                                        <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                                            {tech.departement} · {tech.email} ·{' '}
                                            <span className="tabular-nums">{tech.telephone}</span>
                                        </div>
                                    </div>
                                </label>
                            ))}
                        </div>
                        <div className="flex justify-end gap-3 pt-2">
                            <button
                                type="button"
                                onClick={() => setAssignTicket(null)}
                                className="px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                            >
                                Annuler
                            </button>
                            <button
                                type="submit"
                                disabled={saving || !selectedTechId}
                                className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
                            >
                                Affecter
                            </button>
                        </div>
                    </form>
                </Modal>
            </div>
        );
    }

    // ===== Rendu : liste des tickets =====
    return (
        <div className="space-y-6">
            {resourceNotice}
            <TabBar
                tabs={tabs}
                activeTab={activeTab}
                onChange={(id) => {
                    setActiveTab(id);
                    setPage(1);
                }}
            />

            <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-4 space-y-3">
                <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
                    <div className="flex flex-wrap items-center gap-2.5 flex-1">
                        <SearchInput
                            value={search}
                            onChange={(v) => {
                                setSearch(v);
                                setPage(1);
                            }}
                            placeholder="Rechercher par référence, titre ou salle..."
                        />
                        <SelectFilter
                            label="Statut"
                            value={statusFilter}
                            onChange={(v) => {
                                setStatusFilter(v);
                                setPage(1);
                            }}
                            options={STATUSES.map((s) => ({ value: s, label: s }))}
                        />
                        <SelectFilter
                            label="Priorité"
                            value={priorityFilter}
                            onChange={(v) => {
                                setPriorityFilter(v);
                                setPage(1);
                            }}
                            options={PRIORITIES.map((p) => ({ value: p, label: p }))}
                        />
                        <SelectFilter
                            label="Catégorie"
                            value={categoryFilter}
                            onChange={(v) => {
                                setCategoryFilter(v);
                                setPage(1);
                            }}
                            options={CATEGORIES.map((c) => ({ value: c, label: c }))}
                        />
                        {isManager && (
                            <SelectFilter
                                label="Technicien"
                                value={techFilter}
                                onChange={(v) => {
                                    setTechFilter(v);
                                    setPage(1);
                                }}
                                options={technicians.map((t) => ({ value: t.id, label: `${t.prenom} ${t.nom}` }))}
                            />
                        )}
                    </div>
                    <button
                        type="button"
                        onClick={() => void chargerTickets()}
                        disabled={saving}
                        className="px-4 py-2 text-sm font-medium text-blue-700 dark:text-blue-400 border border-blue-200 dark:border-blue-800 rounded-lg disabled:opacity-50"
                    >
                        Actualiser
                    </button>
                    {canCreateTicket && (
                        <button
                            type="button"
                            disabled={!hasLinkedProfile || saving}
                            onClick={() => setCreateOpen(true)}
                            className="inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
                        >
                            <Plus className="w-4 h-4" />
                            <span>Signaler un problème</span>
                        </button>
                    )}
                </div>
            </div>

            {filteredTickets.length === 0 ? (
                <EmptyState
                    title="Aucun ticket correspondant"
                    description="Aucun ticket ne correspond aux filtres sélectionnés ou vous n’avez pas encore créé de signalement."
                    actionLabel={canCreateTicket && hasLinkedProfile ? 'Créer un ticket' : undefined}
                    onAction={canCreateTicket && hasLinkedProfile ? () => setCreateOpen(true) : undefined}
                />
            ) : (
                <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
                    <div className="hidden lg:block overflow-x-auto">
                        <table className="w-full text-left border-collapse">
                            <thead>
                            <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                                <th className="py-3 px-4">Référence</th>
                                <th className="py-3 px-4">Titre</th>
                                <th className="py-3 px-4">Catégorie</th>
                                <th className="py-3 px-4">Priorité</th>
                                <th className="py-3 px-4">Statut</th>
                                <th className="py-3 px-4">Ressource</th>
                                <th className="py-3 px-4">Créateur</th>
                                <th className="py-3 px-4">Technicien</th>
                                <th className="py-3 px-4">Création</th>
                                <th className="py-3 px-4 text-right">Actions</th>
                            </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                            {paginatedTickets.map((t) => (
                                <tr key={t.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                                    <td className="py-3 px-4 font-mono text-xs text-slate-700 dark:text-slate-300 whitespace-nowrap">
                                        {t.reference}
                                    </td>
                                    <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100 max-w-[220px] truncate">
                                        {t.titre}
                                    </td>
                                    <td className="py-3 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                                        {t.categorie}
                                    </td>
                                    <td className="py-3 px-4">
                                        <StatusBadge label={t.priorite} />
                                    </td>
                                    <td className="py-3 px-4">
                                        <StatusBadge label={t.statut} />
                                    </td>
                                    <td className="py-3 px-4 text-slate-700 dark:text-slate-300 whitespace-nowrap">
                                        {getResourceName(t.resourceId)}
                                    </td>
                                    <td className="py-3 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                                        {getUserName(t.createurId)}
                                    </td>
                                    <td className="py-3 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">
                                        {getUserName(t.technicienId)}
                                    </td>
                                    <td className="py-3 px-4 text-slate-500 dark:text-slate-400 tabular-nums whitespace-nowrap">
                                        {t.dateCreation}
                                    </td>
                                    <td className="py-3 px-4 text-right whitespace-nowrap">
                                        <div className="inline-flex items-center gap-2">
                                            <button
                                                type="button"
                                                onClick={() => setSelectedTicketId(t.id)}
                                                className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline cursor-pointer"
                                            >
                                                Consulter
                                            </button>
                                            {isManager && t.statut !== 'Fermé' && t.statut !== 'Annulé' && (
                                                <button
                                                    type="button"
                                                    onClick={() => {
                                                        setAssignTicket(t);
                                                        setSelectedTechId(t.technicienId || technicians[0]?.id || '');
                                                    }}
                                                    className="text-xs font-medium text-slate-700 dark:text-slate-300 hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
                                                >
                                                    Affecter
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
                        {paginatedTickets.map((t) => (
                            <div key={t.id} className="p-4 space-y-2.5">
                                <div className="flex items-start justify-between gap-3">
                                    <div>
                                        <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-2">
                                            <span className="font-mono">{t.reference}</span>
                                            <span aria-hidden="true">·</span>
                                            <span>{t.categorie}</span>
                                        </div>
                                        <div className="mt-0.5 font-medium text-slate-900 dark:text-slate-100">
                                            {t.titre}
                                        </div>
                                    </div>
                                    <StatusBadge label={t.statut} />
                                </div>
                                <div className="text-xs text-slate-600 dark:text-slate-300 flex flex-wrap items-center gap-2">
                                    <span>{getResourceName(t.resourceId)}</span>
                                    <span aria-hidden="true">·</span>
                                    <span>Priorité : {t.priorite}</span>
                                    <span aria-hidden="true">·</span>
                                    <span className="tabular-nums">{t.dateCreation}</span>
                                </div>
                                <div className="pt-1 flex items-center gap-2">
                                    <button
                                        type="button"
                                        onClick={() => setSelectedTicketId(t.id)}
                                        className="px-3 py-1.5 text-xs font-medium text-blue-700 dark:text-blue-400 border border-blue-200 dark:border-blue-800 rounded-lg"
                                    >
                                        Consulter
                                    </button>
                                    {isManager && t.statut !== 'Fermé' && t.statut !== 'Annulé' && (
                                        <button
                                            type="button"
                                            onClick={() => {
                                                setAssignTicket(t);
                                                setSelectedTechId(t.technicienId || technicians[0]?.id || '');
                                            }}
                                            className="px-3 py-1.5 text-xs font-medium text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 rounded-lg"
                                        >
                                            Affecter
                                        </button>
                                    )}
                                </div>
                            </div>
                        ))}
                    </div>

                    <div className="px-4 pb-4">
                        <Pagination
                            currentPage={page}
                            totalItems={filteredTickets.length}
                            pageSize={pageSize}
                            onPageChange={setPage}
                        />
                    </div>
                </div>
            )}

            <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Signaler un problème">
                <form onSubmit={handleCreateTicket} className="space-y-4">
                    <Field label="Titre du problème" required>
                        <input
                            type="text"
                            value={newTicket.titre}
                            onChange={(e) => setNewTicket({ ...newTicket, titre: e.target.value })}
                            placeholder="Ex. Vidéoprojecteur hors tension"
                            className={inputCls}
                        />
                    </Field>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <Field label="Catégorie" required>
                            <select
                                value={newTicket.categorie}
                                onChange={(e) =>
                                    setNewTicket({ ...newTicket, categorie: e.target.value as TicketCategory })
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
                        <Field label="Priorité" required>
                            <select
                                value={newTicket.priorite}
                                onChange={(e) =>
                                    setNewTicket({ ...newTicket, priorite: e.target.value as TicketPriority })
                                }
                                className={inputCls}
                            >
                                {PRIORITIES.map((p) => (
                                    <option key={p} value={p}>
                                        {p}
                                    </option>
                                ))}
                            </select>
                        </Field>
                    </div>
                    <Field label="Ressource concernée">
                        <select
                            value={newTicket.resourceId}
                            onChange={(e) => setNewTicket({ ...newTicket, resourceId: e.target.value })}
                            className={inputCls}
                        >
                            <option value="">— Aucune —</option>
                            {resources.map((r) => (
                                <option key={r.id} value={r.id}>
                                    {r.nom} ({r.localisation})
                                </option>
                            ))}
                        </select>
                    </Field>
                    <Field label="Description détaillée" required>
            <textarea
                rows={3}
                value={newTicket.description}
                onChange={(e) => setNewTicket({ ...newTicket, description: e.target.value })}
                placeholder="Décrivez les symptômes constatés et l’emplacement exact..."
                className={inputCls}
            />
                    </Field>
                    <div className="pt-2 flex justify-end gap-3">
                        <button
                            type="button"
                            onClick={() => setCreateOpen(false)}
                            className="px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                        >
                            Annuler
                        </button>
                        <button
                            type="submit"
                            disabled={saving || !hasLinkedProfile || !canCreateTicket}
                            className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
                        >
                            Créer le ticket
                        </button>
                    </div>
                </form>
            </Modal>

            <Modal
                open={!!assignTicket}
                onClose={() => setAssignTicket(null)}
                title="Affecter un technicien"
                subtitle={assignTicket ? `${assignTicket.reference} — ${assignTicket.titre}` : ''}
            >
                <form onSubmit={handleAssignTech} className="space-y-4">
                    <Field label="Identifiant du technicien" required>
                        <input
                            type="number"
                            min="1"
                            step="1"
                            required
                            value={selectedTechId}
                            onChange={(event) => setSelectedTechId(event.target.value)}
                            className={inputCls}
                        />
                    </Field>
                    <p className="text-xs text-slate-500 dark:text-slate-400">Sélectionnez un technicien connu ou indiquez son identifiant Campus Fix.</p>
                    <div className="space-y-2">
                        {technicians.map((tech) => (
                            <label
                                key={tech.id}
                                className={`flex items-start gap-3 p-3.5 rounded-lg border cursor-pointer ${
                                    selectedTechId === tech.id
                                        ? 'border-blue-700 dark:border-blue-500 bg-blue-50/50 dark:bg-blue-950/50'
                                        : 'border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800'
                                }`}
                            >
                                <input
                                    type="radio"
                                    name="techIdTable"
                                    value={tech.id}
                                    checked={selectedTechId === tech.id}
                                    onChange={() => setSelectedTechId(tech.id)}
                                    className="mt-1"
                                />
                                <div>
                                    <div className="text-sm font-medium text-slate-900 dark:text-slate-100">
                                        {tech.prenom} {tech.nom}
                                    </div>
                                    <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                                        {tech.departement} · {tech.email} ·{' '}
                                        <span className="tabular-nums">{tech.telephone}</span>
                                    </div>
                                </div>
                            </label>
                        ))}
                    </div>
                    <div className="flex justify-end gap-3 pt-2">
                        <button
                            type="button"
                            onClick={() => setAssignTicket(null)}
                            className="px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-300 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                        >
                            Annuler
                        </button>
                        <button
                            type="submit"
                            disabled={saving || !selectedTechId}
                            className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 cursor-pointer"
                        >
                            Affecter
                        </button>
                    </div>
                </form>
            </Modal>
        </div>
    );
}
