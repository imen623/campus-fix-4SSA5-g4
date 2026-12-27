import React, { useEffect, useRef, useState } from 'react';
import { ArrowLeft, Calendar as CalendarIcon, Eye, Pencil, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  ApiCode, ApiElementInspection, ApiInspection, ApiIntervention, ApiRapport,
  InspectionResult, InterventionBodies, InterventionEntity, InterventionResource,
  InterventionResources, InterventionStatus, MesRappels, TechnicianInfo, interventionApi,
} from '../../lib/interventionApi';
import { EmptyState, Field, Modal, Pagination, SearchInput, SelectFilter, StatusBadge, TabBar, inputCls } from '../ui/CommonUI';

const STATUS: Record<InterventionStatus, string> = { PLANIFIEE: 'Planifiée', EN_COURS: 'En cours', TERMINEE: 'Terminée', ANNULEE: 'Annulée' };
const RESULTS: Record<InspectionResult, string> = { CONFORME: 'Conforme', NON_CONFORME: 'Non conforme', A_VERIFIER: 'À vérifier' };
const TITLES: Record<InterventionResource, string> = {
  interventions: 'Intervention', inspections: 'Inspection', rapports: 'Rapport',
  'elements-inspection': 'Élément inspecté', elements: 'Élément du référentiel', codes: 'Code de contrôle',
};
const RESOURCES: InterventionResource[] = ['interventions', 'inspections', 'rapports', 'elements-inspection', 'elements', 'codes'];
type Lists = { [K in InterventionResource]: InterventionResources[K][] };
const EMPTY: Lists = { interventions: [], inspections: [], rapports: [], 'elements-inspection': [], elements: [], codes: [] };
const panel = 'bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl';
const button = 'inline-flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium border border-slate-200 dark:border-slate-700 rounded-lg bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed';
const primary = 'inline-flex items-center justify-center gap-2 px-4 py-2 text-sm font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 disabled:opacity-50 disabled:cursor-not-allowed';
const iconButton = 'p-1.5 rounded-lg text-slate-500 dark:text-slate-400 hover:text-blue-700 dark:hover:text-blue-400 hover:bg-blue-50 dark:hover:bg-blue-950/60 disabled:opacity-40';
const dateLabel = (value?: string | null) => value ? value.replace('T', ' ') : '—';
const errorText = (error: unknown) => error instanceof Error ? error.message : 'La requête a échoué. Veuillez réessayer.';
const positiveId = (value: string, label: string) => {
  if (!/^\d+$/.test(value) || !Number.isSafeInteger(Number(value)) || Number(value) <= 0) throw new Error(`${label} : indiquez un identifiant entier positif.`);
  return Number(value);
};
const localDateTime = (value: string, label: string, required = true): string | null => {
  if (!value && !required) return null;
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(value) || Number.isNaN(Date.parse(value))) throw new Error(`${label} : indiquez une date et une heure valides.`);
  return value.length === 16 ? `${value}:00` : value;
};
const requiredText = (value: string, label: string, max = 2000) => {
  const text = value.trim();
  if (!text || text.length > max) throw new Error(`${label} : champ obligatoire, ${max} caractères maximum.`);
  return text;
};
const optionalText = (value: string) => {
  if (value.trim().length > 2000) throw new Error('Les remarques sont limitées à 2000 caractères.');
  return value.trim() || null;
};
type FormValues = Record<string, string>;
type Editor = { resource: InterventionResource; id?: number; values: FormValues };
type Detail = { resource: InterventionResource; entity: InterventionEntity };
type Filter = { kind: 'technicien' | 'signalement'; id: number } | null;

function initialValues(resource: InterventionResource, currentId: string, inspectionId?: number): FormValues {
  if (resource === 'interventions') return { description: '', signalementId: '', equipementId: '', demandeurId: '', technicienAffecteId: currentId, datePlanifiee: '', dateDebut: '', dateFin: '', statut: 'PLANIFIEE' };
  if (resource === 'inspections') return { interventionId: '', dateInspection: '', description: '', resultat: 'A_VERIFIER' };
  if (resource === 'rapports') return { interventionId: '', dateRapport: '', travauxEffectues: '', resultat: '', remarques: '' };
  if (resource === 'elements-inspection') return { inspectionId: inspectionId ? String(inspectionId) : '', elementId: '', codeId: '', valeur: '', conformite: 'true', remarque: '' };
  return resource === 'elements' ? { description: '' } : { valeur: '', description: '' };
}
function entityValues(resource: InterventionResource, entity: InterventionEntity): FormValues {
  const values: FormValues = {};
  for (const [key, value] of Object.entries(entity)) if (value === null || typeof value !== 'object') values[key] = value == null ? '' : key.startsWith('date') && typeof value === 'string' && value.includes('T') ? value.slice(0, 19) : String(value);
  if (resource === 'inspections' || resource === 'rapports') values.interventionId = String((entity as ApiInspection | ApiRapport).intervention.id);
  if (resource === 'elements-inspection') {
    const line = entity as ApiElementInspection;
    values.inspectionId = String(line.inspection.id); values.elementId = String(line.element.id); values.codeId = String(line.code.id);
  }
  return values;
}
function requestBody(resource: InterventionResource, f: FormValues, selfId: string, selfCreate: boolean): InterventionBodies[InterventionResource] {
  if (resource === 'interventions') {
    const start = localDateTime(f.dateDebut, 'Début', false);
    const end = localDateTime(f.dateFin, 'Fin', false);
    const tech = selfCreate ? positiveId(selfId, 'Votre compte utilisateur') : f.technicienAffecteId ? positiveId(f.technicienAffecteId, 'Technicien') : null;
    if (start && end && end < start) throw new Error('La fin doit être postérieure ou égale au début.');
    if (!Object.hasOwn(STATUS, f.statut)) throw new Error('Statut invalide.');
    if (['EN_COURS', 'TERMINEE'].includes(f.statut) && !tech) throw new Error('Ce statut nécessite un technicien affecté.');
    return { description: requiredText(f.description, 'Description'), signalementId: positiveId(f.signalementId, 'Signalement'), equipementId: positiveId(f.equipementId, 'Équipement'), demandeurId: positiveId(f.demandeurId, 'Demandeur'), technicienAffecteId: tech, datePlanifiee: localDateTime(f.datePlanifiee, 'Date planifiée')!, dateDebut: start, dateFin: end, statut: f.statut as InterventionStatus };
  }
  if (resource === 'inspections') {
    if (!Object.hasOwn(RESULTS, f.resultat)) throw new Error('Résultat invalide.');
    return { dateInspection: localDateTime(f.dateInspection, 'Date d’inspection')!, description: requiredText(f.description, 'Description'), resultat: f.resultat as InspectionResult, intervention: { id: positiveId(f.interventionId, 'Intervention') } };
  }
  if (resource === 'rapports') return { dateRapport: localDateTime(f.dateRapport, 'Date du rapport')!, travauxEffectues: requiredText(f.travauxEffectues, 'Travaux effectués'), resultat: requiredText(f.resultat, 'Résultat'), remarques: optionalText(f.remarques), intervention: { id: positiveId(f.interventionId, 'Intervention') } };
  if (resource === 'elements-inspection') return { valeur: requiredText(f.valeur, 'Valeur'), conformite: f.conformite === 'true', remarque: optionalText(f.remarque), inspection: { id: positiveId(f.inspectionId, 'Inspection') }, element: { id: positiveId(f.elementId, 'Élément') }, code: { id: positiveId(f.codeId, 'Code') } };
  if (resource === 'elements') return { description: requiredText(f.description, 'Description') };
  return { valeur: requiredText(f.valeur, 'Valeur du code', 255), description: requiredText(f.description, 'Description') };
}

export function InterventionsModule() {
  const { currentUser, users, hasRole, showToast, refreshData, requestedTab, setRequestedTab, focusedRecordId, setFocusedRecordId } = useCampus();
  const canManage = hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE');
  const isTech = hasRole('TECHNICIEN');
  const canRead = canManage || isTech;
  const selfId = currentUser?.id || '';
  const [activeTab, setActiveTab] = useState('list');
  const [data, setData] = useState<Lists>(EMPTY);
  const [loading, setLoading] = useState<Partial<Record<InterventionResource, boolean>>>({});
  const [errors, setErrors] = useState<Partial<Record<InterventionResource, string>>>({});
  const [revision, setRevision] = useState(0);
  const [detail, setDetail] = useState<Detail | null>(null);
  const [preview, setPreview] = useState<Detail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const detailSequence = useRef(0);
  const [tech, setTech] = useState<TechnicianInfo | null>(null);
  const [techError, setTechError] = useState('');
  const [techLoading, setTechLoading] = useState(false);
  const [editor, setEditor] = useState<Editor | null>(null);
  const [formError, setFormError] = useState('');
  const [operationError, setOperationError] = useState('');
  const [busy, setBusy] = useState(false);
  const [deleting, setDeleting] = useState<{ resource: InterventionResource; id: number } | null>(null);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [filterKind, setFilterKind] = useState<'technicien' | 'signalement'>('technicien');
  const [filterId, setFilterId] = useState('');
  const [filter, setFilter] = useState<Filter>(null);
  const [filteredData, setFilteredData] = useState<ApiIntervention[]>([]);
  const [filterLoading, setFilterLoading] = useState(false);
  const [filterError, setFilterError] = useState('');
  const [page, setPage] = useState(1);
  const [rappels, setRappels] = useState<MesRappels | null>(null);
  const [remindersLoading, setRemindersLoading] = useState(false);
  const [remindersError, setRemindersError] = useState('');
  const [nextStatus, setNextStatus] = useState<InterventionStatus>('PLANIFIEE');

  useEffect(() => {
    if (!canRead) return;
    const controller = new AbortController();
    void Promise.allSettled(RESOURCES.map(async (resource) => {
      setLoading(previous => ({ ...previous, [resource]: true }));
      setErrors(previous => ({ ...previous, [resource]: '' }));
      try {
        const items = await interventionApi.list(resource, controller.signal);
        if (!controller.signal.aborted) setData(previous => ({ ...previous, [resource]: items }));
      } catch (error) {
        if (!controller.signal.aborted) {
          setErrors(previous => ({ ...previous, [resource]: errorText(error) }));
          setData(previous => ({ ...previous, [resource]: [] }));
        }
      } finally { if (!controller.signal.aborted) setLoading(previous => ({ ...previous, [resource]: false })); }
    }));
    return () => controller.abort();
  }, [canRead, revision]);

  useEffect(() => {
    if (!filter || !canRead) return;
    const controller = new AbortController();
    setFilterLoading(true); setFilterError(''); setFilteredData([]);
    const request = filter.kind === 'technicien' ? interventionApi.byTechnician(filter.id, controller.signal) : interventionApi.bySignalement(filter.id, controller.signal);
    void request.then(items => { if (!controller.signal.aborted) setFilteredData(items); }).catch(error => {
      if (!controller.signal.aborted) setFilterError(errorText(error));
    }).finally(() => { if (!controller.signal.aborted) setFilterLoading(false); });
    return () => controller.abort();
  }, [filter, canRead, revision]);

  useEffect(() => {
    if (!isTech) return;
    const controller = new AbortController();
    setRemindersLoading(true); setRemindersError(''); setRappels(null);
    void interventionApi.reminders(controller.signal).then(value => { if (!controller.signal.aborted) setRappels(value); }).catch(error => {
      if (!controller.signal.aborted) setRemindersError(errorText(error));
    }).finally(() => { if (!controller.signal.aborted) setRemindersLoading(false); });
    return () => controller.abort();
  }, [isTech, revision]);

  const selectedIntervention = detail?.resource === 'interventions' ? detail.entity as ApiIntervention : null;
  useEffect(() => {
    if (!selectedIntervention?.technicienAffecteId) { setTech(null); setTechError(''); setTechLoading(false); return; }
    let cancelled = false;
    setTech(null); setTechError(''); setTechLoading(true);
    void interventionApi.technician(selectedIntervention.id).then(value => { if (!cancelled) setTech(value); }).catch(error => {
      if (!cancelled) setTechError(errorText(error));
    }).finally(() => { if (!cancelled) setTechLoading(false); });
    return () => { cancelled = true; };
  }, [selectedIntervention?.id, selectedIntervention?.technicienAffecteId, revision]);

  const openDetail = async (resource: InterventionResource, id: number) => {
    const sequence = ++detailSequence.current;
    if (resource === 'interventions' || resource === 'inspections') setDetail(null);
    else setPreview(null);
    setDetailLoading(true); setOperationError('');
    try {
      const entity = await interventionApi.get(resource, id);
      if (sequence !== detailSequence.current) return;
      if (resource === 'interventions' || resource === 'inspections') setDetail({ resource, entity });
      else setPreview({ resource, entity });
      if (resource === 'interventions') { setActiveTab('list'); setNextStatus((entity as ApiIntervention).statut); }
      if (resource === 'inspections') setActiveTab('inspections');
    } catch (error) { if (sequence === detailSequence.current) setOperationError(errorText(error)); }
    finally { if (sequence === detailSequence.current) setDetailLoading(false); }
  };

  useEffect(() => {
    if (requestedTab) {
      setActiveTab(['list', 'planning', 'inspections', 'rapports', 'referentiels'].includes(requestedTab) ? requestedTab : 'list');
      setRequestedTab(null);
    }
    if (focusedRecordId && canRead) {
      try { void openDetail('interventions', positiveId(focusedRecordId, 'Intervention')); }
      catch (error) { setOperationError(errorText(error)); }
      setFocusedRecordId(null);
    }
  }, [requestedTab, focusedRecordId, canRead, setRequestedTab, setFocusedRecordId]);

  const canEdit = (resource: InterventionResource) => canManage || (isTech && ['inspections', 'rapports', 'elements-inspection'].includes(resource));
  const canCreate = (resource: InterventionResource) => canManage || (isTech && !['elements', 'codes'].includes(resource));
  const create = (resource: InterventionResource, inspectionId?: number, interventionId?: number) => {
    if (!canCreate(resource)) return;
    const values = initialValues(resource, isTech && !canManage ? selfId : '', inspectionId);
    if (interventionId) values.interventionId = String(interventionId);
    setFormError(''); setEditor({ resource, values });
  };
  const edit = async (resource: InterventionResource, id: number) => {
    if (!canEdit(resource)) return;
    setBusy(true); setOperationError('');
    try {
      const entity = await interventionApi.get(resource, id);
      setFormError(''); setEditor({ resource, id, values: entityValues(resource, entity) });
    } catch (error) { setOperationError(errorText(error)); }
    finally { setBusy(false); }
  };
  const refreshVisible = async () => {
    if (busy || detailLoading) return;
    const sequence = ++detailSequence.current;
    const records: { target: 'detail' | 'preview'; record: Detail }[] = [];
    if (detail) records.push({ target: 'detail', record: detail });
    if (preview) records.push({ target: 'preview', record: preview });
    setBusy(true); setDetailLoading(records.length > 0); setOperationError('');
    try {
      const results = await Promise.allSettled(records.map(({ record }) => interventionApi.get(record.resource, record.entity.id)));
      if (sequence !== detailSequence.current) return;
      const failures: string[] = [];
      results.forEach((result, index) => {
        const { target, record } = records[index];
        if (result.status === 'fulfilled') {
          const refreshed = { resource: record.resource, entity: result.value };
          if (target === 'detail') {
            setDetail(refreshed);
            if (record.resource === 'interventions') setNextStatus((result.value as ApiIntervention).statut);
          } else setPreview(refreshed);
        } else {
          if (target === 'detail') setDetail(null);
          else setPreview(null);
          failures.push(`${TITLES[record.resource]} #${record.entity.id} : ${errorText(result.reason)}`);
        }
      });
      setOperationError(failures.join(' '));
      setRevision(value => value + 1);
    } finally {
      if (sequence === detailSequence.current) setDetailLoading(false);
      setBusy(false);
    }
  };
  const afterMutation = async (resource: InterventionResource, entity?: InterventionEntity) => {
    if (entity) {
      const updated = { resource, entity };
      setDetail(previous => previous?.resource === resource && previous.entity.id === entity.id ? updated : previous);
      setPreview(previous => previous?.resource === resource && previous.entity.id === entity.id ? updated : previous);
      if (resource === 'interventions') setNextStatus((entity as ApiIntervention).statut);
    }
    setRevision(value => value + 1);
    try { await refreshData(); }
    catch (error) { setOperationError(`L’opération a été enregistrée. Actualisation des données partagées : ${errorText(error)}`); }
  };
  const save = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!editor || busy) return;
    setBusy(true); setFormError('');
    try {
      const body = requestBody(editor.resource, editor.values, selfId, !editor.id && isTech && !canManage);
      if (editor.resource === 'rapports' && data.rapports.some(report => report.intervention.id === Number(editor.values.interventionId) && report.id !== editor.id)) throw new Error('Cette intervention possède déjà un rapport. Modifiez le rapport existant.');
      const result = editor.id ? await interventionApi.update(editor.resource, editor.id, body) : await interventionApi.create(editor.resource, body);
      setEditor(null); showToast('success', `${TITLES[editor.resource]} enregistré(e).`);
      await afterMutation(editor.resource, result);
    } catch (error) { setFormError(errorText(error)); }
    finally { setBusy(false); }
  };
  const remove = async () => {
    if (!deleting || busy || !canManage) return;
    setBusy(true); setOperationError('');
    try {
      await interventionApi.remove(deleting.resource, deleting.id);
      if (detail?.resource === deleting.resource && detail.entity.id === deleting.id) setDetail(null);
      if (preview?.resource === deleting.resource && preview.entity.id === deleting.id) setPreview(null);
      setDeleting(null); showToast('success', 'Suppression effectuée.'); await afterMutation(deleting.resource);
    } catch (error) { setOperationError(errorText(error)); }
    finally { setBusy(false); }
  };
  const changeStatus = async (takeCharge = false) => {
    if (!selectedIntervention || busy) return;
    setBusy(true); setOperationError('');
    try {
      if (takeCharge && !isTech) return;
      const entity = takeCharge ? await interventionApi.takeCharge(selectedIntervention.id, positiveId(selfId, 'Votre compte utilisateur')) : await interventionApi.status(selectedIntervention.id, nextStatus);
      showToast('success', takeCharge ? 'Intervention prise en charge.' : 'Statut mis à jour.'); await afterMutation('interventions', entity);
    } catch (error) { setOperationError(errorText(error)); }
    finally { setBusy(false); }
  };

  const userLabel = (id: number | null) => {
    if (!id) return 'Non affecté';
    const user = users.find(value => String(value.id) === String(id));
    return user ? `${user.prenom} ${user.nom} (#${id})` : `Utilisateur #${id}`;
  };
  const actionButtons = (resource: InterventionResource, id: number) => (
    <div className="inline-flex items-center gap-1">
      <button type="button" title="Consulter" aria-label={`Consulter ${TITLES[resource]} ${id}`} className={iconButton} onClick={() => void openDetail(resource, id)} disabled={busy}><Eye className="w-4 h-4" /></button>
      {canEdit(resource) && <button type="button" title="Modifier" aria-label={`Modifier ${TITLES[resource]} ${id}`} className={iconButton} onClick={() => void edit(resource, id)} disabled={busy}><Pencil className="w-4 h-4" /></button>}
      {canManage && <button type="button" title="Supprimer" aria-label={`Supprimer ${TITLES[resource]} ${id}`} className={`${iconButton} hover:text-rose-600`} onClick={() => { setOperationError(''); setDeleting({ resource, id }); }} disabled={busy}><Trash2 className="w-4 h-4" /></button>}
    </div>
  );
  const errorBanner = (message: string) => <div role="alert" className="rounded-lg border border-rose-200 dark:border-rose-900 bg-rose-50 dark:bg-rose-950/40 p-3 text-sm text-rose-800 dark:text-rose-200">{message}</div>;
  const resourceState = (resource: InterventionResource) => loading[resource] ? <p role="status" className="text-sm text-slate-500 p-4">Chargement…</p> : errors[resource] ? errorBanner(errors[resource]!) : null;
  const source = filter ? filteredData : data.interventions;
  const filtered = source.filter(item => (!statusFilter || item.statut === statusFilter) && (!search.trim() || `${item.id} ${item.description} ${item.signalementId} ${item.equipementId}`.toLowerCase().includes(search.trim().toLowerCase())));
  const safePage = Math.min(page, Math.max(1, Math.ceil(filtered.length / 6)));
  const closeDetail = () => { ++detailSequence.current; setDetail(null); setDetailLoading(false); };
  const closePreview = () => { ++detailSequence.current; setPreview(null); setDetailLoading(false); };
  const switchTab = (tab: string) => { ++detailSequence.current; setActiveTab(tab); setDetail(null); setPreview(null); setDetailLoading(false); setOperationError(''); };
  if (!canRead) return <EmptyState title="Accès non autorisé" description="Ce module nécessite un rôle technicien, responsable maintenance ou administrateur." />;

  return (
    <div className="space-y-6 text-slate-900 dark:text-slate-100">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <TabBar tabs={[{ id: 'list', label: 'Interventions' }, { id: 'planning', label: 'Planning' }, { id: 'inspections', label: 'Inspections' }, { id: 'rapports', label: 'Rapports' }, { id: 'referentiels', label: 'Référentiels' }]} activeTab={activeTab} onChange={switchTab} />
        <button type="button" className={button} onClick={() => void refreshVisible()} disabled={busy || detailLoading || Object.values(loading).some(Boolean)}><RefreshCw className="w-4 h-4" />Actualiser</button>
      </div>
      {operationError && errorBanner(operationError)}
      {detailLoading && <p role="status" className="text-sm text-slate-500">Chargement de la fiche…</p>}
      {activeTab === 'list' && selectedIntervention && (
        <div className="space-y-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <button type="button" className={button} onClick={closeDetail}><ArrowLeft className="w-4 h-4" />Retour aux interventions</button>
            {canManage && <button type="button" className={button} disabled={busy} onClick={() => void edit('interventions', selectedIntervention.id)}><Pencil className="w-4 h-4" />Modifier l’intervention</button>}
          </div>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <div className="lg:col-span-8 space-y-6">
              <section className={`${panel} p-6`}>
                <div className="flex justify-between gap-3 pb-4 border-b border-slate-200 dark:border-slate-800"><span className="font-mono font-semibold">Intervention #{selectedIntervention.id}</span><StatusBadge label={STATUS[selectedIntervention.statut]} /></div>
                <h2 className="mt-4 font-display text-lg font-bold">Résumé</h2>
                <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 whitespace-pre-wrap">{selectedIntervention.description}</p>
                <dl className="mt-6 grid grid-cols-1 sm:grid-cols-3 gap-4 text-sm">
                  {([['Date planifiée', selectedIntervention.datePlanifiee], ['Date de début', selectedIntervention.dateDebut], ['Date de fin', selectedIntervention.dateFin]] as const).map(([label, value]) => <div key={label}><dt className="text-xs text-slate-500">{label}</dt><dd className="mt-1 tabular-nums">{dateLabel(value)}</dd></div>)}
                </dl>
                <div className="mt-6 pt-4 border-t border-slate-200 dark:border-slate-800 space-y-3">
                  <h3 className="font-semibold text-sm">Mettre à jour le statut</h3>
                  <div className="flex flex-wrap gap-2">
                    <select className={`${inputCls} sm:!w-auto`} aria-label="Nouveau statut" value={nextStatus} onChange={event => setNextStatus(event.target.value as InterventionStatus)}>{Object.entries(STATUS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select>
                    <button type="button" className={primary} disabled={busy || nextStatus === selectedIntervention.statut || (!selectedIntervention.technicienAffecteId && ['EN_COURS', 'TERMINEE'].includes(nextStatus))} onClick={() => void changeStatus()}>Appliquer le statut</button>
                  </div>
                  <p className="text-xs text-slate-500">Le changement de statut conserve les dates saisies. Les statuts En cours et Terminée nécessitent un technicien.</p>
                  {isTech && selectedIntervention.statut === 'PLANIFIEE' && (!selectedIntervention.technicienAffecteId || String(selectedIntervention.technicienAffecteId) === selfId) && <button type="button" className={primary} disabled={busy || !selfId} onClick={() => void changeStatus(true)}>Prendre en charge avec mon compte</button>}
                </div>
              </section>
              <section className={`${panel} p-6 space-y-4`}>
                <div className="flex justify-between gap-3"><h3 className="font-display font-semibold">Inspections associées</h3><button type="button" className={button} disabled={busy} onClick={() => create('inspections', undefined, selectedIntervention.id)}><Plus className="w-4 h-4" />Inspection</button></div>
                {resourceState('inspections') || <div className="divide-y divide-slate-100 dark:divide-slate-800">{data.inspections.filter(item => item.intervention.id === selectedIntervention.id).map(item => <div key={item.id} className="py-3 flex items-center justify-between gap-4"><div><p className="text-xs text-slate-500">{dateLabel(item.dateInspection)}</p><p className="text-sm">{item.description}</p></div><div className="flex items-center gap-2"><StatusBadge label={RESULTS[item.resultat]} /><button type="button" className={button} onClick={() => void openDetail('inspections', item.id)}>Grille →</button></div></div>)}{!data.inspections.some(item => item.intervention.id === selectedIntervention.id) && <p className="text-sm text-slate-500">Aucune inspection rattachée.</p>}</div>}
              </section>
              <section className={`${panel} p-6 space-y-4`}>
                <div className="flex justify-between gap-3"><h3 className="font-display font-semibold">Rapport associé</h3>{!data.rapports.some(item => item.intervention.id === selectedIntervention.id) && !loading.rapports && !errors.rapports && <button type="button" className={button} onClick={() => create('rapports', undefined, selectedIntervention.id)}><Plus className="w-4 h-4" />Rapport</button>}</div>
                {resourceState('rapports') || data.rapports.filter(item => item.intervention.id === selectedIntervention.id).map(item => <div key={item.id} className="space-y-3 text-sm"><p className="text-xs text-slate-500">{dateLabel(item.dateRapport)}</p><p className="whitespace-pre-wrap"><strong>Travaux effectués : </strong>{item.travauxEffectues}</p><p className="whitespace-pre-wrap"><strong>Résultat : </strong>{item.resultat}</p><p className="whitespace-pre-wrap"><strong>Remarques : </strong>{item.remarques || '—'}</p>{actionButtons('rapports', item.id)}</div>)}
                {!loading.rapports && !errors.rapports && !data.rapports.some(item => item.intervention.id === selectedIntervention.id) && <p className="text-sm text-slate-500">Aucun rapport rédigé pour cette intervention.</p>}
              </section>
            </div>
            <aside className="lg:col-span-4 space-y-6">
              <section className={`${panel} p-6 space-y-4 text-sm`}>
                <h3 className="font-display font-semibold">Intervenants et liens</h3>
                <div><p className="text-xs text-slate-500">Signalement externe</p><p>Signalement #{selectedIntervention.signalementId}</p></div>
                <div><p className="text-xs text-slate-500">Équipement externe</p><p>Équipement #{selectedIntervention.equipementId}</p></div>
                <div><p className="text-xs text-slate-500">Demandeur</p><p>{userLabel(selectedIntervention.demandeurId)}</p></div>
                <div><p className="text-xs text-slate-500">Technicien affecté</p><p>{userLabel(selectedIntervention.technicienAffecteId)}</p>{techLoading && <p role="status" className="text-xs text-slate-500">Chargement de la fiche technicien…</p>}{tech && <div className="mt-1"><p>{tech.prenom} {tech.nom}</p><a className="text-blue-700 dark:text-blue-400 break-all" href={`mailto:${tech.email}`}>{tech.email}</a></div>}{techError && errorBanner(techError)}</div>
                {selectedIntervention.dateCreation && <div><p className="text-xs text-slate-500">Création</p><p>{dateLabel(selectedIntervention.dateCreation)}</p></div>}
                {selectedIntervention.dateMiseAJour && <div><p className="text-xs text-slate-500">Dernière modification</p><p>{dateLabel(selectedIntervention.dateMiseAJour)}</p></div>}
              </section>
            </aside>
          </div>
        </div>
      )}

      {(activeTab === 'list' && !selectedIntervention || activeTab === 'planning') && (
        <div className={`${panel} p-4 space-y-3`}>
          <div className="flex flex-wrap gap-3 items-center">
            <SearchInput value={search} onChange={value => { setSearch(value); setPage(1); }} placeholder="Rechercher par ID, description, signalement, équipement…" />
            <SelectFilter label="Tous les statuts" value={statusFilter} onChange={value => { setStatusFilter(value); setPage(1); }} options={Object.entries(STATUS).map(([value, label]) => ({ value, label }))} />
            <button type="button" className={primary} disabled={busy || (isTech && !canManage && !selfId)} onClick={() => create('interventions')}><Plus className="w-4 h-4" />Ajouter une intervention</button>
          </div>
          <form className="flex flex-wrap items-end gap-2" onSubmit={event => {
            event.preventDefault();
            try { setFilter({ kind: filterKind, id: positiveId(filterId, 'Filtre') }); setPage(1); setOperationError(''); }
            catch (error) { setOperationError(errorText(error)); }
          }}>
            <Field label="Filtre serveur"><select className={inputCls} value={filterKind} onChange={event => setFilterKind(event.target.value as 'technicien' | 'signalement')}><option value="technicien">Par technicien</option><option value="signalement">Par signalement</option></select></Field>
            <Field label="Identifiant"><input type="number" min="1" step="1" required className={inputCls} value={filterId} onChange={event => setFilterId(event.target.value)} /></Field>
            <button type="submit" className={button} disabled={filterLoading}>Filtrer</button>
            {isTech && selfId && <button type="button" className={button} onClick={() => { setFilterKind('technicien'); setFilterId(selfId); setFilter({ kind: 'technicien', id: Number(selfId) }); setPage(1); }}>Mes interventions</button>}
            {filter && <button type="button" className={button} onClick={() => { setFilter(null); setFilterId(''); setFilterError(''); setPage(1); }}>Afficher toutes</button>}
          </form>
          {filter && <p className="text-xs text-slate-500">Résultats du service : {filter.kind === 'technicien' ? 'technicien' : 'signalement'} #{filter.id}.</p>}
          {isTech && !canManage && !selfId && <p className="text-sm text-amber-700 dark:text-amber-400">Votre connexion doit être liée à un utilisateur métier pour créer ou prendre en charge une intervention.</p>}
        </div>
      )}

      {activeTab === 'list' && !selectedIntervention && !detailLoading && (
        (filter ? filterLoading : loading.interventions) ? <p role="status" className="p-4 text-sm text-slate-500">Chargement des interventions…</p> :
        (filter ? filterError : errors.interventions) ? errorBanner((filter ? filterError : errors.interventions)!) :
        filtered.length === 0 ? <EmptyState title="Aucune intervention trouvée" description="Aucune intervention ne correspond à vos critères actuels." /> :
        <div className="space-y-4">
          <div className={`${panel} overflow-x-auto`}><table className="w-full text-left text-sm"><thead className="bg-slate-50 dark:bg-slate-800/70 text-xs text-slate-600 dark:text-slate-300"><tr>{['Référence', 'Description', 'Signalement', 'Équipement', 'Technicien', 'Date planifiée', 'Statut', 'Actions'].map(label => <th key={label} className="p-4 whitespace-nowrap">{label}</th>)}</tr></thead><tbody className="divide-y divide-slate-100 dark:divide-slate-800">{filtered.slice((safePage - 1) * 6, safePage * 6).map(item => <tr key={item.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/50"><td className="p-4 font-mono">#{item.id}</td><td className="p-4 max-w-xs"><p className="line-clamp-2">{item.description}</p></td><td className="p-4">#{item.signalementId}</td><td className="p-4">#{item.equipementId}</td><td className="p-4 whitespace-nowrap">{userLabel(item.technicienAffecteId)}</td><td className="p-4 whitespace-nowrap tabular-nums">{dateLabel(item.datePlanifiee)}</td><td className="p-4"><StatusBadge label={STATUS[item.statut]} /></td><td className="p-4 whitespace-nowrap">{actionButtons('interventions', item.id)}</td></tr>)}</tbody></table></div>
          <Pagination currentPage={safePage} totalItems={filtered.length} pageSize={6} onPageChange={setPage} />
        </div>
      )}

      {activeTab === 'planning' && (
        <div className="space-y-6">
          {isTech && <section className={`${panel} p-5 space-y-4`}><h2 className="font-display text-lg font-semibold">Mes rappels</h2>{remindersLoading ? <p role="status" className="text-sm text-slate-500">Chargement des rappels…</p> : remindersError ? errorBanner(remindersError) : rappels && <><p className="text-xs text-slate-500">Technicien #{rappels.technicienId} · Consultation {dateLabel(rappels.dateConsultation)} · Heure de Tunis</p><div className="grid md:grid-cols-2 gap-4">{([{ label: 'En retard', items: rappels.enRetard }, { label: 'Aujourd’hui', items: rappels.aujourdhui }]).map(group => <div key={group.label} className="rounded-lg border border-slate-200 dark:border-slate-700 p-4"><h3 className="font-semibold text-sm">{group.label} ({group.items.length})</h3>{group.items.length === 0 && <p className="mt-2 text-sm text-slate-500">Aucun rappel.</p>}{group.items.map(item => <button type="button" key={item.interventionId} onClick={() => void openDetail('interventions', item.interventionId)} className="block w-full text-left border-t border-slate-100 dark:border-slate-800 mt-3 pt-3"><p className="text-xs text-slate-500">#{item.interventionId} · {dateLabel(item.datePlanifiee)} · Signalement #{item.signalementId}</p><p className="text-sm text-blue-700 dark:text-blue-400">{item.description}</p></button>)}</div>)}</div></>}</section>}
          <section className={`${panel} p-5 space-y-4`}><h2 className="font-display text-lg font-semibold inline-flex items-center gap-2"><CalendarIcon className="w-5 h-5" />Planning des interventions</h2>
            {(filter ? filterLoading : loading.interventions) ? <p role="status" className="text-sm text-slate-500">Chargement…</p> : (filter ? filterError : errors.interventions) ? errorBanner((filter ? filterError : errors.interventions)!) : filtered.length === 0 ? <p className="text-sm text-slate-500">Aucune intervention à afficher.</p> : <div className="space-y-3">{[...filtered].sort((a, b) => a.datePlanifiee.localeCompare(b.datePlanifiee)).map(item => <div key={item.id} className="flex flex-wrap items-center justify-between gap-4 border-b last:border-0 border-slate-100 dark:border-slate-800 py-3"><div><p className="text-xs text-slate-500 tabular-nums">{dateLabel(item.datePlanifiee)} · {userLabel(item.technicienAffecteId)}</p><button type="button" className="text-sm text-blue-700 dark:text-blue-400 text-left mt-1" onClick={() => void openDetail('interventions', item.id)}>#{item.id} — {item.description}</button></div><StatusBadge label={STATUS[item.statut]} /></div>)}</div>}
          </section>
        </div>
      )}

      {activeTab === 'inspections' && detail?.resource !== 'inspections' && <section className="space-y-4"><div className="flex items-center justify-between gap-3"><h2 className="font-display text-lg font-semibold">Inspections</h2><button type="button" className={primary} disabled={busy} onClick={() => create('inspections')}><Plus className="w-4 h-4" />Nouvelle inspection</button></div>{resourceState('inspections') || (data.inspections.length === 0 ? <EmptyState title="Aucune inspection" description="Créez une inspection associée à une intervention existante." /> : <div className={`${panel} overflow-x-auto`}><table className="w-full text-left text-sm"><thead className="bg-slate-50 dark:bg-slate-800/70 text-xs"><tr>{['ID', 'Intervention', 'Date', 'Description', 'Résultat', 'Actions'].map(label => <th key={label} className="p-4">{label}</th>)}</tr></thead><tbody className="divide-y divide-slate-100 dark:divide-slate-800">{data.inspections.map(item => <tr key={item.id}><td className="p-4">#{item.id}</td><td className="p-4"><button type="button" className="text-blue-700 dark:text-blue-400" onClick={() => void openDetail('interventions', item.intervention.id)}>#{item.intervention.id}</button></td><td className="p-4 whitespace-nowrap">{dateLabel(item.dateInspection)}</td><td className="p-4">{item.description}</td><td className="p-4"><StatusBadge label={RESULTS[item.resultat]} /></td><td className="p-4">{actionButtons('inspections', item.id)}</td></tr>)}</tbody></table></div>)}</section>}

      {activeTab === 'inspections' && detail?.resource === 'inspections' && (() => {
        const inspection = detail.entity as ApiInspection;
        const lines = data['elements-inspection'].filter(line => line.inspection.id === inspection.id);
        return <div className="space-y-5"><div className="flex flex-wrap justify-between gap-3"><button type="button" className={button} onClick={closeDetail}><ArrowLeft className="w-4 h-4" />Retour aux inspections</button><div className="flex gap-2"><button type="button" className={button} disabled={busy} onClick={() => void edit('inspections', inspection.id)}><Pencil className="w-4 h-4" />Modifier</button><button type="button" className={primary} disabled={busy} onClick={() => create('elements-inspection', inspection.id)}><Plus className="w-4 h-4" />Ajouter un élément inspecté</button></div></div><section className={`${panel} p-6 space-y-3`}><div className="flex flex-wrap justify-between gap-3"><h2 className="font-display text-lg font-semibold">Inspection #{inspection.id}</h2><StatusBadge label={RESULTS[inspection.resultat]} /></div><p className="text-xs text-slate-500">{dateLabel(inspection.dateInspection)} · Intervention <button type="button" className="text-blue-700 dark:text-blue-400" onClick={() => void openDetail('interventions', inspection.intervention.id)}>#{inspection.intervention.id}</button></p><p className="text-sm whitespace-pre-wrap">{inspection.description}</p></section><h3 className="font-display font-semibold">Grille d’inspection ({lines.length})</h3>{resourceState('elements-inspection') || (lines.length === 0 ? <EmptyState title="Aucun élément inspecté" description="Ajoutez un contrôle en sélectionnant un élément et un code du référentiel." /> : <div className={`${panel} overflow-x-auto`}><table className="w-full text-sm text-left"><thead className="bg-slate-50 dark:bg-slate-800/70 text-xs"><tr>{['Élément', 'Code', 'Valeur mesurée', 'Conformité', 'Remarque', 'Actions'].map(label => <th key={label} className="p-4">{label}</th>)}</tr></thead><tbody className="divide-y divide-slate-100 dark:divide-slate-800">{lines.map(line => <tr key={line.id}><td className="p-4">#{line.element.id} — {line.element.description}</td><td className="p-4">{line.code.valeur}</td><td className="p-4">{line.valeur}</td><td className="p-4"><StatusBadge label={line.conformite ? 'Conforme' : 'Non conforme'} /></td><td className="p-4">{line.remarque || '—'}</td><td className="p-4">{actionButtons('elements-inspection', line.id)}</td></tr>)}</tbody></table></div>)}</div>;
      })()}

      {activeTab === 'rapports' && <section className="space-y-4"><div className="flex flex-wrap justify-between gap-3"><h2 className="font-display text-lg font-semibold">Rapports d’intervention</h2><button type="button" className={primary} disabled={busy} onClick={() => create('rapports')}><Plus className="w-4 h-4" />Nouveau rapport</button></div><p className="text-sm text-slate-500">Un seul rapport est autorisé par intervention.</p>{resourceState('rapports') || (data.rapports.length === 0 ? <EmptyState title="Aucun rapport" description="Rédigez les travaux effectués, le résultat et les remarques pour une intervention." /> : <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">{data.rapports.map(item => <article key={item.id} className={`${panel} p-5 space-y-3`}><div className="flex justify-between items-center gap-3"><h3 className="font-semibold">Rapport #{item.id}</h3>{actionButtons('rapports', item.id)}</div><p className="text-xs text-slate-500">{dateLabel(item.dateRapport)} · Intervention <button type="button" className="text-blue-700 dark:text-blue-400" onClick={() => void openDetail('interventions', item.intervention.id)}>#{item.intervention.id}</button></p><p className="text-sm line-clamp-3 whitespace-pre-wrap"><strong>Travaux effectués : </strong>{item.travauxEffectues}</p><p className="text-sm whitespace-pre-wrap"><strong>Résultat : </strong>{item.resultat}</p><p className="text-sm line-clamp-2 whitespace-pre-wrap"><strong>Remarques : </strong>{item.remarques || '—'}</p></article>)}</div>)}</section>}

      {activeTab === 'referentiels' && <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">{(['elements', 'codes'] as const).map(resource => <section className={`${panel} p-5 space-y-4`} key={resource}><div className="flex flex-wrap justify-between items-center gap-3"><h2 className="font-display font-semibold">{resource === 'elements' ? 'Éléments du référentiel' : 'Codes de contrôle'}</h2>{canManage && <button type="button" className={primary} disabled={busy} onClick={() => create(resource)}><Plus className="w-4 h-4" />Ajouter</button>}</div>{resourceState(resource) || (data[resource].length === 0 ? <p className="text-sm text-slate-500">Aucun enregistrement.</p> : <div className="divide-y divide-slate-100 dark:divide-slate-800">{data[resource].map(item => <div key={item.id} className="py-3 flex items-start justify-between gap-3"><div><p className="text-xs text-slate-500">#{item.id}{resource === 'codes' ? ` · ${(item as ApiCode).valeur}` : ''}</p><p className="text-sm mt-1 whitespace-pre-wrap">{item.description}</p></div>{actionButtons(resource, item.id)}</div>)}</div>)}</section>)}</div>}
      <Modal open={!!editor} onClose={() => { if (!busy) setEditor(null); }} title={editor ? `${editor.id ? 'Modifier' : 'Créer'} — ${TITLES[editor.resource]}` : ''} maxWidth="max-w-2xl">
        {editor && (() => {
          const f = editor.values;
          const change = (key: string, value: string) => setEditor(previous => previous ? { ...previous, values: { ...previous.values, [key]: value } } : previous);
          const text = (key: string, label: string, required = true, multiline = false, maxLength = 2000) => <Field label={label} required={required}>{multiline ? <textarea rows={3} required={required} maxLength={maxLength} className={inputCls} value={f[key] || ''} onChange={event => change(key, event.target.value)} /> : <input type="text" required={required} maxLength={maxLength} className={inputCls} value={f[key] || ''} onChange={event => change(key, event.target.value)} />}</Field>;
          const idField = (key: string, label: string, required = true, disabled = false) => <Field label={label} required={required}><input type="number" min="1" step="1" required={required} disabled={disabled} className={`${inputCls} disabled:opacity-60`} value={f[key] || ''} onChange={event => change(key, event.target.value)} /></Field>;
          const dateField = (key: string, label: string, required = true) => <Field label={label} required={required}><input type="datetime-local" step="1" required={required} className={inputCls} value={f[key] || ''} onChange={event => change(key, event.target.value)} /></Field>;
          const reference = (key: string, label: string, resource: 'interventions' | 'inspections' | 'elements' | 'codes') => <Field label={label} required><select required className={inputCls} value={f[key] || ''} onChange={event => change(key, event.target.value)}><option value="">Sélectionner…</option>{data[resource].map(item => <option key={item.id} value={item.id}>#{item.id} — {'valeur' in item ? `${item.valeur} — ` : ''}{item.description}</option>)}</select>{loading[resource] && <span className="text-xs text-slate-500">Chargement des choix…</span>}{errors[resource] && <span role="alert" className="text-xs text-rose-600">{errors[resource]}</span>}{!loading[resource] && !errors[resource] && data[resource].length === 0 && <span className="text-xs text-amber-700 dark:text-amber-400">Aucun enregistrement disponible.</span>}</Field>;
          return <form onSubmit={save} className="space-y-4">
            {formError && errorBanner(formError)}
            <fieldset disabled={busy} className="space-y-4 disabled:opacity-60">
              {editor.resource === 'interventions' && <>
                {text('description', 'Description', true, true)}
                <div className="grid sm:grid-cols-2 gap-4">{idField('signalementId', 'ID du signalement externe')}{idField('equipementId', 'ID de l’équipement externe')}{idField('demandeurId', 'ID utilisateur du demandeur')}{idField('technicienAffecteId', isTech && !canManage ? 'Votre ID utilisateur technicien' : 'ID utilisateur du technicien', isTech && !canManage, isTech && !canManage)}</div>
                <p className="text-xs text-slate-500">Les identifiants de signalement et d’équipement proviennent des services correspondants. Les dates sont des heures locales du campus.</p>
                <Field label="Statut" required><select className={inputCls} value={f.statut} onChange={event => change('statut', event.target.value)}>{Object.entries(STATUS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
                <div className="grid sm:grid-cols-3 gap-4">{dateField('datePlanifiee', 'Date planifiée')}{dateField('dateDebut', 'Début', false)}{dateField('dateFin', 'Fin', false)}</div>
              </>}
              {editor.resource === 'inspections' && <>
                {reference('interventionId', 'Intervention associée', 'interventions')}
                <div className="grid sm:grid-cols-2 gap-4">{dateField('dateInspection', 'Date d’inspection')}<Field label="Résultat" required><select className={inputCls} value={f.resultat} onChange={event => change('resultat', event.target.value)}>{Object.entries(RESULTS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field></div>
                {text('description', 'Description', true, true)}
              </>}
              {editor.resource === 'rapports' && <>
                {reference('interventionId', 'Intervention associée', 'interventions')}
                <p className="text-xs text-slate-500">Chaque intervention possède au plus un rapport. Le service vérifie les doublons.</p>
                {dateField('dateRapport', 'Date du rapport')}{text('travauxEffectues', 'Travaux effectués', true, true)}{text('resultat', 'Résultat', true, true)}{text('remarques', 'Remarques', false, true)}
              </>}
              {editor.resource === 'elements-inspection' && <>
                {reference('inspectionId', 'Inspection associée', 'inspections')}
                <div className="grid sm:grid-cols-2 gap-4">{reference('elementId', 'Élément du référentiel', 'elements')}{reference('codeId', 'Code de contrôle', 'codes')}</div>
                <div className="grid sm:grid-cols-2 gap-4">{text('valeur', 'Valeur mesurée')}<Field label="Conformité" required><select className={inputCls} value={f.conformite} onChange={event => change('conformite', event.target.value)}><option value="true">Conforme</option><option value="false">Non conforme</option></select></Field></div>
                {text('remarque', 'Remarque', false, true)}
              </>}
              {editor.resource === 'elements' && text('description', 'Description de l’élément', true, true)}
              {editor.resource === 'codes' && <>{text('valeur', 'Valeur du code', true, false, 255)}{text('description', 'Description', true, true)}</>}
            </fieldset>
            <div className="flex justify-end gap-3 pt-2"><button type="button" className={button} disabled={busy} onClick={() => setEditor(null)}>Annuler</button><button type="submit" className={primary} disabled={busy}>{busy ? 'Enregistrement…' : 'Enregistrer'}</button></div>
          </form>;
        })()}
      </Modal>

      <Modal open={!!preview && !['interventions', 'inspections'].includes(preview.resource)} onClose={closePreview} title={preview ? `${TITLES[preview.resource]} #${preview.entity.id}` : ''}>
        {preview && <div className="mb-4 flex justify-end"><button type="button" className={button} onClick={() => void refreshVisible()} disabled={busy || detailLoading}><RefreshCw className="w-4 h-4" />Actualiser la fiche</button></div>}
        {preview && (() => {
          if (preview.resource === 'rapports') {
            const report = preview.entity as ApiRapport;
            return <div className="space-y-4 text-sm"><p className="text-xs text-slate-500">Intervention #{report.intervention.id} · {dateLabel(report.dateRapport)}</p><div><h4 className="font-semibold">Travaux effectués</h4><p className="mt-1 whitespace-pre-wrap text-slate-600 dark:text-slate-300">{report.travauxEffectues}</p></div><div><h4 className="font-semibold">Résultat</h4><p className="mt-1 whitespace-pre-wrap text-slate-600 dark:text-slate-300">{report.resultat}</p></div><div><h4 className="font-semibold">Remarques</h4><p className="mt-1 whitespace-pre-wrap text-slate-600 dark:text-slate-300">{report.remarques || '—'}</p></div></div>;
          }
          if (preview.resource === 'elements-inspection') {
            const line = preview.entity as ApiElementInspection;
            return <dl className="space-y-4 text-sm"><div><dt className="text-xs text-slate-500">Inspection</dt><dd>#{line.inspection.id}</dd></div><div><dt className="text-xs text-slate-500">Élément</dt><dd>#{line.element.id} — {line.element.description}</dd></div><div><dt className="text-xs text-slate-500">Code</dt><dd>#{line.code.id} — {line.code.valeur} — {line.code.description}</dd></div><div><dt className="text-xs text-slate-500">Valeur mesurée</dt><dd className="whitespace-pre-wrap">{line.valeur}</dd></div><div><dt className="text-xs text-slate-500">Conformité</dt><dd><StatusBadge label={line.conformite ? 'Conforme' : 'Non conforme'} /></dd></div><div><dt className="text-xs text-slate-500">Remarque</dt><dd className="whitespace-pre-wrap">{line.remarque || '—'}</dd></div></dl>;
          }
          if (preview.resource === 'elements' || preview.resource === 'codes') {
            const item = preview.entity as InterventionResources['elements'] | ApiCode;
            return <dl className="space-y-4 text-sm">{'valeur' in item && <div><dt className="text-xs text-slate-500">Valeur du code</dt><dd>{item.valeur}</dd></div>}<div><dt className="text-xs text-slate-500">Description</dt><dd className="whitespace-pre-wrap">{item.description}</dd></div>{item.dateCreation && <div><dt className="text-xs text-slate-500">Création</dt><dd>{dateLabel(item.dateCreation)}</dd></div>}{item.dateMiseAJour && <div><dt className="text-xs text-slate-500">Dernière modification</dt><dd>{dateLabel(item.dateMiseAJour)}</dd></div>}</dl>;
          }
          return null;
        })()}
      </Modal>

      <Modal open={!!deleting} onClose={() => { if (!busy) setDeleting(null); }} title="Confirmer la suppression" maxWidth="max-w-md">
        {deleting && <div className="space-y-4"><p className="text-sm">Supprimer {TITLES[deleting.resource].toLowerCase()} #{deleting.id} ? Le service peut refuser une suppression si cet enregistrement est encore utilisé.</p>{operationError && errorBanner(operationError)}<div className="flex justify-end gap-3"><button type="button" className={button} disabled={busy} onClick={() => setDeleting(null)}>Annuler</button><button type="button" className={`${primary} !bg-rose-600 hover:!bg-rose-700`} disabled={busy} onClick={() => void remove()}>{busy ? 'Suppression…' : 'Supprimer'}</button></div></div>}
      </Modal>
    </div>
  );
}
