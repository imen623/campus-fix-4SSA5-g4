import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertCircle, Ban, CalendarDays, DoorOpen, Pencil, Plus, RefreshCw, Send, Trash2, Users } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  EvenementForm,
  EvenementResponse,
  ParticipationResponse,
  STATUT_EVENEMENT_LABELS,
  StatutEvenement,
  eventApi,
  eventErrorMessage,
  toEvenementRequest,
} from '../../lib/eventApi';
import {
  ConfirmModal, EmptyState, Field, Modal, SearchInput, SelectFilter, StatusBadge, TabBar, inputCls,
} from '../ui/CommonUI';

const STATUSES = Object.keys(STATUT_EVENEMENT_LABELS) as StatutEvenement[];

const panelCls = 'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl';
const secondaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium border border-slate-200 dark:border-slate-700 rounded-lg bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';
const primaryBtnCls =
  'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer';

const formatDate = (value: string) => {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
};
const isEditable = (event: EvenementResponse) => event.statut === 'BROUILLON' || event.statut === 'PUBLIE';

type PendingAction = { kind: 'cancel' | 'delete'; event: EvenementResponse };

function ErrorAlert({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div role="alert" className="flex items-start gap-2.5 rounded-xl border border-rose-200 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/50 px-4 py-3 text-sm text-rose-800 dark:text-rose-200">
      <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" />
      <span className="flex-1">{message}</span>
      {onRetry && <button type="button" onClick={onRetry} className="text-xs font-medium underline shrink-0 cursor-pointer">Réessayer</button>}
    </div>
  );
}

export function EventsModule() {
  const { profile, users, hasRole, showToast, requestedTab, setRequestedTab } = useCampus();
  const isManager = hasRole('RESPONSABLE_EVENEMENT', 'ADMIN');
  const canRegister = hasRole('ETUDIANT', 'ADMIN');
  const userId = profile ? Number(profile.id) : null;

  const [activeTab, setActiveTab] = useState('catalog');
  const [events, setEvents] = useState<EvenementResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [registrations, setRegistrations] = useState<ParticipationResponse[]>([]);
  const [registrationsError, setRegistrationsError] = useState('');
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [detail, setDetail] = useState<EvenementResponse | null>(null);
  const [participants, setParticipants] = useState<ParticipationResponse[] | null>(null);
  const [participantsError, setParticipantsError] = useState('');

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<EvenementResponse | null>(null);
  const [form, setForm] = useState<EvenementForm>({
    titre: '', description: '', dateDebut: '', dateFin: '', salleId: '', organisateurId: '', capaciteMax: '',
  });
  const [formError, setFormError] = useState('');
  const [pending, setPending] = useState<PendingAction | null>(null);

  const loadEvents = useCallback(async (signal?: AbortSignal) => {
    setLoading(true);
    try {
      const list = await eventApi.list(signal);
      if (signal?.aborted) return;
      setEvents([...list].sort((left, right) => left.dateDebut.localeCompare(right.dateDebut)));
      setError('');
    } catch (reason) {
      if (!signal?.aborted) setError(eventErrorMessage(reason));
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, []);

  const loadRegistrations = useCallback(async (signal?: AbortSignal) => {
    if (userId === null) return;
    try {
      const list = await eventApi.listByUser(userId, signal);
      if (signal?.aborted) return;
      setRegistrations(list);
      setRegistrationsError('');
    } catch (reason) {
      if (!signal?.aborted) setRegistrationsError(eventErrorMessage(reason));
    }
  }, [userId]);

  useEffect(() => {
    const controller = new AbortController();
    void loadEvents(controller.signal);
    return () => controller.abort();
  }, [loadEvents]);

  useEffect(() => {
    const controller = new AbortController();
    void loadRegistrations(controller.signal);
    return () => controller.abort();
  }, [loadRegistrations]);

  useEffect(() => {
    if (!requestedTab) return;
    if (['catalog', 'registrations', ...(isManager ? ['manage'] : [])].includes(requestedTab)) setActiveTab(requestedTab);
    setRequestedTab(null);
  }, [requestedTab, isManager, setRequestedTab]);

  const detailId = detail?.id;
  useEffect(() => {
    if (detailId === undefined) return;
    const controller = new AbortController();
    setParticipants(null);
    setParticipantsError('');
    eventApi.listParticipants(detailId, controller.signal)
      .then((list) => { if (!controller.signal.aborted) setParticipants(list.filter((item) => item.statut === 'INSCRIT')); })
      .catch((reason) => { if (!controller.signal.aborted) setParticipantsError(eventErrorMessage(reason)); });
    return () => controller.abort();
  }, [detailId]);

  const activeRegistrations = useMemo(() => registrations.filter((item) => item.statut === 'INSCRIT'), [registrations]);
  const isRegistered = (eventId: number) => activeRegistrations.some((item) => item.evenementId === eventId);

  const query = search.trim().toLowerCase();
  const visibleEvents = events.filter((event) =>
    (activeTab === 'manage' ? !statusFilter || event.statut === statusFilter : event.statut === 'PUBLIE')
    && (!query || `${event.titre} ${event.description ?? ''}`.toLowerCase().includes(query)));

  const userName = (id: number) => {
    const found = [profile, ...users].find((user) => user && Number(user.id) === id);
    return (found && `${found.prenom} ${found.nom}`.trim()) || `Utilisateur #${id}`;
  };

  /** Exécute une action, affiche son résultat, puis recharge les données du service. */
  async function run(action: () => Promise<unknown>, success: string) {
    if (busy) return;
    setBusy(true);
    try {
      await action();
      showToast('success', success);
    } catch (reason) {
      showToast('error', eventErrorMessage(reason));
    } finally {
      await Promise.all([loadEvents(), loadRegistrations()]);
      setBusy(false);
    }
  }

  function toggleRegistration(eventId: number) {
    if (userId === null) return;
    void (isRegistered(eventId)
      ? run(() => eventApi.unregister(eventId, userId), 'Votre inscription a été annulée.')
      : run(() => eventApi.register(eventId, userId), 'Votre inscription est enregistrée.'));
  }

  function openForm(event: EvenementResponse | null) {
    setEditing(event);
    setFormError('');
    setForm({
      titre: event?.titre ?? '',
      description: event?.description ?? '',
      dateDebut: event?.dateDebut.slice(0, 16) ?? '',
      dateFin: event?.dateFin.slice(0, 16) ?? '',
      salleId: event?.salleId ? String(event.salleId) : '',
      organisateurId: String(event?.organisateurId ?? userId ?? ''),
      capaciteMax: String(event?.capaciteMax ?? 30),
    });
    setFormOpen(true);
  }

  async function saveEvent(submit: React.FormEvent) {
    submit.preventDefault();
    if (busy) return;
    setBusy(true);
    setFormError('');
    try {
      const body = toEvenementRequest(form);
      if (editing) await eventApi.update(editing.id, body);
      else await eventApi.create(body);
      setFormOpen(false);
      showToast('success', editing ? 'Événement modifié.' : 'Événement créé en brouillon. Publiez-le pour ouvrir les inscriptions.');
      await loadEvents();
    } catch (reason) {
      setFormError(eventErrorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  function confirmPending() {
    if (!pending) return;
    const { kind, event } = pending;
    void (kind === 'cancel'
      ? run(() => eventApi.cancel(event.id), 'Événement annulé.')
      : run(() => eventApi.remove(event.id), 'Événement supprimé.'));
  }

  const setField = (field: keyof EvenementForm) =>
    (change: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
      const { value } = change.target;
      setForm((previous) => ({ ...previous, [field]: value }));
    };

  const registrationButton = (eventId: number) => canRegister && (
    <button
      type="button"
      disabled={busy || userId === null || !!registrationsError}
      onClick={() => toggleRegistration(eventId)}
      className={isRegistered(eventId) ? secondaryBtnCls : primaryBtnCls}
    >
      {isRegistered(eventId) ? 'Se désinscrire' : 'S’inscrire'}
    </button>
  );

  const facts = (event: EvenementResponse) => (
    <ul className="space-y-1.5 text-sm text-slate-600 dark:text-slate-400">
      <li className="flex items-start gap-2"><CalendarDays className="w-4 h-4 mt-0.5 shrink-0" /><span>{formatDate(event.dateDebut)} → {formatDate(event.dateFin)}</span></li>
      <li className="flex items-start gap-2"><DoorOpen className="w-4 h-4 mt-0.5 shrink-0" /><span>{event.salleId ? `Salle #${event.salleId}` : 'Sans salle'}</span></li>
      <li className="flex items-start gap-2"><Users className="w-4 h-4 mt-0.5 shrink-0" /><span>{event.capaciteMax} places au maximum</span></li>
    </ul>
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-xl font-bold text-slate-900 dark:text-slate-100">Événements du campus</h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">Consultez les événements publiés et gérez les inscriptions.</p>
        </div>
        <div className="flex gap-2">
          <button type="button" disabled={loading || busy} onClick={() => { void loadEvents(); void loadRegistrations(); }} className={secondaryBtnCls}>
            <RefreshCw className={'w-4 h-4' + (loading ? ' animate-spin' : '')} />Actualiser
          </button>
          {isManager && <button type="button" onClick={() => openForm(null)} className={primaryBtnCls}><Plus className="w-4 h-4" />Nouvel événement</button>}
        </div>
      </div>

      <TabBar
        activeTab={activeTab}
        onChange={setActiveTab}
        tabs={[
          { id: 'catalog', label: 'Événements', count: events.filter((event) => event.statut === 'PUBLIE').length },
          { id: 'registrations', label: 'Mes inscriptions', count: activeRegistrations.length },
          ...(isManager ? [{ id: 'manage', label: 'Gestion', count: events.length }] : []),
        ]}
      />

      {error && <ErrorAlert message={error} onRetry={() => void loadEvents()} />}
      {canRegister && userId === null && (
        <p className="text-sm text-amber-800 dark:text-amber-300">Votre compte Campus Fix doit être lié à votre session pour vous inscrire.</p>
      )}
      {registrationsError && <ErrorAlert message={registrationsError} onRetry={() => void loadRegistrations()} />}

      {activeTab === 'registrations' ? (
        activeRegistrations.length === 0 ? (
          !registrationsError && <EmptyState title="Aucune inscription" description="Les événements auxquels vous êtes inscrit apparaîtront ici." actionLabel="Voir les événements" onAction={() => setActiveTab('catalog')} />
        ) : (
          <div className={panelCls + ' divide-y divide-slate-100 dark:divide-slate-800'}>
            {activeRegistrations.map((item) => {
              const event = events.find((candidate) => candidate.id === item.evenementId);
              return (
                <div key={item.id} className="p-4 flex flex-wrap items-center justify-between gap-4">
                  <div>
                    <p className="text-sm font-medium text-slate-900 dark:text-slate-100">{event?.titre ?? `Événement #${item.evenementId}`}</p>
                    <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{event ? formatDate(event.dateDebut) + ' · ' : ''}Inscrit le {formatDate(item.dateParticipation)}</p>
                  </div>
                  <div className="flex items-center gap-3">
                    {event && <StatusBadge label={STATUT_EVENEMENT_LABELS[event.statut]} />}
                    {registrationButton(item.evenementId)}
                  </div>
                </div>
              );
            })}
          </div>
        )
      ) : (
        <>
          <div className="flex flex-wrap gap-3">
            <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un événement…" />
            {activeTab === 'manage' && (
              <SelectFilter label="Tous les statuts" value={statusFilter} onChange={setStatusFilter} options={STATUSES.map((value) => ({ value, label: STATUT_EVENEMENT_LABELS[value] }))} />
            )}
          </div>

          {loading && events.length === 0 ? (
            <p role="status" className="text-sm text-slate-500 dark:text-slate-400">Chargement des événements…</p>
          ) : visibleEvents.length === 0 ? (
            !error && <EmptyState title="Aucun événement" description="Aucun événement ne correspond à cette liste." />
          ) : activeTab === 'manage' ? (
            <div className={panelCls + ' divide-y divide-slate-100 dark:divide-slate-800'}>
              {visibleEvents.map((event) => (
                <div key={event.id} className="p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <button type="button" onClick={() => setDetail(event)} className="text-sm font-medium text-left text-slate-900 dark:text-slate-100 hover:text-blue-700 dark:hover:text-blue-400 cursor-pointer">{event.titre}</button>
                      <StatusBadge label={STATUT_EVENEMENT_LABELS[event.statut]} />
                    </div>
                    <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">{formatDate(event.dateDebut)} · {event.salleId ? `Salle #${event.salleId}` : 'Sans salle'} · {event.capaciteMax} places</p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {event.statut === 'BROUILLON' && <button type="button" disabled={busy} onClick={() => void run(() => eventApi.publish(event.id), 'Événement publié.')} className={secondaryBtnCls}><Send className="w-4 h-4" />Publier</button>}
                    {isEditable(event) && <button type="button" disabled={busy} onClick={() => openForm(event)} className={secondaryBtnCls}><Pencil className="w-4 h-4" />Modifier</button>}
                    {isEditable(event) && <button type="button" disabled={busy} onClick={() => setPending({ kind: 'cancel', event })} className={secondaryBtnCls}><Ban className="w-4 h-4" />Annuler</button>}
                    <button type="button" disabled={busy} onClick={() => setPending({ kind: 'delete', event })} aria-label={`Supprimer ${event.titre}`} className={secondaryBtnCls + ' text-rose-700 dark:text-rose-400'}><Trash2 className="w-4 h-4" />Supprimer</button>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
              {visibleEvents.map((event) => (
                <article key={event.id} className={panelCls + ' p-5 flex flex-col gap-4'}>
                  <div className="flex-1 space-y-3">
                    <h3 className="font-display text-base font-semibold text-slate-900 dark:text-slate-100">{event.titre}</h3>
                    {event.description && <p className="text-sm text-slate-600 dark:text-slate-400 line-clamp-3">{event.description}</p>}
                    {facts(event)}
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <button type="button" onClick={() => setDetail(event)} className={secondaryBtnCls}>Détails</button>
                    {registrationButton(event.id)}
                  </div>
                </article>
              ))}
            </div>
          )}
        </>
      )}

      <Modal open={!!detail} onClose={() => setDetail(null)} title={detail?.titre ?? ''} subtitle={detail ? STATUT_EVENEMENT_LABELS[detail.statut] : undefined}>
        {detail && (
          <div className="space-y-5">
            {detail.description && <p className="text-sm text-slate-700 dark:text-slate-300 whitespace-pre-line">{detail.description}</p>}
            {facts(detail)}
            <p className="text-sm text-slate-600 dark:text-slate-400">Organisateur : {userName(detail.organisateurId)}</p>
            {participantsError ? <ErrorAlert message={participantsError} /> : (
              <div>
                <p className="text-sm font-medium">{participants ? `${participants.length} inscrit(s) sur ${detail.capaciteMax} places` : 'Chargement des inscriptions…'}</p>
                {isManager && !!participants?.length && (
                  <ul className="mt-2 divide-y divide-slate-100 dark:divide-slate-800 text-sm">
                    {participants.map((item) => (
                      <li key={item.id} className="py-2 flex justify-between gap-4"><span>{userName(item.utilisateurId)}</span><span className="text-slate-500 dark:text-slate-400">{formatDate(item.dateParticipation)}</span></li>
                    ))}
                  </ul>
                )}
              </div>
            )}
          </div>
        )}
      </Modal>

      <Modal open={formOpen} onClose={() => setFormOpen(false)} title={editing ? 'Modifier l’événement' : 'Nouvel événement'}>
        <form onSubmit={(submit) => void saveEvent(submit)} noValidate className="space-y-4">
          {formError && <ErrorAlert message={formError} />}
          <Field label="Titre" required><input className={inputCls} value={form.titre} onChange={setField('titre')} /></Field>
          <Field label="Description"><textarea className={inputCls} rows={3} value={form.description} onChange={setField('description')} /></Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Début" required><input type="datetime-local" className={inputCls} value={form.dateDebut} onChange={setField('dateDebut')} /></Field>
            <Field label="Fin" required><input type="datetime-local" className={inputCls} value={form.dateFin} onChange={setField('dateFin')} /></Field>
            <Field label="Numéro de la salle (facultatif)"><input inputMode="numeric" className={inputCls} value={form.salleId} onChange={setField('salleId')} /></Field>
            <Field label="Capacité maximale" required><input inputMode="numeric" className={inputCls} value={form.capaciteMax} onChange={setField('capaciteMax')} /></Field>
            <Field label="Numéro de l’organisateur" required><input inputMode="numeric" className={inputCls} value={form.organisateurId} onChange={setField('organisateurId')} /></Field>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {editing ? 'Si la salle ou les dates changent, la réservation de la salle est remplacée.' : 'Si une salle est indiquée, elle est réservée à la création.'}
          </p>
          <div className="flex justify-end gap-3 pt-2">
            <button type="button" onClick={() => setFormOpen(false)} className={secondaryBtnCls}>Fermer</button>
            <button type="submit" disabled={busy} className={primaryBtnCls}>{busy ? 'Enregistrement…' : 'Enregistrer'}</button>
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={!!pending}
        onClose={() => setPending(null)}
        onConfirm={confirmPending}
        danger
        title={pending?.kind === 'cancel' ? 'Annuler l’événement' : 'Supprimer l’événement'}
        message={pending?.kind === 'cancel'
          ? `« ${pending.event.titre} » sera annulé et sa salle libérée. Il ne pourra plus être modifié ni publié.`
          : `« ${pending?.event.titre ?? ''} » sera supprimé définitivement et sa salle libérée.`}
        confirmLabel={pending?.kind === 'cancel' ? 'Annuler l’événement' : 'Supprimer'}
      />
    </div>
  );
}
