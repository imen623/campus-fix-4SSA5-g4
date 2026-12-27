import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ExternalLink, Eye, Pencil, Plus, RefreshCw, Search, Trash2 } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { ROLE_LABELS } from '../../data/campusData';
import type { User, UserStatus } from '../../types/campus';
import { createUser, deleteUser, getUser, listUsers, toUserView, updateUser } from '../../lib/userApi';
import type { BackendUserRole, BackendUserStatus, UserRequest } from '../../lib/userApi';
import {
  EmptyState, Field, Modal, Pagination, SearchInput, SelectFilter, StatusBadge, TabBar, inputCls,
} from '../ui/CommonUI';

const ALL_ROLES: BackendUserRole[] = [
  'ETUDIANT', 'TECHNICIEN', 'RESPONSABLE_MAINTENANCE', 'RESPONSABLE_EVENEMENT',
  'GESTIONNAIRE_PARKING', 'GESTIONNAIRE_OBJETS_TROUVES', 'ADMIN',
];
const ALL_STATUSES: UserStatus[] = ['Actif', 'Inactif', 'Suspendu'];
const STATUS_VALUES: Record<UserStatus, BackendUserStatus> = {
  Actif: 'ACTIF', Inactif: 'INACTIF', Suspendu: 'SUSPENDU',
};
const panelCls = 'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl';
const primaryCls = 'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';
const secondaryCls = 'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';
const errorCls = 'p-4 rounded-lg border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/40 text-sm text-rose-800 dark:text-rose-200';

interface UserForm {
  prenom: string;
  nom: string;
  username: string;
  email: string;
  role: BackendUserRole;
  statut: UserStatus;
  keycloakId: string;
  hasProfile: boolean;
  telephone: string;
  departement: string;
  numeroEtudiant: string;
  niveau: string;
}

function emptyForm(): UserForm {
  return {
    prenom: '', nom: '', username: '', email: '', role: 'ETUDIANT', statut: 'Actif',
    keycloakId: '', hasProfile: false, telephone: '', departement: '', numeroEtudiant: '', niveau: '',
  };
}

function formFromUser(user: User): UserForm {
  return {
    prenom: user.prenom, nom: user.nom, username: user.username, email: user.email,
    role: user.role as BackendUserRole, statut: user.statut, keycloakId: user.keycloakId ?? '',
    hasProfile: user.profil != null,
    telephone: user.profil?.telephone ?? '', departement: user.profil?.departement ?? '',
    numeroEtudiant: user.profil?.numeroEtudiant ?? '', niveau: user.profil?.niveau ?? '',
  };
}

function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : 'La requête a échoué. Veuillez réessayer.';
}

function validId(value: string): boolean {
  return /^[1-9]\d*$/.test(value.trim()) && Number.isSafeInteger(Number(value));
}

function Details({ user, linkage = false }: { user: User; linkage?: boolean }) {
  const rows: [string, string][] = [
    ['Identifiant Campus Fix', user.id], ['Prénom', user.prenom], ['Nom', user.nom],
    ['Nom d’utilisateur', user.username], ['Email', user.email],
    ['Rôle Campus Fix', ROLE_LABELS[user.role] ?? user.role],
    ['Téléphone', user.profil?.telephone ?? ''], ['Département', user.profil?.departement ?? ''],
  ];
  if (user.role === 'ETUDIANT') {
    rows.push(['Numéro étudiant', user.profil?.numeroEtudiant ?? ''], ['Niveau', user.profil?.niveau ?? '']);
  }
  if (linkage) rows.push(['Identifiant Keycloak lié', user.keycloakId ?? '']);
  return (
    <dl className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
      {rows.map(([label, value]) => (
        <div key={label} className="min-w-0">
          <dt className="text-xs font-medium text-slate-500 dark:text-slate-400">{label}</dt>
          <dd className="mt-1 text-sm text-slate-900 dark:text-slate-100 break-words">{value || 'Non renseigné'}</dd>
        </div>
      ))}
      <div>
        <dt className="text-xs font-medium text-slate-500 dark:text-slate-400">Statut Campus Fix</dt>
        <dd className="mt-1"><StatusBadge label={user.statut} /></dd>
      </div>
    </dl>
  );
}

export function UsersModule() {
  const {
    currentUser, users, hasRole, refreshData, reloadProfile, profileLoading, profileError,
    openAccount, showToast, requestedTab, setRequestedTab,
  } = useCampus();
  const isAdmin = hasRole('ADMIN');
  const canLookup = hasRole('ADMIN', 'TECHNICIEN', 'RESPONSABLE_MAINTENANCE');
  const hasLinkedProfile = validId(currentUser.id);

  const [activeTab, setActiveTab] = useState('profile');
  const [directoryUsers, setDirectoryUsers] = useState<User[]>(users);
  const [directoryLoading, setDirectoryLoading] = useState(false);
  const [directoryError, setDirectoryError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(1);
  const [detailUser, setDetailUser] = useState<User | null>(null);
  const [lookupId, setLookupId] = useState('');
  const [lookupError, setLookupError] = useState<string | null>(null);
  const [readBusy, setReadBusy] = useState(false);
  const [accountBusy, setAccountBusy] = useState(false);
  const [formOpen, setFormOpen] = useState(false);
  const [editingUser, setEditingUser] = useState<User | null>(null);
  const [userForm, setUserForm] = useState<UserForm>(emptyForm);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<User | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  useEffect(() => { setDirectoryUsers(users); }, [users]);

  useEffect(() => {
    if (requestedTab === 'users' && isAdmin) setActiveTab('directory');
    if (requestedTab === 'profile') setActiveTab('profile');
    if (requestedTab === 'users' || requestedTab === 'profile') setRequestedTab(null);
  }, [requestedTab, isAdmin, setRequestedTab]);

  const loadDirectory = useCallback(async () => {
    if (!isAdmin) return;
    setDirectoryLoading(true);
    setDirectoryError(null);
    try {
      const result = await listUsers();
      setDirectoryUsers(result.map(toUserView));
    } catch (error) {
      setDirectoryError(messageOf(error));
    } finally {
      setDirectoryLoading(false);
    }
  }, [isAdmin]);

  useEffect(() => { void loadDirectory(); }, [loadDirectory]);

  const filteredUsers = useMemo(() => directoryUsers.filter((user) => {
    const q = search.trim().toLowerCase();
    return (!q || [user.prenom, user.nom, user.username, user.email, user.id].join(' ').toLowerCase().includes(q))
      && (!roleFilter || user.role === roleFilter)
      && (!statusFilter || user.statut === statusFilter);
  }), [directoryUsers, search, roleFilter, statusFilter]);
  const pageSize = 6;
  const currentPage = Math.min(page, Math.max(1, Math.ceil(filteredUsers.length / pageSize)));
  const paginatedUsers = filteredUsers.slice((currentPage - 1) * pageSize, currentPage * pageSize);
  const currentTab = isAdmin ? activeTab : 'profile';

  async function syncAfterMutation() {
    const results = await Promise.allSettled([refreshData(), reloadProfile(), loadDirectory()]);
    if (results.some((result) => result.status === 'rejected')) {
      showToast('info', 'Modification enregistrée. Actualisez les données pour vérifier leur affichage.');
    }
  }

  async function refreshProfile() {
    setRefreshing(true);
    try { await reloadProfile(); }
    catch (error) { showToast('error', messageOf(error)); }
    finally { setRefreshing(false); }
  }

  async function showUser(id: string, edit = false) {
    if (readBusy) return;
    if (!validId(id)) {
      setLookupError('Saisissez un identifiant utilisateur entier et positif.');
      return;
    }
    setReadBusy(true);
    setLookupError(null);
    try {
      const user = toUserView(await getUser(id.trim()));
      if (edit && isAdmin) {
        setEditingUser(user);
        setUserForm(formFromUser(user));
        setFormError(null);
        setFormOpen(true);
      } else {
        setDetailUser(user);
      }
    } catch (error) {
      setLookupError(messageOf(error));
      showToast('error', messageOf(error));
    } finally {
      setReadBusy(false);
    }
  }

  function openCreateUser(linkCurrent = false) {
    if (!isAdmin) return;
    const form = emptyForm();
    if (linkCurrent) {
      form.prenom = currentUser.prenom;
      form.nom = currentUser.nom;
      form.username = currentUser.username;
      form.email = currentUser.email;
      if (ALL_ROLES.some((role) => role === currentUser.role)) form.role = currentUser.role as BackendUserRole;
      form.keycloakId = currentUser.keycloakId ?? '';
    }
    setEditingUser(null);
    setUserForm(form);
    setFormError(null);
    setFormOpen(true);
  }

  async function saveUser(event: React.FormEvent) {
    event.preventDefault();
    if (!isAdmin || saving) return;
    const { prenom, nom, username, email } = userForm;
    if (![prenom, nom, username].every((value) => value.trim()) || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setFormError('Renseignez le prénom, le nom, le nom d’utilisateur et une adresse email valide.');
      return;
    }
    const optional = (value: string) => value.trim() || null;
    const body: UserRequest = {
      prenom: prenom.trim(), nom: nom.trim(), username: username.trim(), email: email.trim(),
      role: userForm.role, statut: STATUS_VALUES[userForm.statut], keycloakId: optional(userForm.keycloakId),
      profil: userForm.hasProfile ? {
        telephone: optional(userForm.telephone), departement: optional(userForm.departement),
        numeroEtudiant: userForm.role === 'ETUDIANT' ? optional(userForm.numeroEtudiant) : null,
        niveau: userForm.role === 'ETUDIANT' ? optional(userForm.niveau) : null,
      } : null,
    };
    setSaving(true);
    setFormError(null);
    try {
      const saved = toUserView(editingUser ? await updateUser(editingUser.id, body) : await createUser(body));
      setDirectoryUsers((previous) => editingUser
        ? previous.map((user) => user.id === saved.id ? saved : user)
        : [saved, ...previous]);
      if (detailUser?.id === saved.id) setDetailUser(saved);
      setFormOpen(false);
      showToast('success', editingUser ? 'L’utilisateur Campus Fix a été modifié.' : 'L’utilisateur Campus Fix a été créé.');
      await syncAfterMutation();
    } catch (error) {
      setFormError(messageOf(error));
    } finally {
      setSaving(false);
    }
  }

  async function removeUser() {
    if (!isAdmin || !deleteTarget || deleting) return;
    setDeleting(true);
    setDeleteError(null);
    try {
      await deleteUser(deleteTarget.id);
      setDirectoryUsers((previous) => previous.filter((user) => user.id !== deleteTarget.id));
      if (detailUser?.id === deleteTarget.id) setDetailUser(null);
      setDeleteTarget(null);
      showToast('success', 'L’utilisateur Campus Fix a été supprimé.');
      await syncAfterMutation();
    } catch (error) {
      setDeleteError(messageOf(error));
    } finally {
      setDeleting(false);
    }
  }

  async function manageAccount() {
    setAccountBusy(true);
    try { await openAccount(); }
    catch (error) { showToast('error', messageOf(error)); }
    finally { setAccountBusy(false); }
  }

  function resetFilters() {
    setSearch(''); setRoleFilter(''); setStatusFilter(''); setPage(1);
  }

  function actions(user: User) {
    return (
      <div className="flex items-center justify-end gap-1.5">
        <button type="button" disabled={readBusy} onClick={() => void showUser(user.id)} title="Consulter" aria-label={'Consulter ' + user.username} className="p-2 rounded-lg text-slate-500 hover:text-blue-700 hover:bg-blue-50 dark:hover:bg-blue-950/60 disabled:opacity-40">
          <Eye className="w-4 h-4" />
        </button>
        <button type="button" disabled={readBusy} onClick={() => void showUser(user.id, true)} title="Modifier" aria-label={'Modifier ' + user.username} className="p-2 rounded-lg text-slate-500 hover:text-slate-900 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40">
          <Pencil className="w-4 h-4" />
        </button>
        <button type="button" disabled={deleting} onClick={() => { setDeleteTarget(user); setDeleteError(null); }} title="Supprimer" aria-label={'Supprimer ' + user.username} className="p-2 rounded-lg text-slate-500 hover:text-rose-700 hover:bg-rose-50 dark:hover:bg-rose-950/60 disabled:opacity-40">
          <Trash2 className="w-4 h-4" />
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <TabBar tabs={isAdmin ? [{ id: 'profile', label: 'Mon profil' }, { id: 'directory', label: 'Utilisateurs', count: directoryUsers.length }] : [{ id: 'profile', label: 'Mon profil' }]} activeTab={currentTab} onChange={setActiveTab} />

      {currentTab === 'profile' && (
        <div className={panelCls + ' p-6 sm:p-8 space-y-6'}>
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-slate-200 dark:border-slate-800">
            <div className="flex items-center gap-4 min-w-0">
              <div className="w-14 h-14 rounded-xl bg-blue-700 text-white font-display text-lg font-bold flex items-center justify-center shrink-0">
                {(currentUser.prenom.slice(0, 1) + currentUser.nom.slice(0, 1)).toUpperCase() || 'CF'}
              </div>
              <div className="min-w-0">
                <h2 className="font-display text-xl font-bold text-slate-900 dark:text-slate-100 break-words">{[currentUser.prenom, currentUser.nom].filter(Boolean).join(' ') || currentUser.username || 'Compte connecté'}</h2>
                {currentUser.username && <p className="mt-1 text-sm text-slate-500 dark:text-slate-400 break-words">@{currentUser.username}</p>}
              </div>
            </div>
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={() => void refreshProfile()} disabled={profileLoading || refreshing} className={secondaryCls}>
                <RefreshCw className={'w-4 h-4' + (profileLoading || refreshing ? ' animate-spin' : '')} />Actualiser
              </button>
              {isAdmin && hasLinkedProfile && <button type="button" disabled={readBusy} onClick={() => void showUser(currentUser.id, true)} className={primaryCls}><Pencil className="w-4 h-4" />Modifier</button>}
            </div>
          </div>

          {profileLoading ? <p role="status" className="text-sm text-slate-500">Chargement du compte Campus Fix…</p> : (
            <>
              {profileError && <div role="alert" className={errorCls}>{profileError}</div>}
              {hasLinkedProfile ? <Details user={currentUser} linkage={isAdmin} /> : (
                <div className="space-y-4">
                  <p className="text-sm text-slate-600 dark:text-slate-300">Aucun compte Campus Fix lié n’est disponible pour cette session. Les informations affichées proviennent de votre identité Keycloak.</p>
                  {currentUser.email && <p className="text-sm text-slate-700 dark:text-slate-300">{currentUser.email}</p>}
                  {isAdmin ? (
                    <div className="space-y-3">
                      {currentUser.keycloakId && <p className="text-xs break-all text-slate-500">Identifiant de la session : {currentUser.keycloakId}</p>}
                      <button type="button" onClick={() => openCreateUser(true)} className={primaryCls}><Plus className="w-4 h-4" />Créer et lier mon compte Campus Fix</button>
                      <p className="text-xs text-slate-500">Pour lier un compte existant, modifiez son identifiant Keycloak dans l’annuaire.</p>
                    </div>
                  ) : <p className="text-sm text-slate-500">Un administrateur peut créer ou lier votre compte Campus Fix.</p>}
                </div>
              )}
            </>
          )}

          <div className="pt-5 border-t border-slate-200 dark:border-slate-800 space-y-3">
            {!isAdmin && <p className="text-sm text-slate-500 dark:text-slate-400">Votre profil Campus Fix est en lecture seule. Contactez un administrateur pour le modifier.</p>}
            <button type="button" disabled={accountBusy} onClick={() => void manageAccount()} className={secondaryCls}><ExternalLink className="w-4 h-4" />Gérer mon accès Keycloak</button>
            <p className="text-xs text-slate-500 dark:text-slate-400">Les identifiants de connexion et le mot de passe se gèrent dans Keycloak.</p>
          </div>
        </div>
      )}

      {canLookup && (
        <form onSubmit={(event) => { event.preventDefault(); void showUser(lookupId); }} className={panelCls + ' p-4 space-y-3'}>
          <div className="flex flex-col sm:flex-row sm:items-end gap-3">
            <div className="flex-1"><Field label="Consulter un utilisateur par son identifiant Campus Fix"><input type="text" inputMode="numeric" pattern="[1-9][0-9]*" required value={lookupId} onChange={(event) => { setLookupId(event.target.value); setLookupError(null); }} placeholder="Identifiant numérique" className={inputCls} /></Field></div>
            <button type="submit" disabled={readBusy} className={secondaryCls}><Search className="w-4 h-4" />{readBusy ? 'Chargement…' : 'Consulter'}</button>
          </div>
          {lookupError && <p role="alert" className="text-sm text-rose-700 dark:text-rose-300">{lookupError}</p>}
        </form>
      )}

      {currentTab === 'directory' && isAdmin && (
        <div className="space-y-4">
          <div className={panelCls + ' p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3'}>
            <div className="flex flex-wrap items-center gap-3 flex-1">
              <SearchInput value={search} onChange={(value) => { setSearch(value); setPage(1); }} placeholder="Rechercher par nom, email ou identifiant…" />
              <SelectFilter label="Tous les rôles" value={roleFilter} onChange={(value) => { setRoleFilter(value); setPage(1); }} options={ALL_ROLES.map((role) => ({ value: role, label: ROLE_LABELS[role] ?? role }))} />
              <SelectFilter label="Tous les statuts" value={statusFilter} onChange={(value) => { setStatusFilter(value); setPage(1); }} options={ALL_STATUSES.map((status) => ({ value: status, label: status }))} />
            </div>
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={() => void loadDirectory()} disabled={directoryLoading} className={secondaryCls} aria-label="Actualiser l’annuaire"><RefreshCw className={'w-4 h-4' + (directoryLoading ? ' animate-spin' : '')} /></button>
              <button type="button" onClick={() => openCreateUser()} className={primaryCls}><Plus className="w-4 h-4" />Ajouter un utilisateur</button>
            </div>
          </div>
          {directoryError && <div role="alert" className={errorCls}>{directoryError}</div>}
          {directoryLoading && <p role="status" className="text-sm text-slate-500">Chargement des utilisateurs…</p>}
          {!directoryLoading && !directoryError && filteredUsers.length === 0 && <EmptyState title="Aucun utilisateur trouvé" description={directoryUsers.length ? 'Modifiez les critères de recherche pour afficher les utilisateurs.' : 'Aucun utilisateur Campus Fix n’a été enregistré.'} actionLabel={directoryUsers.length ? 'Réinitialiser les filtres' : 'Ajouter un utilisateur'} onAction={directoryUsers.length ? resetFilters : () => openCreateUser()} />}
          {filteredUsers.length > 0 && (
            <div className={panelCls + ' overflow-hidden'}>
              <div className="hidden md:block overflow-x-auto">
                <table className="w-full text-left border-collapse text-sm">
                  <thead><tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 text-xs font-semibold text-slate-600 dark:text-slate-300">
                    {['Identifiant / Nom complet', 'Nom d’utilisateur', 'Email', 'Rôle', 'Statut', 'Actions'].map((label) => <th key={label} className="py-3 px-4">{label}</th>)}
                  </tr></thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {paginatedUsers.map((user) => <tr key={user.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50">
                      <td className="py-3 px-4 font-medium text-slate-900 dark:text-slate-100"><span className="block text-xs text-slate-500">#{user.id}</span>{user.prenom} {user.nom}</td>
                      <td className="py-3 px-4 font-mono text-xs text-slate-600 dark:text-slate-300">@{user.username}</td>
                      <td className="py-3 px-4 text-slate-600 dark:text-slate-300">{user.email}</td>
                      <td className="py-3 px-4 text-slate-700 dark:text-slate-300">{ROLE_LABELS[user.role] ?? user.role}</td>
                      <td className="py-3 px-4"><StatusBadge label={user.statut} /></td>
                      <td className="py-3 px-4">{actions(user)}</td>
                    </tr>)}
                  </tbody>
                </table>
              </div>
              <div className="md:hidden divide-y divide-slate-200 dark:divide-slate-800">
                {paginatedUsers.map((user) => <div key={user.id} className="p-4 space-y-3">
                  <div className="flex justify-between gap-3"><div><p className="font-medium text-slate-900 dark:text-slate-100">{user.prenom} {user.nom}</p><p className="text-xs text-slate-500">#{user.id} · @{user.username}</p></div><StatusBadge label={user.statut} /></div>
                  <p className="text-xs text-slate-600 dark:text-slate-300 break-words">{user.email} · {ROLE_LABELS[user.role] ?? user.role}</p>{actions(user)}
                </div>)}
              </div>
              <div className="p-4"><Pagination currentPage={currentPage} totalItems={filteredUsers.length} pageSize={pageSize} onPageChange={setPage} /></div>
            </div>
          )}
          <p className="text-xs text-slate-500 dark:text-slate-400">L’annuaire gère les comptes et rôles métier Campus Fix. Les accès et rôles du jeton Keycloak se gèrent séparément.</p>
        </div>
      )}

      <Modal open={!!detailUser} onClose={() => setDetailUser(null)} title="Fiche utilisateur" maxWidth="max-w-3xl">
        {detailUser && <div className="space-y-6"><h4 className="font-display text-lg font-semibold">{detailUser.prenom} {detailUser.nom}</h4><Details user={detailUser} linkage={isAdmin} /></div>}
      </Modal>

      <Modal open={formOpen && isAdmin} onClose={() => { if (!saving) setFormOpen(false); }} title={editingUser ? 'Modifier l’utilisateur' : 'Ajouter un utilisateur'} maxWidth="max-w-2xl">
        <form onSubmit={(event) => void saveUser(event)} className="space-y-4">
          <p className="text-sm text-slate-500">Cette fiche concerne Campus Fix. Elle ne crée ni ne modifie un accès Keycloak.</p>
          {formError && <div role="alert" className={errorCls}>{formError}</div>}
          <fieldset disabled={saving} className="space-y-4 disabled:opacity-60">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Prénom" required><input required maxLength={100} value={userForm.prenom} onChange={(event) => setUserForm({ ...userForm, prenom: event.target.value })} className={inputCls} /></Field>
              <Field label="Nom" required><input required maxLength={100} value={userForm.nom} onChange={(event) => setUserForm({ ...userForm, nom: event.target.value })} className={inputCls} /></Field>
              <Field label="Nom d’utilisateur Campus Fix" required><input required maxLength={100} value={userForm.username} onChange={(event) => setUserForm({ ...userForm, username: event.target.value })} className={inputCls} /></Field>
              <Field label="Email" required><input type="email" required maxLength={254} value={userForm.email} onChange={(event) => setUserForm({ ...userForm, email: event.target.value })} className={inputCls} /></Field>
              <Field label="Rôle Campus Fix" required><select value={userForm.role} onChange={(event) => { const role = event.target.value as BackendUserRole; setUserForm({ ...userForm, role, numeroEtudiant: role === 'ETUDIANT' ? userForm.numeroEtudiant : '', niveau: role === 'ETUDIANT' ? userForm.niveau : '' }); }} className={inputCls}>{ALL_ROLES.map((role) => <option key={role} value={role}>{ROLE_LABELS[role] ?? role}</option>)}</select></Field>
              <Field label="Statut Campus Fix" required><select value={userForm.statut} onChange={(event) => setUserForm({ ...userForm, statut: event.target.value as UserStatus })} className={inputCls}>{ALL_STATUSES.map((status) => <option key={status}>{status}</option>)}</select></Field>
            </div>
            <div className="space-y-2">
              <Field label="Identifiant Keycloak lié (facultatif)"><input maxLength={255} value={userForm.keycloakId} onChange={(event) => setUserForm({ ...userForm, keycloakId: event.target.value })} className={inputCls} /></Field>
              <p className="text-xs text-slate-500">Doit correspondre à l’identifiant du compte Keycloak pour que son propriétaire retrouve sa fiche Campus Fix.</p>
              {currentUser.keycloakId && <button type="button" onClick={() => setUserForm({ ...userForm, keycloakId: currentUser.keycloakId ?? '' })} className="text-xs font-medium text-blue-700 dark:text-blue-400 underline">Utiliser l’identifiant de ma session</button>}
            </div>
            <div className="pt-4 border-t border-slate-200 dark:border-slate-800 space-y-4">
              <label className="flex gap-2 items-center text-sm font-medium"><input type="checkbox" checked={userForm.hasProfile} onChange={(event) => setUserForm({ ...userForm, hasProfile: event.target.checked })} />Profil complémentaire</label>
              {!userForm.hasProfile && <p className="text-xs text-slate-500">{editingUser?.profil ? 'Enregistrer sans profil complémentaire supprimera les coordonnées et informations de ce profil.' : 'Les coordonnées et informations étudiantes sont facultatives.'}</p>}
              {userForm.hasProfile && <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Field label="Téléphone"><input type="tel" maxLength={30} value={userForm.telephone} onChange={(event) => setUserForm({ ...userForm, telephone: event.target.value })} className={inputCls} /></Field>
                <Field label="Département"><input maxLength={100} value={userForm.departement} onChange={(event) => setUserForm({ ...userForm, departement: event.target.value })} className={inputCls} /></Field>
                {userForm.role === 'ETUDIANT' && <><Field label="Numéro étudiant"><input maxLength={100} value={userForm.numeroEtudiant} onChange={(event) => setUserForm({ ...userForm, numeroEtudiant: event.target.value })} className={inputCls} /></Field><Field label="Niveau"><input maxLength={50} value={userForm.niveau} onChange={(event) => setUserForm({ ...userForm, niveau: event.target.value })} className={inputCls} /></Field></>}
              </div>}
            </div>
          </fieldset>
          <div className="pt-2 flex justify-end gap-3"><button type="button" disabled={saving} onClick={() => setFormOpen(false)} className={secondaryCls}>Annuler</button><button type="submit" disabled={saving} className={primaryCls}>{saving ? 'Enregistrement…' : editingUser ? 'Enregistrer' : 'Créer l’utilisateur'}</button></div>
        </form>
      </Modal>

      <Modal open={!!deleteTarget && isAdmin} onClose={() => { if (!deleting) setDeleteTarget(null); }} title="Supprimer l’utilisateur" maxWidth="max-w-md">
        <div className="space-y-4">
          <p className="text-sm text-slate-600 dark:text-slate-300">Supprimer le compte Campus Fix de {deleteTarget?.prenom} {deleteTarget?.nom} (#{deleteTarget?.id}) ? L’accès Keycloak restera géré séparément.</p>
          {deleteTarget?.id === currentUser.id && <p className="text-sm text-amber-700 dark:text-amber-300">Il s’agit de votre propre fiche Campus Fix. Vous devrez la lier à nouveau pour la retrouver.</p>}
          {deleteError && <div role="alert" className={errorCls}>{deleteError}</div>}
          <div className="flex justify-end gap-3"><button type="button" disabled={deleting} onClick={() => setDeleteTarget(null)} className={secondaryCls}>Annuler</button><button type="button" disabled={deleting} onClick={() => void removeUser()} className="px-4 py-2 text-sm font-medium text-white bg-rose-600 rounded-lg hover:bg-rose-700 disabled:opacity-50">{deleting ? 'Suppression…' : 'Supprimer'}</button></div>
        </div>
      </Modal>
    </div>
  );
}