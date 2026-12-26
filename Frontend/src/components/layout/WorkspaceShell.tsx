import React, { useEffect, useState } from 'react';
import {
  CalendarDays, ChevronDown, ClipboardCheck, DoorOpen, ExternalLink, GraduationCap,
  LayoutDashboard, Leaf, LogOut, Menu, PackageSearch, User as UserIcon, Users, Wrench, X,
} from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { ROLE_LABELS } from '../../data/campusData';
import type { ModuleKey } from '../../types/campus';
import { ThemeToggleButton } from '../ui/CommonUI';

export function WorkspaceShell({ children }: { children: React.ReactNode }) {
  const {
    currentUser, roles, hasRole, allowedModules, activeModule, setActiveModule,
    setRequestedTab, setFocusedRecordId, logout, openAccount, showToast,
  } = useCampus();
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const [accountBusy, setAccountBusy] = useState(false);

  useEffect(() => {
    function closeOnEscape(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setMobileSidebarOpen(false);
        setUserMenuOpen(false);
      }
    }
    window.addEventListener('keydown', closeOnEscape);
    return () => window.removeEventListener('keydown', closeOnEscape);
  }, []);

  const isAdmin = hasRole('ADMIN');
  const navItems: { key: ModuleKey; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
    { key: 'dashboard', label: 'Tableau de bord', icon: LayoutDashboard },
    { key: 'users', label: isAdmin ? 'Utilisateurs' : 'Mon profil', icon: isAdmin ? Users : UserIcon },
    { key: 'maintenance', label: 'Maintenance', icon: Wrench },
    { key: 'interventions', label: 'Interventions', icon: ClipboardCheck },
    { key: 'resources', label: 'Salles et équipements', icon: DoorOpen },
    { key: 'events', label: 'Événements et clubs', icon: CalendarDays },
    { key: 'trainings', label: 'Formations', icon: GraduationCap },
    { key: 'lostfound', label: 'Objets perdus et trouvés', icon: PackageSearch },
    { key: 'green-campus', label: 'Green Campus', icon: Leaf },
  ];
  const visibleNav = navItems.filter((item) => allowedModules.includes(item.key)
    && (item.key !== 'green-campus' || hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE'))
    && (item.key !== 'interventions' || hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE', 'TECHNICIEN')));
  const currentPageTitle = visibleNav.find((item) => item.key === activeModule)?.label || 'Tableau de bord';
  const name = [currentUser.prenom, currentUser.nom].filter(Boolean).join(' ') || currentUser.username || 'Compte connecté';
  const initials = (currentUser.prenom.slice(0, 1) + currentUser.nom.slice(0, 1)).toUpperCase() || 'CF';
  const roleLabels = roles.map((role) => ROLE_LABELS[role] ?? role);
  const sessionRoles = roleLabels.join(' · ') || 'Aucun rôle métier attribué';

  function handleSelectNav(key: ModuleKey, tab: string | null = null) {
    if (!allowedModules.includes(key)) return;
    setActiveModule(key);
    setRequestedTab(tab);
    setFocusedRecordId(null);
    setMobileSidebarOpen(false);
    setUserMenuOpen(false);
  }

  async function handleAccountAction(action: 'account' | 'logout') {
    if (accountBusy) return;
    setAccountBusy(true);
    setUserMenuOpen(false);
    try {
      if (action === 'logout') await logout();
      else await openAccount();
    } catch (error) {
      showToast('error', error instanceof Error ? error.message : 'Impossible d’ouvrir la gestion de la session.');
    } finally {
      setAccountBusy(false);
    }
  }

  function navigation() {
    return visibleNav.map((item) => {
      const Icon = item.icon;
      const isActive = activeModule === item.key;
      const isGreen = item.key === 'green-campus';
      let colors = 'text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-slate-900 dark:hover:text-slate-100';
      if (isGreen) {
        colors = isActive
          ? 'bg-emerald-100/90 dark:bg-emerald-950/80 text-emerald-800 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800/70'
          : 'text-emerald-700 dark:text-emerald-400 hover:bg-emerald-50 dark:hover:bg-emerald-950/40';
      } else if (isActive) {
        colors = 'bg-blue-50 dark:bg-blue-950/70 text-blue-700 dark:text-blue-300';
      }
      return (
        <button key={item.key} type="button" onClick={() => handleSelectNav(item.key)} aria-current={isActive ? 'page' : undefined} className={'w-full flex items-center gap-3 px-3 py-2.5 text-sm font-medium rounded-lg transition-colors text-left cursor-pointer ' + colors}>
          <Icon className="w-4 h-4 shrink-0" /><span className="truncate">{item.label}</span>
        </button>
      );
    });
  }

  function sessionRoleBadges() {
    return (
      <div className="p-4 border-t border-slate-200 dark:border-slate-800">
        <p className="text-xs font-medium text-slate-500 dark:text-slate-400 mb-2">Rôles de la session Keycloak</p>
        <div className="flex flex-wrap gap-1.5">
          {roleLabels.length ? roleLabels.map((label) => (
            <span key={label} className="text-xs px-2 py-1 rounded-md bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300">{label}</span>
          )) : <p className="text-xs text-slate-500">Aucun rôle métier attribué</p>}
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100 flex">
      <aside className="hidden lg:flex lg:flex-col lg:w-64 lg:fixed lg:inset-y-0 bg-white dark:bg-slate-900 border-r border-slate-200 dark:border-slate-800 z-30">
        <div className="h-16 px-6 flex items-center border-b border-slate-200 dark:border-slate-800 shrink-0">
          <span className="font-display text-lg font-bold tracking-tight whitespace-nowrap">Campus Fix</span>
        </div>
        <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto" aria-label="Navigation principale">{navigation()}</nav>
        {sessionRoleBadges()}
      </aside>

      {mobileSidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <button type="button" className="fixed inset-0 bg-slate-950/60" aria-label="Fermer la navigation" onClick={() => setMobileSidebarOpen(false)} />
          <aside className="relative w-72 max-w-[85vw] bg-white dark:bg-slate-900 h-full border-r border-slate-200 dark:border-slate-800 flex flex-col z-10">
            <div className="h-16 px-5 flex items-center justify-between border-b border-slate-200 dark:border-slate-800 shrink-0">
              <span className="font-display text-lg font-bold">Campus Fix</span>
              <button type="button" onClick={() => setMobileSidebarOpen(false)} aria-label="Fermer le menu" className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"><X className="w-5 h-5" /></button>
            </div>
            <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto" aria-label="Navigation mobile">{navigation()}</nav>
            {sessionRoleBadges()}
          </aside>
        </div>
      )}

      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 h-16 bg-white dark:bg-slate-900 border-b border-slate-200 dark:border-slate-800 px-4 sm:px-6 lg:px-8 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button type="button" onClick={() => setMobileSidebarOpen(true)} aria-label="Ouvrir la navigation" aria-expanded={mobileSidebarOpen} className="lg:hidden p-2 -ml-2 rounded-lg text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"><Menu className="w-5 h-5" /></button>
            <h1 className="font-display text-lg sm:text-xl font-semibold truncate">{currentPageTitle}</h1>
          </div>
          <div className="flex items-center gap-3 shrink-0">
            <ThemeToggleButton compact />
            <div className="relative">
              <button type="button" onClick={() => setUserMenuOpen((previous) => !previous)} aria-label="Ouvrir le menu du compte" aria-expanded={userMenuOpen} className="flex items-center gap-3 py-1.5 px-2 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors">
                <div className="hidden sm:block text-right max-w-56">
                  <div className="text-sm font-medium leading-tight truncate" title={name}>{name}</div>
                  <div className="text-xs text-slate-500 dark:text-slate-400 leading-tight truncate mt-1" title={sessionRoles}>{sessionRoles}</div>
                </div>
                <div className="w-9 h-9 rounded-lg bg-blue-700 text-white font-display text-xs font-semibold flex items-center justify-center shrink-0">{initials}</div>
                <ChevronDown className="w-4 h-4 text-slate-400" />
              </button>
              {userMenuOpen && (
                <>
                  <button type="button" className="fixed inset-0 z-10 cursor-default" aria-label="Fermer le menu du compte" onClick={() => setUserMenuOpen(false)} />
                  <div className="absolute right-0 mt-2 w-64 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl shadow-lg py-1.5 z-20">
                    <div className="px-4 py-2.5 border-b border-slate-100 dark:border-slate-800 sm:hidden"><p className="text-sm font-medium break-words">{name}</p><p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{sessionRoles}</p></div>
                    <button type="button" onClick={() => handleSelectNav('users', 'profile')} className="w-full px-4 py-2 text-left text-sm text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 flex items-center gap-2.5"><UserIcon className="w-4 h-4 text-slate-400" /><span>Mon profil Campus Fix</span></button>
                    <button type="button" disabled={accountBusy} onClick={() => void handleAccountAction('account')} className="w-full px-4 py-2 text-left text-sm text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 flex items-center gap-2.5 disabled:opacity-50"><ExternalLink className="w-4 h-4 text-slate-400" /><span>Mon accès Keycloak</span></button>
                    <button type="button" disabled={accountBusy} onClick={() => void handleAccountAction('logout')} className="w-full px-4 py-2 text-left text-sm text-rose-700 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/50 flex items-center gap-2.5 disabled:opacity-50"><LogOut className="w-4 h-4" /><span>Déconnexion</span></button>
                  </div>
                </>
              )}
            </div>
          </div>
        </header>
        <main className="flex-1 px-4 sm:px-6 lg:px-8 py-6 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  );
}