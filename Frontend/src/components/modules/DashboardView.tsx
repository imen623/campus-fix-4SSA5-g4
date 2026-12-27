import { useState } from 'react';
import { ArrowRight, ClipboardCheck, Leaf, RefreshCw, UserRound, Users } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { ROLE_LABELS } from '../../data/campusData';
import type { ModuleKey } from '../../types/campus';
import { EmptyState, StatusBadge } from '../ui/CommonUI';

interface Metric {
  label: string;
  value: number;
  available: boolean;
  module: ModuleKey;
}

export function DashboardView() {
  const {
    currentUser, profile, roles, hasRole, users, interventions, dataLoading, dataErrors,
    refreshData, navigateToModule, showToast,
  } = useCampus();
  const [refreshing, setRefreshing] = useState(false);
  const isAdmin = hasRole('ADMIN');
  const canInterventions = hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE', 'TECHNICIEN');
  const technicianOnly = hasRole('TECHNICIEN') && !hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE');
  const canGreen = hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE');
  const interventionError = dataErrors.interventions;
  const usersError = dataErrors.users;
  const busy = dataLoading || refreshing;
  const visibleInterventions = technicianOnly
    ? profile ? interventions.filter((item) => item.technicienId === profile.id) : []
    : interventions;
  const interventionCountsAvailable = !busy && !interventionError && (!technicianOnly || !!profile);
  const prefix = technicianOnly ? 'Mes interventions' : 'Interventions';
  const metrics: Metric[] = [];

  if (isAdmin) {
    metrics.push(
      { label: 'Utilisateurs Campus Fix', value: users.length, available: !busy && !usersError, module: 'users' },
      { label: 'Utilisateurs actifs', value: users.filter((user) => user.statut === 'Actif').length, available: !busy && !usersError, module: 'users' },
    );
  }
  if (canInterventions) {
    metrics.push(
      { label: prefix + ' planifiées', value: visibleInterventions.filter((item) => item.statut === 'Planifiée').length, available: interventionCountsAvailable, module: 'interventions' },
      { label: prefix + ' en cours', value: visibleInterventions.filter((item) => item.statut === 'En cours').length, available: interventionCountsAvailable, module: 'interventions' },
      { label: prefix + ' terminées', value: visibleInterventions.filter((item) => item.statut === 'Terminée').length, available: interventionCountsAvailable, module: 'interventions' },
    );
  }

  const recentInterventions = [...visibleInterventions]
    .sort((left, right) => right.datePlanifiee.localeCompare(left.datePlanifiee))
    .slice(0, 5);
  const identityName = [currentUser.prenom, currentUser.nom].filter(Boolean).join(' ') || currentUser.username;
  const errors = Object.entries(dataErrors).filter(([, message]) => !!message);

  async function refresh() {
    if (busy) return;
    setRefreshing(true);
    try { await refreshData(); }
    catch (error) { showToast('error', error instanceof Error ? error.message : 'Impossible d’actualiser les données.'); }
    finally { setRefreshing(false); }
  }

  return (
    <div className="space-y-6">
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="flex flex-wrap gap-2">
            {roles.length ? roles.map((role) => <span key={role} className="text-xs font-medium text-blue-700 dark:text-blue-400">{ROLE_LABELS[role] ?? role}</span>) : <span className="text-xs text-slate-500">Aucun rôle métier attribué</span>}
          </div>
          <h2 className="mt-1 font-display text-xl sm:text-2xl font-bold text-slate-900 dark:text-slate-100">{identityName ? 'Bonjour, ' + identityName : 'Bienvenue dans Campus Fix'}</h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">Retrouvez les données disponibles pour votre compte et les rôles de votre session.</p>
        </div>
        <button type="button" onClick={() => void refresh()} disabled={busy} className="inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed shrink-0">
          <RefreshCw className={'w-4 h-4' + (busy ? ' animate-spin' : '')} />{busy ? 'Actualisation…' : 'Actualiser les données'}
        </button>
      </div>

      {busy && <p role="status" className="text-sm text-slate-500 dark:text-slate-400">Chargement des données des services…</p>}
      {errors.length > 0 && (
        <div role="alert" className="p-4 rounded-xl border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/40 text-rose-800 dark:text-rose-200 space-y-2">
          <p className="text-sm font-semibold">Certaines données n’ont pas pu être chargées.</p>
          <ul className="list-disc pl-5 text-sm space-y-1">{errors.map(([service, message]) => <li key={service}>{message}</li>)}</ul>
          <button type="button" disabled={busy} onClick={() => void refresh()} className="text-sm font-medium underline disabled:opacity-50">Réessayer</button>
        </div>
      )}

      {metrics.length > 0 && (
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
          {metrics.map((metric) => <button key={metric.label} type="button" onClick={() => navigateToModule(metric.module, metric.module === 'users' ? 'users' : 'list')} className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 text-left hover:border-blue-300 dark:hover:border-blue-700 transition-colors">
            <span className="block text-sm text-slate-600 dark:text-slate-400">{metric.label}</span>
            <span className="block mt-2 font-mono text-2xl font-semibold text-slate-900 dark:text-slate-100 tabular-nums">{metric.available ? metric.value : '—'}</span>
            <span className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-blue-700 dark:text-blue-400">{metric.available ? 'Ouvrir le module' : busy ? 'Chargement…' : 'Données indisponibles'}<ArrowRight className="w-3.5 h-3.5" /></span>
          </button>)}
        </div>
      )}

      {technicianOnly && !profile && !busy && <p className="text-sm text-amber-800 dark:text-amber-300">Votre compte Campus Fix doit être lié à votre session pour identifier vos interventions personnelles.</p>}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {canInterventions && (
          <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6">
            <div className="flex items-center justify-between gap-4 pb-4 border-b border-slate-200 dark:border-slate-800">
              <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">{technicianOnly ? 'Mes dernières interventions' : 'Dernières interventions'}</h3>
              <button type="button" onClick={() => navigateToModule('interventions', 'list')} className="text-xs font-medium text-blue-700 dark:text-blue-400 hover:underline">Tout voir</button>
            </div>
            {busy ? <p className="py-5 text-sm text-slate-500">Chargement des interventions…</p> : interventionError ? <p className="py-5 text-sm text-rose-700 dark:text-rose-300">{interventionError}</p> : technicianOnly && !profile ? <p className="py-5 text-sm text-slate-500">Liez votre compte dans la rubrique Mon profil pour afficher cette liste.</p> : recentInterventions.length === 0 ? <p className="py-5 text-sm text-slate-500">Aucune intervention enregistrée dans ce périmètre.</p> : (
              <div className="divide-y divide-slate-100 dark:divide-slate-800">
                {recentInterventions.map((item) => <div key={item.id} className="py-4 flex items-center justify-between gap-4">
                  <div className="min-w-0">
                    <p className="text-xs text-slate-500 dark:text-slate-400"><span className="font-mono">#{item.id}</span> · {item.datePlanifiee.replace('T', ' ').slice(0, 16)}</p>
                    <button type="button" onClick={() => navigateToModule('interventions', 'list', item.id)} className="mt-1 text-sm font-medium text-slate-900 dark:text-slate-100 hover:text-blue-700 dark:hover:text-blue-400 truncate block text-left max-w-full">{item.description}</button>
                  </div>
                  <StatusBadge label={item.statut} />
                </div>)}
              </div>
            )}
          </section>
        )}

        <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-6 space-y-4">
          <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">Accès rapides</h3>
          <button type="button" onClick={() => navigateToModule('users', 'profile')} className="w-full flex items-center justify-between gap-4 p-4 border border-slate-200 dark:border-slate-800 rounded-lg text-left hover:bg-slate-50 dark:hover:bg-slate-800">
            <span className="flex items-center gap-3 min-w-0"><UserRound className="w-5 h-5 text-blue-700 dark:text-blue-400 shrink-0" /><span className="text-sm font-medium">Mon profil Campus Fix</span></span><ArrowRight className="w-4 h-4 shrink-0 text-slate-400" />
          </button>
          {isAdmin && <button type="button" onClick={() => navigateToModule('users', 'users')} className="w-full flex items-center justify-between gap-4 p-4 border border-slate-200 dark:border-slate-800 rounded-lg text-left hover:bg-slate-50 dark:hover:bg-slate-800"><span className="flex items-center gap-3"><Users className="w-5 h-5 text-blue-700 dark:text-blue-400" /><span className="text-sm font-medium">Gérer les utilisateurs</span></span><ArrowRight className="w-4 h-4 text-slate-400" /></button>}
          {canInterventions && <button type="button" onClick={() => navigateToModule('interventions', 'planning')} className="w-full flex items-center justify-between gap-4 p-4 border border-slate-200 dark:border-slate-800 rounded-lg text-left hover:bg-slate-50 dark:hover:bg-slate-800"><span className="flex items-center gap-3"><ClipboardCheck className="w-5 h-5 text-blue-700 dark:text-blue-400" /><span className="text-sm font-medium">Planning des interventions</span></span><ArrowRight className="w-4 h-4 text-slate-400" /></button>}
          {canGreen && <button type="button" onClick={() => navigateToModule('green-campus')} className="w-full flex items-center justify-between gap-4 p-4 border border-emerald-200 dark:border-emerald-800 rounded-lg text-left hover:bg-emerald-50 dark:hover:bg-emerald-950/40"><span className="flex items-center gap-3"><Leaf className="w-5 h-5 text-emerald-700 dark:text-emerald-400" /><span className="text-sm font-medium">Bilans et alertes Green Campus</span></span><ArrowRight className="w-4 h-4 text-slate-400" /></button>}
          {!canInterventions && !isAdmin && <p className="text-sm text-slate-500 dark:text-slate-400">Les informations de votre compte sont accessibles dans Mon profil.</p>}
        </section>
      </div>

      {!roles.length && <EmptyState title="Aucun rôle métier attribué" description="Votre session donne accès à votre profil. Un administrateur Keycloak peut vous attribuer les rôles nécessaires aux autres services." />}
    </div>
  );
}