import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertTriangle, BarChart3, Calendar, CheckCircle2, ChevronLeft, ChevronRight,
  Download, Eye, EyeOff, FileSpreadsheet, LayoutGrid, Loader2, MapPin, Plus,
  RefreshCw, SearchCheck, Settings2, Table2, Trash2, Upload, Zap,
} from 'lucide-react';
import { useCampus } from '../../context/CampusContext';
import {
  downloadCsvFile, formatKwh, formatLongFrDate, formatShortFrDate,
  getRelativeISODate, isCalendarDate, validateConsumptionFile, validatePastDate,
} from '../../data/greenCampusData';
import {
  greenCampusApi, ConsumptionLine, DailyReport, DailyReportSummary,
  EcologicalAlert, EquipmentProfile, GreenPage, AlertStatus,
} from '../../lib/greenCampusApi';

const panel = 'rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden';
const inputClass = 'w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 px-3 py-2 text-sm text-slate-900 dark:text-slate-100 focus:outline-none focus:ring-2 focus:ring-emerald-600/25 disabled:opacity-50';
const button = 'inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-2 text-sm font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed';
const primary = 'inline-flex items-center justify-center gap-2 rounded-lg bg-emerald-700 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-800 disabled:opacity-50 disabled:cursor-not-allowed';
const muted = 'text-xs text-slate-500 dark:text-slate-400';

type ReadyCsv = { file: File; date: string; text: string; rowCount: number };
type LineFilter = { evenementId?: number; salleId?: number; equipementId?: number };

function message(error: unknown): string {
  return error instanceof Error ? error.message : 'La requête GreenCampus a échoué.';
}
function isAborted(error: unknown): boolean {
  return error instanceof Error && error.name === 'AbortError';
}
function timestamp(value: string | null): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isFinite(date.valueOf()) ? date.toLocaleString('fr-FR', { timeZone: 'Africa/Tunis' }) : value;
}
function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="block space-y-1.5 text-xs font-medium text-slate-600 dark:text-slate-400"><span>{label}</span>{children}</label>;
}
function ErrorBox({ error, retry }: { error: string | null; retry?: () => void }) {
  if (!error) return null;
  return <div role="alert" className="rounded-lg border border-rose-200 dark:border-rose-900 bg-rose-50 dark:bg-rose-950/40 p-3 text-sm text-rose-800 dark:text-rose-300"><div className="flex items-start gap-2"><AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" /><span className="break-words">{error}</span></div>{retry && <button type="button" className="mt-2 underline" onClick={retry}>Réessayer</button>}</div>;
}
function Loading() {
  return <p role="status" className="flex items-center gap-2 py-5 text-sm text-slate-500"><Loader2 className="h-4 w-4 animate-spin" />Chargement…</p>;
}
function DailyReportState({ alertCount }: { alertCount: number }) {
  return <span className={`inline-flex rounded-full px-2.5 py-1 text-xs ${alertCount > 0
    ? 'bg-rose-100 text-rose-700 dark:bg-rose-950 dark:text-rose-300'
    : 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300'}`}>
    {alertCount > 0 ? 'Dépassement' : 'Conforme'}
  </span>;
}
function Pagination({ data, page, onPage, disabled }: {
  data: Pick<GreenPage<unknown>, 'totalElements' | 'totalPages'> | null;
  page: number; onPage: (page: number) => void; disabled?: boolean;
}) {
  if (!data) return null;
  return <div className="flex flex-wrap items-center justify-between gap-3 pt-4 text-xs text-slate-500 dark:text-slate-400"><span>{data.totalElements} résultat(s) · Page {data.totalPages ? page + 1 : 0} / {data.totalPages}</span><div className="flex gap-2"><button type="button" className={button} aria-label="Page précédente" disabled={disabled || page === 0} onClick={() => onPage(page - 1)}><ChevronLeft className="h-4 w-4" /></button><button type="button" className={button} aria-label="Page suivante" disabled={disabled || page + 1 >= data.totalPages} onClick={() => onPage(page + 1)}><ChevronRight className="h-4 w-4" /></button></div></div>;
}
function ConsumptionTable({ lines }: { lines: ConsumptionLine[] }) {
  return <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-slate-50 dark:bg-slate-950 text-xs text-slate-500"><tr><th className="p-3">Équipement / catégorie</th><th className="p-3">Événement / salles</th><th className="p-3">Période / durée</th><th className="p-3">Simulée</th><th className="p-3">Seuil</th><th className="p-3">État</th></tr></thead><tbody className="divide-y divide-slate-100 dark:divide-slate-800">{lines.map((line) => <tr key={`${line.reservationId}:${line.equipementId}`}><td className="p-3"><p className="font-medium">{line.equipementNom}</p><p className={muted}>#{line.equipementId} · {line.categorie} · réservation #{line.reservationId}</p></td><td className="p-3"><p>{line.evenementTitre}</p><p className={muted}>Événement #{line.evenementId} · Salles {line.salleIds.length ? line.salleIds.map((id) => `#${id}`).join(', ') : 'non renseignées'}</p></td><td className="p-3 whitespace-nowrap text-xs"><p>{line.debut.replace('T', ' ')}</p><p>{line.fin.replace('T', ' ')}</p><p className={muted}>{line.dureeHeures.toLocaleString('fr-FR')} h</p></td><td className={`p-3 whitespace-nowrap font-mono ${line.depassement ? 'text-rose-700 dark:text-rose-400' : ''}`}>{formatKwh(line.consommationSimuleeKwh)}</td><td className="p-3 whitespace-nowrap font-mono">{formatKwh(line.seuilNormalKwh)}</td><td className="p-3"><span className={`inline-flex rounded-full px-2 py-1 text-xs ${line.depassement ? 'bg-rose-100 dark:bg-rose-950 text-rose-700 dark:text-rose-300' : 'bg-emerald-100 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-300'}`}>{line.depassement ? 'Dépassement' : 'Conforme'}</span></td></tr>)}</tbody></table></div>;
}
export function GreenCampusModule() {
  const { hasRole, showToast } = useCampus();
  const canRead = hasRole('ADMIN', 'RESPONSABLE_MAINTENANCE');
  const isAdmin = hasRole('ADMIN');
  const today = getRelativeISODate(0);
  const yesterday = getRelativeISODate(1);
  const range = 8;
  const historyFrom = getRelativeISODate(range - 1);
  const [revision, setRevision] = useState(0);
  const refresh = () => setRevision((value) => value + 1);
  const [pending, setPending] = useState<string | null>(null);
  const lock = useRef(false);
  const fileInput = useRef<HTMLInputElement>(null);
  const [activeDate, setActiveDate] = useState(yesterday);
  const [readyCsv, setReadyCsv] = useState<ReadyCsv | null>(null);
  const [csvError, setCsvError] = useState<string | null>(null);
  const [previewCsv, setPreviewCsv] = useState(false);
  const [importResult, setImportResult] = useState<string | null>(null);
  const [history, setHistory] = useState<DailyReportSummary[] | null>(null);
  const [historyError, setHistoryError] = useState<string | null>(null);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [reports, setReports] = useState<GreenPage<DailyReportSummary> | null>(null);
  const [reportsLoading, setReportsLoading] = useState(false);
  const [reportsError, setReportsError] = useState<string | null>(null);
  const [reportPage, setReportPage] = useState(0);
  const [dateFrom, setDateFrom] = useState(historyFrom);
  const [dateTo, setDateTo] = useState(today);
  const [dateFilters, setDateFilters] = useState({ dateDebut: historyFrom, dateFin: today });
  const [lookupDate, setLookupDate] = useState(today);
  const [selectedDate, setSelectedDate] = useState('');
  const [report, setReport] = useState<DailyReport | null>(null);
  const [reportLoading, setReportLoading] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);
  const [lines, setLines] = useState<GreenPage<ConsumptionLine> | null>(null);
  const [linesLoading, setLinesLoading] = useState(false);
  const [linesError, setLinesError] = useState<string | null>(null);
  const [linePage, setLinePage] = useState(0);
  const [lineFilters, setLineFilters] = useState<LineFilter>({});
  const [lineInputs, setLineInputs] = useState({ evenementId: '', salleId: '', equipementId: '' });
  const [resultFilter, setResultFilter] = useState<'all' | 'alert' | 'normal'>('all');
  const [resultView, setResultView] = useState<'grouped' | 'table'>('grouped');
  const [alerts, setAlerts] = useState<GreenPage<EcologicalAlert> | null>(null);
  const [alertsLoading, setAlertsLoading] = useState(false);
  const [alertsError, setAlertsError] = useState<string | null>(null);
  const [alertPage, setAlertPage] = useState(0);
  const [alertDate, setAlertDate] = useState('');
  const [alertStatus, setAlertStatus] = useState<AlertStatus | ''>('');
  const [comments, setComments] = useState<Record<string, string>>({});
  const [treatmentError, setTreatmentError] = useState<string | null>(null);
  const [profiles, setProfiles] = useState<EquipmentProfile[] | null>(null);
  const [profilesLoading, setProfilesLoading] = useState(false);
  const [profilesError, setProfilesError] = useState<string | null>(null);
  const [profileDetail, setProfileDetail] = useState<EquipmentProfile | null>(null);
  const [profileLoading, setProfileLoading] = useState(false);
  const [profileError, setProfileError] = useState<string | null>(null);
  const [editingProfile, setEditingProfile] = useState(false);
  const [profileCategory, setProfileCategory] = useState('');
  const [profileThreshold, setProfileThreshold] = useState('');
  const [deleteCategory, setDeleteCategory] = useState<string | null>(null);
  const profileRequest = useRef<AbortController | null>(null);

  useEffect(() => () => profileRequest.current?.abort(), []);
  useEffect(() => {
    if (!canRead) return;
    const controller = new AbortController();
    setHistoryLoading(true); setHistoryError(null); setHistory(null);
    greenCampusApi.reports({ dateDebut: historyFrom, dateFin: today, page: 0, size: 100 }, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setHistory([...data.content].sort((a, b) => a.date.localeCompare(b.date))); })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setHistoryError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setHistoryLoading(false); });
    return () => controller.abort();
  }, [canRead, historyFrom, today, revision]);
  useEffect(() => {
    if (!canRead) return;
    const controller = new AbortController();
    setReportsLoading(true); setReportsError(null); setReports(null);
    greenCampusApi.reports({ ...dateFilters, page: reportPage, size: 10 }, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setReports(data); })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setReportsError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setReportsLoading(false); });
    return () => controller.abort();
  }, [canRead, dateFilters, reportPage, revision]);
  useEffect(() => {
    if (!canRead || !selectedDate) return;
    const controller = new AbortController();
    setReportLoading(true); setReportError(null); setReport(null);
    greenCampusApi.report(selectedDate, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setReport(data); })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setReportError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setReportLoading(false); });
    return () => controller.abort();
  }, [canRead, selectedDate, revision]);
  useEffect(() => {
    if (!canRead || !selectedDate) return;
    const controller = new AbortController();
    setLinesLoading(true); setLinesError(null); setLines(null);
    greenCampusApi.lines(selectedDate, { ...lineFilters, page: linePage, size: 20 }, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setLines(data); })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setLinesError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setLinesLoading(false); });
    return () => controller.abort();
  }, [canRead, selectedDate, lineFilters, linePage, revision]);
  useEffect(() => {
    if (!canRead) return;
    const controller = new AbortController();
    setAlertsLoading(true); setAlertsError(null); setAlerts(null);
    greenCampusApi.alerts({ date: alertDate || undefined, statut: alertStatus || undefined, page: alertPage, size: 10 }, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return;
        const lastPage = Math.max(0, data.totalPages - 1);
        if (alertPage > lastPage) setAlertPage(lastPage);
        else setAlerts(data);
      })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setAlertsError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setAlertsLoading(false); });
    return () => controller.abort();
  }, [canRead, alertDate, alertStatus, alertPage, revision]);
  useEffect(() => {
    if (!canRead) return;
    const controller = new AbortController();
    setProfilesLoading(true); setProfilesError(null); setProfiles(null);
    greenCampusApi.profiles(controller.signal)
      .then((data) => { if (!controller.signal.aborted) setProfiles(data); })
      .catch((error) => { if (!controller.signal.aborted && !isAborted(error)) setProfilesError(message(error)); })
      .finally(() => { if (!controller.signal.aborted) setProfilesLoading(false); });
    return () => controller.abort();
  }, [canRead, revision]);

  async function run(key: string, operation: () => Promise<void>, setError: (error: string | null) => void) {
    if (lock.current) return;
    lock.current = true; setPending(key); setError(null);
    try { await operation(); }
    catch (error) { const text = message(error); setError(text); showToast('error', text); }
    finally { lock.current = false; setPending(null); }
  }
  function changeCsvDate(value: string) {
    setActiveDate(value); setReadyCsv(null); setPreviewCsv(false); setCsvError(null); setImportResult(null);
  }
  async function generateCsv() {
    if (!isAdmin) return;
    await run('csv-generate', async () => {
      validatePastDate(activeDate); setReadyCsv(null); setImportResult(null);
      const blob = await greenCampusApi.csv(activeDate);
      const file = new File([blob], `greencampus-${activeDate}-simule.csv`, { type: 'text/csv' });
      const validation = await validateConsumptionFile(file, activeDate);
      setReadyCsv({ file, date: activeDate, ...validation }); setPreviewCsv(false);
      showToast('success', 'CSV simulé généré par GreenCampus. Vous pouvez l’analyser et l’enregistrer.');
    }, setCsvError);
  }
  async function selectCsv(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]; event.target.value = '';
    if (!file || !isAdmin) return;
    await run('csv-validate', async () => {
      setReadyCsv(null); setImportResult(null);
      const validation = await validateConsumptionFile(file, activeDate);
      setReadyCsv({ file, date: activeDate, ...validation }); setPreviewCsv(false);
      showToast('info', 'Fichier vérifié. Lancez l’analyse pour enregistrer le bilan.');
    }, setCsvError);
  }
  async function importCsv() {
    if (!isAdmin || !readyCsv) return;
    await run('csv-import', async () => {
      validatePastDate(readyCsv.date);
      const result = await greenCampusApi.importCsv(readyCsv.file, readyCsv.date);
      setImportResult(`Bilan ${result.id} enregistré pour le ${formatShortFrDate(result.date)} : ${result.lignes.length} relevé(s), ${result.nbAlertes} alerte(s).`);
      openReport(result.date); refresh();
      showToast('success', 'Bilan et alertes enregistrés. Un réimport identique conserve le bilan existant.');
    }, setCsvError);
  }
  function openReport(date: string) {
    setSelectedDate(date); setLookupDate(date); setLinePage(0); setLineFilters({});
    setLineInputs({ evenementId: '', salleId: '', equipementId: '' }); setResultFilter('all');
  }
  function filterReports(event: React.FormEvent) {
    event.preventDefault();
    if ((dateFrom && !isCalendarDate(dateFrom)) || (dateTo && !isCalendarDate(dateTo)) || (dateFrom && dateTo && dateFrom > dateTo)) {
      setReportsError('Choisissez un intervalle de dates valide (début ≤ fin).'); return;
    }
    setReportPage(0); setDateFilters({ dateDebut: dateFrom, dateFin: dateTo });
  }
  function filterLines(event: React.FormEvent) {
    event.preventDefault();
    const filters: LineFilter = {};
    for (const key of ['evenementId', 'salleId', 'equipementId'] as const) {
      const raw = lineInputs[key].trim();
      if (raw && (!/^[1-9]\d*$/.test(raw) || !Number.isSafeInteger(Number(raw)))) {
        setLinesError('Les identifiants doivent être des entiers positifs valides.'); return;
      }
      if (raw) filters[key] = Number(raw);
    }
    setLinePage(0); setLineFilters(filters);
  }
  async function treatAlert(alert: EcologicalAlert) {
    if (!canRead || alert.statut !== 'OUVERTE') return;
    await run(`alert-${alert.id}`, async () => {
      const comment = comments[alert.id] || '';
      if (comment.length > 1000) throw new Error('Le commentaire ne doit pas dépasser 1 000 caractères.');
      await greenCampusApi.treatAlert(alert.id, comment);
      setComments((current) => { const next = { ...current }; delete next[alert.id]; return next; });
      refresh(); showToast('success', 'Alerte traitée et enregistrée.');
    }, setTreatmentError);
  }
  async function viewProfile(category: string) {
    profileRequest.current?.abort();
    const controller = new AbortController(); profileRequest.current = controller;
    setProfileLoading(true); setProfileError(null); setProfileDetail(null); setEditingProfile(false); setDeleteCategory(null);
    try {
      const detail = await greenCampusApi.profile(category, controller.signal);
      if (controller.signal.aborted) return;
      setProfileDetail(detail); setProfileCategory(detail.categorie); setProfileThreshold(String(detail.seuilNormalKwhParHeure)); setEditingProfile(true);
    } catch (error) { if (!controller.signal.aborted && !isAborted(error)) setProfileError(message(error)); }
    finally { if (!controller.signal.aborted) setProfileLoading(false); }
  }
  function newProfile() {
    profileRequest.current?.abort(); setProfileLoading(false); setProfileDetail(null); setProfileCategory(''); setProfileThreshold(''); setEditingProfile(true); setProfileError(null); setDeleteCategory(null);
  }
  async function saveProfile(event: React.FormEvent) {
    event.preventDefault(); if (!isAdmin) return;
    await run('profile-save', async () => {
      const category = profileCategory.trim().toUpperCase();
      if (!category || category.length > 100) throw new Error('La catégorie est obligatoire (100 caractères maximum).');
      if (!/^\d{1,9}(?:\.\d{1,6})?$/.test(profileThreshold) || Number(profileThreshold) <= 0) {
        throw new Error('Le seuil doit être positif, avec au plus 9 chiffres entiers et 6 décimales (point).');
      }
      const body = { categorie: category, seuilNormalKwhParHeure: Number(profileThreshold) };
      const result = profileDetail ? await greenCampusApi.updateProfile(profileDetail.categorie, body) : await greenCampusApi.createProfile(body);
      setProfileDetail(result); setProfileCategory(result.categorie); setProfileThreshold(String(result.seuilNormalKwhParHeure));
      refresh(); showToast('success', 'Profil équipement enregistré.');
    }, setProfileError);
  }
  async function removeProfile(category: string) {
    if (!isAdmin) return;
    await run('profile-delete', async () => {
      await greenCampusApi.deleteProfile(category);
      setDeleteCategory(null);
      if (profileDetail?.categorie === category) { setProfileDetail(null); setEditingProfile(false); }
      refresh(); showToast('success', 'Profil équipement supprimé.');
    }, setProfileError);
  }

  const historyStats = useMemo(() => {
    if (!history) return null;
    const total = history.reduce((sum, day) => sum + day.totalConsommationKwh, 0);
    const totalRows = history.reduce((sum, day) => sum + day.nombreLignes, 0);
    const totalAlerts = history.reduce((sum, day) => sum + day.nbAlertes, 0);
    return { total, totalRows, totalAlerts, alertDays: history.filter((day) => day.nbAlertes > 0).length,
      compliance: totalRows ? Math.round(((totalRows - totalAlerts) / totalRows) * 100) : null,
      max: Math.max(1, ...history.map((day) => Math.max(day.totalConsommationKwh, day.totalSeuilKwh))),
      today: history.find((day) => day.date === today),
    };
  }, [history, today]);
  const visibleLines = useMemo(() => (lines?.content ?? []).filter((line) => resultFilter === 'all' || (resultFilter === 'alert' ? line.depassement : !line.depassement)), [lines, resultFilter]);
  const groupedLines = useMemo(() => {
    const groups = new Map<number, { title: string; lines: ConsumptionLine[] }>();
    visibleLines.forEach((line) => {
      const group = groups.get(line.evenementId) ?? { title: line.evenementTitre, lines: [] };
      group.lines.push(line); groups.set(line.evenementId, group);
    });
    return Array.from(groups, ([id, group]) => ({ id, ...group }));
  }, [visibleLines]);

  if (!canRead) return <div className={panel}><div className="p-6"><ErrorBox error="Le suivi GreenCampus est réservé aux administrateurs et responsables de maintenance." /></div></div>;

  return (
    <div className="space-y-6 text-slate-900 dark:text-slate-100">
      <section className="relative overflow-hidden rounded-2xl border border-emerald-200 dark:border-emerald-800/70 bg-gradient-to-br from-emerald-50 via-teal-50/70 to-white dark:from-emerald-950/75 dark:via-teal-950/50 dark:to-slate-900 p-6 sm:p-8">
        <div aria-hidden="true" className="pointer-events-none absolute -right-16 -top-16 h-56 w-56 rounded-full bg-emerald-200/40 dark:bg-emerald-700/15 blur-2xl" />
        <div className="relative flex flex-wrap items-start justify-between gap-4"><div className="max-w-3xl"><h2 className="font-display text-2xl sm:text-3xl font-bold tracking-tight">Pilotage énergétique des événements du campus</h2><p className="mt-2.5 text-sm leading-relaxed text-slate-700 dark:text-slate-300">Suivez les consommations <strong>simulées</strong> à partir des événements et réservations du campus. Les bilans importés, seuils et alertes sont conservés par GreenCampus.</p></div><button type="button" className={button} disabled={!!pending} onClick={refresh}><RefreshCw className="h-4 w-4" />Actualiser</button></div>
        <div className="relative mt-6 grid grid-cols-1 gap-4 border-t border-emerald-200/70 pt-5 dark:border-emerald-800/50 md:grid-cols-3"><div className="flex gap-3"><FileSpreadsheet className="h-5 w-5 shrink-0 text-emerald-700 dark:text-emerald-400" /><div><p className="text-sm font-semibold">CSV journalier</p><p className={muted}>Génération, validation et import des journées passées.</p></div></div><div className="flex gap-3"><SearchCheck className="h-5 w-5 shrink-0 text-teal-700 dark:text-teal-400" /><div><p className="text-sm font-semibold">Contrôle des seuils</p><p className={muted}>Profils horaires par catégorie et alertes persistées.</p></div></div><div className="flex gap-3"><BarChart3 className="h-5 w-5 shrink-0 text-emerald-700 dark:text-emerald-400" /><div><p className="text-sm font-semibold">Traçabilité RSE</p><p className={muted}>Historique des bilans enregistrés et traitements des alertes.</p></div></div></div>
      </section>

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4" aria-label="Indicateurs des bilans importés">
        {[
          { label: `Consommation simulée (${range} jours)`, value: historyStats ? formatKwh(historyStats.total) : '—', note: `${history?.length ?? 0} bilan(s) importé(s)`, icon: Zap },
          { label: 'Conformité des relevés', value: historyStats?.compliance != null ? `${historyStats.compliance} %` : '—', note: historyStats ? `${historyStats.totalRows} relevé(s) enregistré(s)` : 'Données indisponibles', icon: CheckCircle2 },
          { label: 'Jours avec alerte', value: historyStats ? `${historyStats.alertDays} / ${history?.length ?? 0}` : '—', note: historyStats ? `${historyStats.totalAlerts} dépassement(s) cumulé(s)` : 'Données indisponibles', icon: AlertTriangle },
          { label: `Aujourd’hui (${formatShortFrDate(today)})`, value: historyStats?.today ? formatKwh(historyStats.today.totalConsommationKwh) : '—', note: historyStats?.today ? `${historyStats.today.nbAlertes} alerte(s)` : 'Aucun bilan chargé pour aujourd’hui', icon: Calendar },
        ].map(({ label, value, note, icon: Icon }) => <div key={label} className="rounded-xl border border-emerald-200/80 dark:border-emerald-900/70 bg-white dark:bg-slate-900 p-5"><div className="flex items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400"><span>{label}</span><Icon className="h-4 w-4 shrink-0 text-emerald-600" /></div><p className="mt-2 font-mono text-2xl font-semibold">{historyLoading ? '…' : value}</p><p className={`mt-1.5 ${muted}`}>{note}</p></div>)}
      </section>

      {isAdmin ? <section className={panel}>
        <div className="border-b border-slate-200 dark:border-slate-800 bg-emerald-50/40 dark:bg-emerald-950/25 px-6 py-4"><h3 className="font-display font-semibold">Génération et analyse du rapport CSV</h3><p className={`mt-1 ${muted}`}>Les consommations restent simulées. L’analyse vérifie les sources et enregistre le bilan avec ses alertes.</p></div>
        <div className="grid gap-6 p-6 lg:grid-cols-2">
          <div className="space-y-4"><h4 className="flex items-center gap-2 text-sm font-semibold"><span className="flex h-6 w-6 items-center justify-center rounded-full bg-emerald-700 text-xs text-white">1</span>Choisir une journée et son fichier</h4><div className="flex flex-wrap items-end gap-3"><div className="min-w-48 flex-1"><Field label="Date passée (Africa/Tunis)"><input type="date" className={inputClass} value={activeDate} max={yesterday} disabled={!!pending} onChange={(event) => changeCsvDate(event.target.value)} /></Field></div><button type="button" className={button} disabled={!!pending} onClick={() => changeCsvDate(yesterday)}>Hier</button></div><div className="flex flex-wrap gap-2"><button type="button" className={primary} disabled={!!pending || !activeDate || activeDate >= today} onClick={() => void generateCsv()}>{pending === 'csv-generate' ? <Loader2 className="h-4 w-4 animate-spin" /> : <FileSpreadsheet className="h-4 w-4" />}Générer le CSV</button><button type="button" className={button} disabled={!!pending || !activeDate || activeDate >= today} onClick={() => fileInput.current?.click()}><Upload className="h-4 w-4" />Choisir un CSV</button><input ref={fileInput} type="file" accept=".csv,text/csv" disabled={!!pending} className="hidden" onChange={(event) => void selectCsv(event)} /></div><p className={muted}>UTF-8 · virgules · 2 Mo maximum · 10 000 relevés maximum · origine SIMULEE.</p></div>
          <div className="space-y-4 lg:border-l lg:border-slate-200 dark:lg:border-slate-800 lg:pl-6"><h4 className="flex items-center gap-2 text-sm font-semibold"><span className="flex h-6 w-6 items-center justify-center rounded-full bg-teal-700 text-xs text-white">2</span>Analyser et enregistrer</h4>{readyCsv ? <div className="rounded-xl border border-emerald-200 dark:border-emerald-800 bg-emerald-50/50 dark:bg-emerald-950/30 p-4"><p className="break-all text-sm font-medium">{readyCsv.file.name}</p><p className={`mt-1 ${muted}`}>{formatLongFrDate(readyCsv.date)} · {readyCsv.rowCount} relevé(s) · {(readyCsv.file.size / 1024).toFixed(1)} Ko</p><div className="mt-3 flex flex-wrap gap-2"><button type="button" className={button} onClick={() => downloadCsvFile(readyCsv.file.name, readyCsv.file)}><Download className="h-4 w-4" />Télécharger</button><button type="button" className={button} onClick={() => setPreviewCsv((value) => !value)}>{previewCsv ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}Aperçu</button></div></div> : <p className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-4 text-sm text-slate-500">Générez un CSV ou sélectionnez le fichier de la journée choisie.</p>}<button type="button" className={primary} disabled={!!pending || !readyCsv} onClick={() => void importCsv()}>{pending === 'csv-import' ? <Loader2 className="h-4 w-4 animate-spin" /> : <SearchCheck className="h-4 w-4" />}Analyser et enregistrer le bilan</button><p className={muted}>Un réimport identique conserve le bilan existant. Un fichier différent pour une journée déjà importée est refusé.</p></div>
          <div className="space-y-3 lg:col-span-2"><ErrorBox error={csvError} />{importResult && <p role="status" className="rounded-lg bg-emerald-50 dark:bg-emerald-950/50 p-3 text-sm text-emerald-800 dark:text-emerald-300">{importResult}</p>}{previewCsv && readyCsv && <pre className="max-h-64 overflow-auto rounded-lg bg-slate-950 p-4 text-xs text-emerald-200">{readyCsv.text.slice(0, 16000)}{readyCsv.text.length > 16000 ? '\n… aperçu limité à 16 000 caractères' : ''}</pre>}</div>
        </div>
      </section> : <p className="rounded-xl border border-emerald-200 dark:border-emerald-900 bg-emerald-50 dark:bg-emerald-950/30 p-4 text-sm text-emerald-900 dark:text-emerald-200">Vous pouvez consulter les bilans et profils, puis traiter les alertes. La génération et l’import CSV ainsi que la modification des profils sont réservés à l’administrateur.</p>}

      <section className={panel}>
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 dark:border-slate-800 px-6 py-4"><div><h3 className="flex items-center gap-2 font-display font-semibold"><BarChart3 className="h-5 w-5 text-emerald-600" />Historique énergétique</h3><p className={`mt-1 ${muted}`}>Bilans importés du {formatShortFrDate(historyFrom)} au {formatShortFrDate(today)}. Cliquez sur une journée pour ouvrir son détail.</p></div><span className={muted}>8 jours, aujourd’hui inclus</span></div>
        <div className="p-6"><ErrorBox error={historyError} retry={refresh} />{historyLoading ? <Loading /> : history && historyStats && (history.length ? <><div className="mb-4 flex flex-wrap gap-4 text-xs text-slate-500"><span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-emerald-500" />Consommation simulée</span><span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-slate-300 dark:bg-slate-600" />Seuil du bilan</span><span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-rose-400" />Journée avec dépassement</span></div><div className="flex gap-3 overflow-x-auto border-b border-slate-200 dark:border-slate-800 pb-3">{history.map((day) => <button type="button" key={day.id} className={`min-w-14 flex-1 rounded-t-lg px-1 pt-2 text-center hover:bg-emerald-50 dark:hover:bg-emerald-950/30 ${selectedDate === day.date ? 'bg-emerald-50 dark:bg-emerald-950/40 ring-1 ring-inset ring-emerald-400' : ''}`} aria-label={`${formatLongFrDate(day.date)}, consommation simulée ${formatKwh(day.totalConsommationKwh)}, seuil ${formatKwh(day.totalSeuilKwh)}, ${day.nbAlertes} alertes`} onClick={() => openReport(day.date)}><div className="flex h-40 items-end justify-center gap-1"><div title={`Simulée : ${formatKwh(day.totalConsommationKwh)}`} className={`w-4 rounded-t ${day.nbAlertes ? 'bg-rose-400' : 'bg-emerald-500'}`} style={{ height: `${(day.totalConsommationKwh / historyStats.max) * 100}%`, minHeight: day.totalConsommationKwh ? 2 : 0 }} /><div title={`Seuil : ${formatKwh(day.totalSeuilKwh)}`} className="w-3 rounded-t bg-slate-300 dark:bg-slate-600" style={{ height: `${(day.totalSeuilKwh / historyStats.max) * 100}%`, minHeight: day.totalSeuilKwh ? 2 : 0 }} /></div><p className="mt-2 text-xs tabular-nums">{formatShortFrDate(day.date)}</p></button>)}</div><p className={`mt-3 ${muted}`}>Les journées sans bilan importé ne sont pas représentées. Les alertes traitées restent incluses dans les dépassements historiques.</p></> : <p className="py-6 text-center text-sm text-slate-500">Aucun bilan importé sur cette période.</p>)}</div>
      </section>

      <section className={panel}>
        <div className="border-b border-slate-200 dark:border-slate-800 px-6 py-4"><h3 className="font-display font-semibold">Bilans journaliers enregistrés</h3></div><div className="space-y-4 p-6"><form onSubmit={filterReports} className="flex flex-wrap items-end gap-3"><div><Field label="Du (inclus)"><input type="date" className={inputClass} value={dateFrom} onChange={(event) => setDateFrom(event.target.value)} /></Field></div><div><Field label="Au (inclus)"><input type="date" className={inputClass} value={dateTo} onChange={(event) => setDateTo(event.target.value)} /></Field></div><button type="submit" className={button}>Filtrer</button><button type="button" className={button} onClick={() => { setDateFrom(''); setDateTo(''); setDateFilters({ dateDebut: '', dateFin: '' }); setReportPage(0); }}>Toutes les dates</button></form><ErrorBox error={reportsError} retry={refresh} />{reportsLoading ? <Loading /> : reports && (reports.content.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="text-xs text-slate-500"><tr><th className="p-3">Date / origine</th><th className="p-3">Simulée / seuil</th><th className="p-3">Relevés / alertes</th><th className="p-3">État du bilan</th><th className="p-3">Import (Africa/Tunis)</th><th className="p-3"><span className="sr-only">Consulter</span></th></tr></thead><tbody className="divide-y divide-slate-100 dark:divide-slate-800">{reports.content.map((day) => <tr key={day.id}><td className="p-3"><p>{formatLongFrDate(day.date)}</p><p className={muted}>{day.origineDonnees}</p></td><td className="p-3 whitespace-nowrap"><p className="font-mono">{formatKwh(day.totalConsommationKwh)}</p><p className={muted}>Seuil : {formatKwh(day.totalSeuilKwh)}</p></td><td className="p-3">{day.nombreLignes} relevé(s)<p className={day.nbAlertes ? 'text-rose-600 dark:text-rose-400' : muted}>{day.nbAlertes} alerte(s)</p></td><td className="p-3"><DailyReportState alertCount={day.nbAlertes} /></td><td className="p-3 text-xs">{timestamp(day.importeLe)}</td><td className="p-3"><button type="button" className={button} onClick={() => openReport(day.date)}><Eye className="h-4 w-4" />Détail</button></td></tr>)}</tbody></table></div> : <p className="py-4 text-sm text-slate-500">Aucun bilan enregistré pour ces dates.</p>)}<Pagination data={reports} page={reportPage} onPage={setReportPage} disabled={reportsLoading} /><form className="flex flex-wrap items-end gap-3 border-t border-slate-100 dark:border-slate-800 pt-4" onSubmit={(event) => { event.preventDefault(); if (!isCalendarDate(lookupDate)) { setReportsError('Sélectionnez une date valide.'); return; } openReport(lookupDate); }}><div><Field label="Ouvrir le bilan d’une date"><input type="date" className={inputClass} value={lookupDate} required onChange={(event) => setLookupDate(event.target.value)} /></Field></div><button type="submit" className={button}><Calendar className="h-4 w-4" />Consulter</button></form></div>
      </section>
      {selectedDate && <section className={panel}>
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 dark:border-slate-800 bg-emerald-50/40 dark:bg-emerald-950/25 px-6 py-4"><h3 className="font-display font-semibold">Bilan du {formatLongFrDate(selectedDate)}</h3><button type="button" className={button} onClick={() => { setAlertDate(selectedDate); setAlertStatus(''); setAlertPage(0); }}>Voir les alertes de ce jour</button></div>
        <div className="space-y-4 p-6"><ErrorBox error={reportError} retry={refresh} />{reportLoading ? <Loading /> : report && <><DailyReportState alertCount={report.nbAlertes} /><div className="grid gap-3 sm:grid-cols-3">{[{ label: 'Consommation simulée', value: formatKwh(report.totalConsommationKwh) }, { label: 'Seuil total enregistré', value: formatKwh(report.totalSeuilKwh) }, { label: 'Dépassements', value: `${report.nbAlertes} / ${report.lignes.length} relevé(s)` }].map((item) => <div key={item.label} className="rounded-xl bg-slate-50 dark:bg-slate-950 p-4"><p className={muted}>{item.label}</p><p className="mt-1 font-mono text-lg font-semibold">{item.value}</p></div>)}</div><div className="break-all text-xs text-slate-500 dark:text-slate-400"><p>Bilan : {report.id} · Origine : {report.origineDonnees}</p><p>Importé le {timestamp(report.importeLe)} par {report.importePar || 'non renseigné'}.</p></div><form onSubmit={filterLines} className="grid items-end gap-3 sm:grid-cols-2 xl:grid-cols-4">{([{ key: 'evenementId', label: 'ID événement' }, { key: 'salleId', label: 'ID salle' }, { key: 'equipementId', label: 'ID équipement' }] as const).map(({ key, label }) => <Field key={key} label={label}><input inputMode="numeric" className={inputClass} placeholder="Tous" value={lineInputs[key]} onChange={(event) => setLineInputs((current) => ({ ...current, [key]: event.target.value }))} /></Field>)}<button type="submit" className={button}>Filtrer les relevés</button></form><div className="flex flex-wrap items-center justify-between gap-3"><label className="flex items-center gap-2 text-xs text-slate-500">État sur cette page<select className={inputClass} value={resultFilter} onChange={(event) => setResultFilter(event.target.value as typeof resultFilter)}><option value="all">Tous</option><option value="alert">Dépassements</option><option value="normal">Conformes</option></select></label><div className="flex gap-2"><button type="button" aria-pressed={resultView === 'grouped'} className={resultView === 'grouped' ? primary : button} onClick={() => setResultView('grouped')}><LayoutGrid className="h-4 w-4" />Par événement</button><button type="button" aria-pressed={resultView === 'table'} className={resultView === 'table' ? primary : button} onClick={() => setResultView('table')}><Table2 className="h-4 w-4" />Tableau</button></div></div><ErrorBox error={linesError} retry={refresh} />{linesLoading ? <Loading /> : lines && (visibleLines.length ? resultView === 'table' ? <ConsumptionTable lines={visibleLines} /> : <div className="space-y-4">{groupedLines.map((group) => <div key={group.id} className="overflow-hidden rounded-xl border border-slate-200 dark:border-slate-800"><div className="flex items-start gap-2 bg-slate-50 dark:bg-slate-950 p-4"><MapPin className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" /><div><h4 className="text-sm font-semibold">{group.title}</h4><p className={muted}>Événement #{group.id} · {group.lines.length} relevé(s) sur cette page</p></div></div><ConsumptionTable lines={group.lines} /></div>)}</div> : <p className="py-4 text-sm text-slate-500">Aucun relevé correspondant sur cette page.</p>)}<Pagination data={lines} page={linePage} onPage={setLinePage} disabled={linesLoading} /></>}</div>
      </section>}

      <section className={panel} id="green-campus-alerts">
        <div className="border-b border-slate-200 dark:border-slate-800 px-6 py-4"><h3 className="flex items-center gap-2 font-display font-semibold"><AlertTriangle className="h-5 w-5 text-rose-500" />Alertes écologiques</h3><p className={`mt-1 ${muted}`}>Dépassements issus des bilans importés. Le traitement conserve l’historique de la consommation simulée.</p></div><div className="space-y-4 p-6"><div className="flex flex-wrap items-end gap-3"><div><Field label="Date du bilan"><input type="date" className={inputClass} value={alertDate} onChange={(event) => { setAlertDate(event.target.value); setAlertPage(0); }} /></Field></div><div><Field label="Statut"><select className={inputClass} value={alertStatus} onChange={(event) => { setAlertStatus(event.target.value as AlertStatus | ''); setAlertPage(0); }}><option value="">Tous</option><option value="OUVERTE">Ouverte</option><option value="TRAITEE">Traitée</option></select></Field></div><button type="button" className={button} onClick={() => { setAlertDate(''); setAlertStatus(''); setAlertPage(0); }}>Toutes les alertes</button></div><ErrorBox error={alertsError} retry={refresh} /><ErrorBox error={treatmentError} />{alertsLoading ? <Loading /> : alerts && (alerts.content.length ? <div className="space-y-3">{alerts.content.map((alert) => <article key={alert.id} className="rounded-xl border border-slate-200 dark:border-slate-800 p-4"><div className="flex flex-wrap items-start justify-between gap-3"><div><h4 className="text-sm font-semibold">{alert.equipementNom} <span className={muted}>#{alert.equipementId}</span></h4><p className={`mt-1 ${muted}`}>{formatLongFrDate(alert.date)} · événement #{alert.evenementId} · réservation #{alert.reservationId}</p><p className="mt-2 text-sm">Simulée : <strong>{formatKwh(alert.consommationSimuleeKwh)}</strong> · seuil : {formatKwh(alert.seuilNormalKwh)} · <span className="font-medium text-rose-600 dark:text-rose-400">+{formatKwh(alert.depassementKwh)}</span></p></div><span className={`rounded-full px-2.5 py-1 text-xs ${alert.statut === 'OUVERTE' ? 'bg-rose-100 text-rose-700 dark:bg-rose-950 dark:text-rose-300' : 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300'}`}>{alert.statut === 'OUVERTE' ? 'Ouverte' : 'Traitée'}</span></div><p className={`mt-2 break-all ${muted}`}>Alerte {alert.id} · bilan {alert.bilanId} · créée le {timestamp(alert.creeLe)}</p>{alert.statut === 'OUVERTE' ? <form className="mt-3 flex flex-col items-start gap-2 sm:flex-row sm:items-end" onSubmit={(event) => { event.preventDefault(); void treatAlert(alert); }}><div className="w-full flex-1"><Field label="Commentaire de traitement (facultatif, 1 000 caractères maximum)"><textarea className={inputClass} rows={2} maxLength={1000} disabled={!!pending} value={comments[alert.id] ?? ''} onChange={(event) => setComments((current) => ({ ...current, [alert.id]: event.target.value }))} /></Field></div><button type="submit" className={primary} disabled={!!pending}>{pending === `alert-${alert.id}` ? <Loader2 className="h-4 w-4 animate-spin" /> : <CheckCircle2 className="h-4 w-4" />}Traiter</button></form> : <div className="mt-3 rounded-lg bg-slate-50 dark:bg-slate-950 p-3 text-xs"><p className="break-all">Traitée le {timestamp(alert.traiteeLe)} par {alert.traiteePar || 'non renseigné'}.</p><p className="mt-1 whitespace-pre-wrap break-words">{alert.commentaire || 'Aucun commentaire.'}</p></div>}</article>)}</div> : <p className="py-4 text-sm text-slate-500">Aucune alerte pour ces critères.</p>)}<Pagination data={alerts} page={alertPage} onPage={setAlertPage} disabled={alertsLoading || !!pending} /></div>
      </section>

      <section className={panel}>
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 dark:border-slate-800 px-6 py-4"><div><h3 className="flex items-center gap-2 font-display font-semibold"><Settings2 className="h-5 w-5 text-emerald-600" />Profils des équipements</h3><p className={`mt-1 ${muted}`}>Seuil normal horaire par catégorie. Les bilans déjà importés conservent leurs seuils enregistrés.</p></div>{isAdmin && <button type="button" className={primary} disabled={!!pending} onClick={newProfile}><Plus className="h-4 w-4" />Nouveau profil</button>}</div>
        <div className="grid gap-6 p-6 lg:grid-cols-2"><div className="space-y-3"><ErrorBox error={profilesError} retry={refresh} />{profilesLoading ? <Loading /> : profiles && (profiles.length ? <div className="divide-y divide-slate-100 dark:divide-slate-800">{profiles.map((profile) => <div key={profile.id} className="py-3"><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="break-all text-sm font-semibold">{profile.categorie}</p><p className={`mt-1 ${muted}`}>{formatKwh(profile.seuilNormalKwhParHeure)} / heure</p></div><div className="flex gap-2"><button type="button" className={button} disabled={!!pending || profileLoading} onClick={() => void viewProfile(profile.categorie)}><Eye className="h-4 w-4" />{isAdmin ? 'Consulter / modifier' : 'Détail'}</button>{isAdmin && <button type="button" className={button} aria-label={`Supprimer le profil ${profile.categorie}`} disabled={!!pending || profileLoading} onClick={() => setDeleteCategory(profile.categorie)}><Trash2 className="h-4 w-4 text-rose-600" /></button>}</div></div>{deleteCategory === profile.categorie && <div className="mt-3 rounded-lg border border-rose-200 dark:border-rose-900 p-3 text-sm"><p>Supprimer le profil {profile.categorie} ? Les futurs imports utilisant cette catégorie nécessiteront un profil.</p><div className="mt-2 flex gap-2"><button type="button" className={button} disabled={!!pending} onClick={() => setDeleteCategory(null)}>Annuler</button><button type="button" className="rounded-lg bg-rose-700 px-3 py-2 text-xs text-white disabled:opacity-50" disabled={!!pending} onClick={() => void removeProfile(profile.categorie)}>{pending === 'profile-delete' ? 'Suppression…' : 'Supprimer'}</button></div></div>}</div>)}</div> : <p className="py-4 text-sm text-slate-500">Aucun profil configuré. Un profil est nécessaire pour chaque catégorie d’équipement utilisée.</p>)}</div>
          <div className="space-y-4 lg:border-l lg:border-slate-200 dark:lg:border-slate-800 lg:pl-6"><ErrorBox error={profileError} />{profileLoading ? <Loading /> : editingProfile ? <form onSubmit={(event) => void saveProfile(event)} className="space-y-4"><h4 className="text-sm font-semibold">{profileDetail ? `Profil ${profileDetail.categorie}` : 'Nouveau profil équipement'}</h4>{profileDetail && <p className={`break-all ${muted}`}>Identifiant : {profileDetail.id}</p>}<Field label="Catégorie (100 caractères maximum)"><input className={inputClass} maxLength={100} required value={profileCategory} disabled={!isAdmin || !!profileDetail || !!pending} onChange={(event) => setProfileCategory(event.target.value)} /></Field><Field label="Seuil normal (kWh par heure)"><input className={inputClass} inputMode="decimal" placeholder="Exemple : 0.125" required value={profileThreshold} disabled={!isAdmin || !!pending} onChange={(event) => setProfileThreshold(event.target.value)} /></Field>{isAdmin && <><p className={muted}>La catégorie est normalisée en majuscules et ne peut pas être renommée après création. Le seuil accepte 6 décimales maximum.</p><button type="submit" className={primary} disabled={!!pending}>{pending === 'profile-save' && <Loader2 className="h-4 w-4 animate-spin" />}{profileDetail ? 'Enregistrer le profil' : 'Créer le profil'}</button></>}</form> : <p className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-5 text-sm text-slate-500">Sélectionnez un profil pour consulter son seuil{isAdmin ? ' ou créez un nouveau profil.' : '.'}</p>}</div>
        </div>
      </section>
    </div>
  );
}
