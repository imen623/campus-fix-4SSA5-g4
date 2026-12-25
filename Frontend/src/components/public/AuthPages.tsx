import { useState } from 'react';
import { ArrowLeft, ExternalLink, Loader2, ShieldCheck } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { ThemeToggleButton } from '../ui/CommonUI';

function AuthPage({ registration = false }: { registration?: boolean }) {
  const { setPublicPage, login, register, authError } = useCampus();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const registrationEnabled = import.meta.env.VITE_ENABLE_REGISTRATION === 'true';
  const proceed = async () => {
    setPending(true); setError(null);
    try { await (registration && registrationEnabled ? register() : login()); }
    catch { setError('La connexion à Keycloak a échoué. Vérifiez que le serveur est démarré et que le client frontend est importé.'); setPending(false); }
  };
  return <div className="min-h-screen bg-slate-50 dark:bg-slate-950 px-4 py-12 flex items-center justify-center">
    <div className="w-full max-w-xl">
      <div className="flex items-center justify-between mb-6">
        <button type="button" onClick={() => setPublicPage('landing')} className="flex items-center gap-2 text-sm text-slate-600 dark:text-slate-300 cursor-pointer">
          <ArrowLeft size={16} /> Retour à l’accueil
        </button>
        <ThemeToggleButton compact />
      </div>
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-8 shadow-sm">
        <ShieldCheck className="text-blue-700 mb-5" size={36} />
        <h1 className="text-2xl font-display font-bold text-slate-900 dark:text-white">
          {registration ? 'Votre compte Campus Fix' : 'Connexion à Campus Fix'}
        </h1>
        <p className="mt-3 text-sm leading-6 text-slate-600 dark:text-slate-300">
          {registration
            ? 'Votre identité est gérée par Keycloak. Le profil métier User est ensuite rattaché à ce compte par un administrateur.'
            : 'Connectez-vous avec votre compte institutionnel. Vos rôles et vos autorisations sont attribués par votre administrateur.'}
        </p>
        {registration && !registrationEnabled && <p className="mt-4 rounded-lg bg-blue-50 dark:bg-blue-950 p-3 text-sm text-blue-800 dark:text-blue-200">
          La création des comptes est gérée par l’administration. Si vous possédez déjà un compte, connectez-vous.
        </p>}
        {(error || authError) && <p role="alert" className="mt-4 rounded-lg bg-rose-50 dark:bg-rose-950 p-3 text-sm text-rose-800 dark:text-rose-200">{error || authError}</p>}
        <button type="button" disabled={pending} onClick={() => void proceed()}
          className="mt-6 flex w-full justify-center items-center gap-2 rounded-lg bg-blue-700 px-4 py-3 font-semibold text-white disabled:opacity-60 cursor-pointer">
          {pending ? <Loader2 className="animate-spin" size={18} /> : <ExternalLink size={18} />}
          {registration && registrationEnabled ? 'Créer mon compte dans Keycloak' : 'Se connecter avec Keycloak'}
        </button>
        {!registration && <button type="button" onClick={() => setPublicPage('register')} className="mt-4 w-full text-sm text-blue-700 dark:text-blue-300 cursor-pointer">
          Informations sur la création d’un compte
        </button>}
      </div>
    </div>
  </div>;
}

export function LoginPage() { return <AuthPage />; }
export function RegisterPage() { return <AuthPage registration />; }
