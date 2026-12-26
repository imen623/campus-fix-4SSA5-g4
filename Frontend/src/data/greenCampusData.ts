/** Calendar dates use the backend business timezone, Africa/Tunis. */
export function getRelativeISODate(daysAgo: number): string {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Africa/Tunis', year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts(new Date());
  const part = (type: string) => parts.find((entry) => entry.type === type)?.value ?? '';
  const day = new Date(`${part('year')}-${part('month')}-${part('day')}T12:00:00Z`);
  day.setUTCDate(day.getUTCDate() - daysAgo);
  return day.toISOString().slice(0, 10);
}

export function formatShortFrDate(iso: string): string {
  const [, month, day] = iso.split('-');
  return month && day ? `${day}/${month}` : iso;
}

export function formatLongFrDate(iso: string): string {
  const date = new Date(`${iso}T12:00:00Z`);
  if (Number.isNaN(date.valueOf())) return iso;
  return date.toLocaleDateString('fr-FR', {
    timeZone: 'Africa/Tunis', weekday: 'long', day: 'numeric', month: 'long', year: 'numeric',
  });
}

export function formatKwh(value: number): string {
  return `${value.toLocaleString('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 6 })} kWh`;
}

export function downloadCsvFile(filename: string, content: Blob): void {
  const url = URL.createObjectURL(content);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export const GREEN_CSV_HEADER = 'date,evenementId,reservationId,equipementId,categorie,debut,fin,dureeHeures,consommationSimuleeKwh,seuilNormalKwh,origine';
export const GREEN_CSV_MAX_BYTES = 2 * 1024 * 1024;

export function isCalendarDate(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const parsed = new Date(`${value}T12:00:00Z`);
  return Number.isFinite(parsed.valueOf()) && parsed.toISOString().slice(0, 10) === value;
}

export function validatePastDate(value: string): void {
  if (!isCalendarDate(value) || value >= getRelativeISODate(0)) {
    throw new Error('Choisissez une date strictement antérieure à aujourd’hui (Africa/Tunis).');
  }
}

/** Parse RFC 4180 for upload validation only. Analysis and persistence belong to the server. */
function parseCsv(text: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = '';
  let quoted = false;
  let closed = false;
  for (let i = 0; i < text.length; i += 1) {
    const char = text[i];
    if (quoted) {
      if (char === '"' && text[i + 1] === '"') { cell += '"'; i += 1; }
      else if (char === '"') { quoted = false; closed = true; }
      else cell += char;
      continue;
    }
    if (char === '"' && !cell && !closed) { quoted = true; continue; }
    if (char === ',') { row.push(cell); cell = ''; closed = false; continue; }
    if (char === '\n' || char === '\r') {
      if (char === '\r' && text[i + 1] === '\n') i += 1;
      row.push(cell); rows.push(row); row = []; cell = ''; closed = false;
      if (rows.length > 10001) throw new Error('Le CSV dépasse la limite de 10 000 relevés.');
      continue;
    }
    if (closed || char === '"') throw new Error('CSV mal formé : vérifiez les guillemets et les virgules.');
    cell += char;
  }
  if (quoted) throw new Error('CSV mal formé : guillemet non fermé.');
  if (cell || row.length || closed) { row.push(cell); rows.push(row); }
  return rows;
}

export async function validateConsumptionFile(file: File, date: string): Promise<{ text: string; rowCount: number }> {
  validatePastDate(date);
  if (!/\.csv$/i.test(file.name)) throw new Error('Sélectionnez un fichier .csv.');
  if (!file.size) throw new Error('Le fichier CSV est vide.');
  if (file.size > GREEN_CSV_MAX_BYTES) throw new Error('Le fichier CSV doit faire au maximum 2 Mo.');
  let text: string;
  try {
    text = new TextDecoder('utf-8', { fatal: true }).decode(await file.arrayBuffer()).replace(/^\uFEFF/, '');
  } catch {
    throw new Error('Le fichier doit être encodé en UTF-8.');
  }
  const rows = parseCsv(text);
  if (rows[0]?.join(',') !== GREEN_CSV_HEADER || rows[0]?.length !== 11) {
    throw new Error(`En-tête CSV incorrect. Colonnes attendues : ${GREEN_CSV_HEADER}`);
  }
  if (rows.length - 1 > 10000) throw new Error('Le CSV dépasse la limite de 10 000 relevés.');
  const keys = new Set<string>();
  const numeric = /^[0-9]{1,12}(?:\.[0-9]{1,6})?$/;
  const dateTime = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d{1,9})?)?$/;
  rows.slice(1).forEach((row, index) => {
    const line = index + 2;
    if (row.length !== 11) throw new Error(`Ligne ${line} : 11 colonnes séparées par des virgules sont attendues.`);
    if (row[0] !== date) throw new Error(`Ligne ${line} : la date doit être ${date}.`);
    if (!row.slice(1, 4).every((value) => /^[1-9][0-9]{0,18}$/.test(value) && BigInt(value) <= 9223372036854775807n)) {
      throw new Error(`Ligne ${line} : les identifiants doivent être des entiers positifs.`);
    }
    const key = `${row[2]}:${row[3]}`;
    if (keys.has(key)) throw new Error(`Ligne ${line} : équipement dupliqué pour cette réservation.`);
    keys.add(key);
    const rawCategory = row[4];
    const category = rawCategory.startsWith("'") && rawCategory.length > 1 && "=+-@'\t\r\n".includes(rawCategory[1])
      ? rawCategory.slice(1) : rawCategory;
    if (!category.trim() || category.length > 100 || /[\u0000-\u001F\u007F-\u009F]/.test(category)) {
      throw new Error(`Ligne ${line} : catégorie invalide.`);
    }
    if (!row.slice(5, 7).every((value) => dateTime.test(value) && isCalendarDate(value.slice(0, 10)) && Number.isFinite(new Date(value).valueOf())) || new Date(row[6]) <= new Date(row[5])) {
      throw new Error(`Ligne ${line} : intervalle ISO invalide.`);
    }
    if (!row.slice(7, 10).every((value) => numeric.test(value)) || Number(row[7]) <= 0 || Number(row[9]) <= 0 || row[10] !== 'SIMULEE') {
      throw new Error(`Ligne ${line} : durée et seuil positifs, nombres avec point (6 décimales maximum) et origine SIMULEE attendus.`);
    }
  });
  return { text, rowCount: rows.length - 1 };
}


