import { RefreshCw } from 'lucide-react';
import { CampusProvider, useCampus } from './context/CampusContext';
import { WorkspaceShell } from './components/layout/WorkspaceShell';
import { DashboardView } from './components/modules/DashboardView';
import { EventsModule } from './components/modules/EventsModule';
import { GreenCampusModule } from './components/modules/GreenCampusModule';
import { InterventionsModule } from './components/modules/InterventionsModule';
import { LostFoundModule } from './components/modules/LostFoundModule';
import { ResourcesModule } from './components/modules/ResourcesModule';
import { TrainingsModule } from './components/modules/TrainingsModule';
import { UsersModule } from './components/modules/UsersModule';
import { MaintenanceModule } from './components/modules/MaintenanceModule';
import { LoginPage, RegisterPage } from './components/public/AuthPages';
import { LandingPage } from './components/public/LandingPage';
import { EmptyState, ThemeToggleButton, ToastBanner } from './components/ui/CommonUI';
import type { ModuleKey } from './types/campus';

const PENDING_MODULES: Partial<Record<ModuleKey, string>> = {
    resources: 'Salles et équipements',
    events: 'Événements et clubs',
    trainings: 'Formations',
    lostfound: 'Objets perdus et trouvés',
    maintenance: 'Maintenance',
};

function CampusRouter() {
    const {
        authLoading, authError, isAuthenticated, publicPage, activeModule, allowedModules,
        hasRole, profile, profileLoading, profileError, authSubject, navigateToModule, toast, clearToast,
    } = useCampus();

    function renderWorkspaceContent() {
        if (!allowedModules.includes(activeModule)) {
            return <EmptyState title="Accès indisponible" description="Les rôles de votre session ne donnent pas accès à ce module." actionLabel="Tableau de bord" onAction={() => navigateToModule('dashboard')} />;
        }
        switch (activeModule) {
            case 'dashboard':
                return <DashboardView />;
            case 'users':
                return <UsersModule />;
            case 'maintenance':
                return <MaintenanceModule />;
            case 'interventions':
                return hasRole('TECHNICIEN', 'RESPONSABLE_MAINTENANCE', 'ADMIN') ? <InterventionsModule /> : <DashboardView />;
            case 'resources':
                return <ResourcesModule />;
            case 'events':
                return <EventsModule />;
            case 'lostfound':
                return <LostFoundModule />;
            case 'trainings':
                return <TrainingsModule />;
            case 'green-campus':
                return hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE') ? <GreenCampusModule /> : <DashboardView />;
            default:
                return (
                    <EmptyState
                        title="Service à raccorder"
                        description={(PENDING_MODULES[activeModule] || 'Ce module') + ' sera disponible après son raccordement au service correspondant.'}
                        actionLabel="Tableau de bord"
                        onAction={() => navigateToModule('dashboard')}
                    />
                );
        }
    }

    if (authLoading) {
        return (
            <div className="min-h-screen bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100 flex flex-col">
                <header className="flex justify-between items-center p-6"><span className="font-display text-xl font-bold">Campus Fix</span><ThemeToggleButton compact /></header>
                <main className="flex-1 flex flex-col items-center justify-center gap-4 px-6 text-center" role="status">
                    <RefreshCw className="w-8 h-8 text-blue-700 dark:text-blue-400 animate-spin" />
                    <h1 className="font-display text-xl font-semibold">Ouverture de votre session</h1>
                    <p className="text-sm text-slate-500 dark:text-slate-400">Vérification de la connexion Keycloak…</p>
                </main>
            </div>
        );
    }

    const authenticationError = authError && (
        <div role="alert" className="border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/50 text-rose-800 dark:text-rose-200 rounded-xl px-5 py-4 text-sm">
            <p className="font-semibold">La session Keycloak n’a pas pu être chargée.</p>
            <p className="mt-1">{authError}</p>
            <button type="button" onClick={() => window.location.reload()} className="mt-3 font-medium underline">Réessayer</button>
        </div>
    );

    return (
        <>
            {!isAuthenticated ? (
                <>
                    {authenticationError && <div className="px-4 sm:px-6 py-4 bg-slate-50 dark:bg-slate-950">{authenticationError}</div>}
                    {publicPage === 'login' ? <LoginPage /> : publicPage === 'register' ? <RegisterPage /> : <LandingPage />}
                </>
            ) : (
                <WorkspaceShell>
                    <div className="space-y-6">
                        {authenticationError}
                        {profileLoading ? (
                            <div role="status" className="px-4 py-3 rounded-xl border border-blue-200 dark:border-blue-800 bg-blue-50 dark:bg-blue-950/40 text-sm text-blue-800 dark:text-blue-200">Chargement de votre compte Campus Fix…</div>
                        ) : !profile && (
                            <div className="rounded-xl border border-amber-200 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/40 p-4 space-y-2 text-sm text-amber-900 dark:text-amber-200" role="status">
                                <p className="font-semibold">Votre compte Campus Fix n’est pas disponible pour cette session.</p>
                                {profileError && <p>{profileError}</p>}
                                <p>Pour lier votre compte, le champ User.keycloakId doit correspondre à l’identifiant de votre session Keycloak.</p>
                                {authSubject && <p className="text-xs break-all">Identifiant de session : <code>{authSubject}</code></p>}
                                <button type="button" onClick={() => navigateToModule('users', 'profile')} className="font-medium underline">{hasRole('ADMIN') ? 'Ouvrir la gestion de la liaison du compte' : 'Consulter mon profil'}</button>
                            </div>
                        )}
                        {renderWorkspaceContent()}
                    </div>
                </WorkspaceShell>
            )}
            <ToastBanner toast={toast} onClose={clearToast} />
        </>
    );
}

export default function App() {
    return <CampusProvider><CampusRouter /></CampusProvider>;
}