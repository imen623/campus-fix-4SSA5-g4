import { Database, Lock, ShieldCheck } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import { HERO_CAMPUS_IMAGE } from '../../data/campusData';
import { ResponsiveImage, ThemeToggleButton } from '../ui/CommonUI';

export function LandingPage() {
  const { setPublicPage } = useCampus();
  const registrationEnabled = import.meta.env.VITE_ENABLE_REGISTRATION === 'true';

  return (
    <div className="min-h-screen bg-white dark:bg-slate-950 text-slate-900 dark:text-slate-100 flex flex-col">
      {/* Header simplifié : portail privé sans liens métiers publics */}
      <header className="sticky top-0 z-40 bg-white/95 dark:bg-slate-950/95 backdrop-blur-sm border-b border-slate-200 dark:border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <span className="font-display text-lg font-bold tracking-tight text-slate-900 dark:text-slate-100 whitespace-nowrap shrink-0">
            Campus Fix
          </span>

          <div className="flex items-center gap-3 shrink-0">
            <ThemeToggleButton compact />
            <button
              type="button"
              onClick={() => setPublicPage('login')}
              className="px-3 py-2 text-sm font-medium text-slate-700 dark:text-slate-200 hover:text-slate-900 dark:hover:text-white whitespace-nowrap shrink-0 cursor-pointer"
            >
              Connexion
            </button>
            {registrationEnabled && <button
              type="button"
              onClick={() => setPublicPage('register')}
              className="px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              Inscription
            </button>}
          </div>
        </div>
      </header>

      <main className="flex-1 flex flex-col">
        {/* Portail d'accès privé */}
        <section className="flex-1 border-b border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900/40 flex items-center">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 lg:py-20 w-full">
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-stretch">
              <div className="lg:col-span-6 flex flex-col justify-center">
                <div className="inline-flex items-center gap-2 text-sm font-medium text-blue-700 dark:text-blue-400 mb-3">
                  <Lock className="w-4 h-4 shrink-0" />
                  <span>Portail interne réservé aux membres du campus</span>
                </div>

                <h1
                  className="font-display font-bold tracking-tight text-slate-900 dark:text-slate-50 leading-[1.12]"
                  style={{ fontSize: 'clamp(2.1rem, 3.8vw, 3.25rem)', textWrap: 'balance' }}
                >
                  Espace numérique de votre communauté universitaire.
                </h1>

                <p className="mt-5 text-base sm:text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-xl">
                  Campus Fix est l’application interne dédiée aux étudiants et aux personnels de l’université. Authentifiez-vous avec votre compte institutionnel pour accéder aux services adaptés à votre rôle.
                </p>

                <div className="mt-8 flex flex-wrap items-center gap-3">
                  <button
                    type="button"
                    onClick={() => setPublicPage('login')}
                    className="px-5 py-3 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Se connecter à mon espace
                  </button>
                  {registrationEnabled && <button
                    type="button"
                    onClick={() => setPublicPage('register')}
                    className="px-5 py-3 text-sm font-medium text-slate-700 dark:text-slate-200 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Créer un compte
                  </button>}
                </div>
              </div>

              <div className="lg:col-span-6">
                <div className="h-72 sm:h-96 lg:h-full min-h-[340px] rounded-xl overflow-hidden border border-slate-200 dark:border-slate-800 bg-slate-200 dark:bg-slate-800">
                  <ResponsiveImage
                    src={HERO_CAMPUS_IMAGE}
                    alt="Campus universitaire"
                    className="w-full h-full object-cover"
                    fallbackTitle="Campus universitaire"
                  />
                </div>
              </div>
            </div>
          </div>
        </section>

        <section className="py-12 bg-white dark:bg-slate-950">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 grid grid-cols-1 md:grid-cols-3 gap-6 text-sm">
            {[
              { Icon: Lock, title: 'Connexion sécurisée', description: 'Utilisez votre compte Keycloak pour accéder à votre espace.' },
              { Icon: Database, title: 'Données de vos services', description: 'Consultez les informations enregistrées dans Campus Fix.' },
              { Icon: ShieldCheck, title: 'Accès selon votre rôle', description: 'Les fonctionnalités disponibles correspondent aux droits de votre compte.' },
            ].map(({ Icon, title, description }) => (
              <div key={title} className="flex items-start gap-3">
                <Icon className="w-4 h-4 text-blue-700 dark:text-blue-400 shrink-0 mt-1" />
                <div><p className="font-medium">{title}</p><p className="mt-1 text-slate-500 dark:text-slate-400">{description}</p></div>
              </div>
            ))}
          </div>
        </section>
      </main>

      <footer className="bg-white dark:bg-slate-950 border-t border-slate-200 dark:border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 flex flex-col sm:flex-row items-center justify-between gap-4 text-sm text-slate-500 dark:text-slate-400">
          <div className="flex items-center gap-3">
            <span className="font-display font-semibold text-slate-900 dark:text-slate-100">
              Campus Fix
            </span>
            <span aria-hidden="true">·</span>
            <span>Accès réservé à la communauté universitaire</span>
          </div>
          <div className="flex items-center gap-6">
            <button
              type="button"
              onClick={() => setPublicPage('login')}
              className="hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
            >
              Connexion
            </button>
            {registrationEnabled && <button
              type="button"
              onClick={() => setPublicPage('register')}
              className="hover:text-slate-900 dark:hover:text-slate-100 cursor-pointer"
            >
              Inscription
            </button>}
          </div>
        </div>
      </footer>
    </div>
  );
}
