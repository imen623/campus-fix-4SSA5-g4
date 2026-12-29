# Changements nécessaires hors de lost-found

Ces changements n'ont **pas** été appliqués : ils concernent des dossiers gérés par d'autres membres de l'équipe.
Les numéros de ligne correspondent au commit `4f8f4be`. Dans les diffs, `@@ -14,…` donne la ligne d'origine,
`-` une ligne à retirer et `+` une ligne à ajouter.

| # | Fichier | Ligne | Changement | Nécessité |
|---|---------|-------|------------|-----------|
| 1 | `Frontend/src/lib/api.ts` | 14 | Autoriser le chemin `/lost-found/` | Obligatoire pour l'interface |
| 2 | `Frontend/src/types/campus.ts` | 223 | Ajouter les statuts `Fermé` et `Archivé` | Obligatoire pour l'interface |
| 3 | `Frontend/src/lib/lostFoundApi.ts` | nouveau | Appels HTTP et conversion des libellés | Obligatoire pour l'interface |
| 4 | `Frontend/src/components/modules/LostFoundModule.tsx` | voir diff | Remplacer les données locales par l'API | Obligatoire pour l'interface |
| 5 | `Backend/campus-fix/microservices/Gateway/.../config/SecurityConfig.java` | après 22 | Rendre Swagger public | Conseillé |
| 6 | `Backend/campus-fix/microservices/user/.../control/UserRestController.java` | 49 | Autoriser le gestionnaire à lire un compte | Conseillé |

Vérifications faites sur une copie : les changements 1 à 4 passent `tsc --noEmit` et les tests `vitest` existants,
mais n'ont pas été essayés dans un navigateur. Le changement 5 a été compilé et testé avec la Gateway. Le changement 6
n'a pas été testé.

`Frontend/src/context/CampusContext.tsx` n'a pas besoin d'être modifié : le module charge lui-même ses données. Les entrées
`lostItems` et `lostClaims` de la ligne 218 deviennent simplement inutilisées.

## 1. `Frontend/src/lib/api.ts`, ligne 14

Sans ce changement, tout appel à lost-found échoue avec « Chemin de service non autorisé. »

```diff
diff --git a/Frontend/src/lib/api.ts b/Frontend/src/lib/api.ts
index 748950c..a7fc493 100644
--- a/Frontend/src/lib/api.ts
+++ b/Frontend/src/lib/api.ts
@@ -12,5 +12,5 @@ const baseUrl = (import.meta.env.VITE_API_BASE_URL || '/backend').replace(/\/$/,
 
 function apiUrl(path: string): string {
-  if (!/^\/(intervention|user|greencampus)\//.test(path)) {
+  if (!/^\/(intervention|user|greencampus|lost-found)\//.test(path)) {
     throw new Error('Chemin de service non autorisé.');
   }
```

## 2. `Frontend/src/types/campus.ts`, ligne 223

```diff
diff --git a/Frontend/src/types/campus.ts b/Frontend/src/types/campus.ts
index 4b06ea6..657a317 100644
--- a/Frontend/src/types/campus.ts
+++ b/Frontend/src/types/campus.ts
@@ -221,5 +221,5 @@ export interface PresenceLigne {
 
 export type LostType = 'Perdu' | 'Trouvé';
-export type LostItemStatus = 'En recherche' | 'Disponible' | 'Réclamé' | 'Restitué';
+export type LostItemStatus = 'En recherche' | 'Disponible' | 'Réclamé' | 'Restitué' | 'Fermé' | 'Archivé';
 export type ClaimStatus = 'En attente' | 'Acceptée' | 'Rejetée';
 
```

## 3. `Frontend/src/lib/lostFoundApi.ts` (nouveau fichier)

| Libellé affiché | Valeur de l'API |
|-----------------|-----------------|
| Perdu / Trouvé | `PERDU` / `TROUVE` |
| En recherche | `PERDU` + `EN_ATTENTE` |
| Disponible | `TROUVE` + `EN_ATTENTE`, sans réclamation |
| Réclamé | `TROUVE` + `EN_ATTENTE`, avec au moins une réclamation |
| Restitué / Fermé / Archivé | `RESOLU` / `FERME` / `ARCHIVE` |

```ts
import { LostClaim, LostItem, LostItemStatus } from '../types/campus';
import { apiRequest } from './api';

export const LOST_CATEGORIES: Record<string, string> = {
  ELECTRONIQUE: 'Électronique', DOCUMENT: 'Document', VETEMENT: 'Vêtement', CLE: 'Clés',
  SAC: 'Sac', BIJOU: 'Bijou', LIVRE: 'Livre', AUTRE: 'Autre',
};

type DeclarationStatut = 'EN_ATTENTE' | 'RESOLU' | 'FERME' | 'ARCHIVE';
interface Declaration {
  id: number; titre: string; description?: string; categorie: string; typeDeclaration: 'PERDU' | 'TROUVE';
  statut: DeclarationStatut; userId: number; salleId?: number; eventId?: number; lieu?: string;
  dateEvenement?: string; imageUrl?: string; nbReclamations: number;
}
interface Reclamation {
  id: number; declarationId: number; userId: number; message?: string;
  statut: 'EN_ATTENTE' | 'ACCEPTEE' | 'REJETEE'; dateReclamation: string;
}
export type LostItemInput = Omit<LostItem, 'id' | 'auteurId' | 'statut'>;

const claimStatus = { EN_ATTENTE: 'En attente', ACCEPTEE: 'Acceptée', REJETEE: 'Rejetée' } as const;

function itemStatus(item: Declaration): LostItemStatus {
  if (item.statut === 'RESOLU') return 'Restitué';
  if (item.statut === 'FERME') return 'Fermé';
  if (item.statut === 'ARCHIVE') return 'Archivé';
  if (item.typeDeclaration === 'PERDU') return 'En recherche';
  return item.nbReclamations > 0 ? 'Réclamé' : 'Disponible';
}

function toStatut(status: LostItemStatus): DeclarationStatut {
  if (status === 'Restitué') return 'RESOLU';
  if (status === 'Fermé') return 'FERME';
  return status === 'Archivé' ? 'ARCHIVE' : 'EN_ATTENTE';
}

const toItem = (item: Declaration): LostItem => ({
  id: String(item.id), titre: item.titre, description: item.description || '',
  categorie: LOST_CATEGORIES[item.categorie] || item.categorie,
  typeDeclaration: item.typeDeclaration === 'PERDU' ? 'Perdu' : 'Trouvé',
  lieu: item.lieu || '', date: item.dateEvenement || '',
  resourceId: item.salleId ? String(item.salleId) : undefined,
  eventId: item.eventId ? String(item.eventId) : undefined,
  image: item.imageUrl, auteurId: String(item.userId), statut: itemStatus(item),
});

const toClaim = (claim: Reclamation): LostClaim => ({
  id: String(claim.id), itemId: String(claim.declarationId), userId: String(claim.userId),
  message: claim.message || '', date: claim.dateReclamation.slice(0, 10), statut: claimStatus[claim.statut],
});

// L'auteur n'est pas envoyé : le service le déduit du jeton.
const toBody = (item: LostItemInput) => ({
  titre: item.titre, description: item.description,
  categorie: Object.keys(LOST_CATEGORIES).find((key) => LOST_CATEGORIES[key] === item.categorie) || 'AUTRE',
  typeDeclaration: item.typeDeclaration === 'Perdu' ? 'PERDU' : 'TROUVE',
  lieu: item.lieu, dateEvenement: item.date || null, imageUrl: item.image,
  salleId: item.resourceId ? Number(item.resourceId) : null,
  eventId: item.eventId ? Number(item.eventId) : null,
});

const api = '/lost-found/api';

/** Un gestionnaire reçoit toutes les réclamations, les autres uniquement les leurs. */
export async function loadLostFound(userId: string, isManager: boolean) {
  const page = await apiRequest<{ content: Declaration[] }>(api + '/declarations?size=200&sort=createdAt,desc');
  const claims = isManager
    ? (await Promise.all(page.content.filter((item) => item.nbReclamations > 0)
        .map((item) => apiRequest<Reclamation[]>(`${api}/declarations/${item.id}/reclamations`)))).flat()
    : /^\d+$/.test(userId) ? await apiRequest<Reclamation[]>(`${api}/users/${userId}/reclamations`) : [];
  return { items: page.content.map(toItem), claims: claims.map(toClaim) };
}

export const createLostItem = (item: LostItemInput) =>
  apiRequest<Declaration>(api + '/declarations', { method: 'POST', body: toBody(item) });

export const updateLostItem = (id: string, item: LostItemInput) =>
  apiRequest<Declaration>(`${api}/declarations/${id}`, { method: 'PUT', body: toBody(item) });

export const updateLostItemStatus = (id: string, status: LostItemStatus) =>
  apiRequest<Declaration>(`${api}/declarations/${id}/statut`, { method: 'PATCH', body: { statut: toStatut(status) } });

export const deleteLostItem = (id: string) =>
  apiRequest<void>(`${api}/declarations/${id}`, { method: 'DELETE' });

export const createLostClaim = (itemId: string, message: string) =>
  apiRequest<Reclamation>(api + '/reclamations', { method: 'POST', body: { declarationId: Number(itemId), message } });

export const processLostClaim = (id: string, accepted: boolean) =>
  apiRequest<Reclamation>(`${api}/reclamations/${id}/statut`, {
    method: 'PATCH', body: { statut: accepted ? 'ACCEPTEE' : 'REJETEE' },
  });
```

## 4. `Frontend/src/components/modules/LostFoundModule.tsx`

```diff
diff --git a/Frontend/src/components/modules/LostFoundModule.tsx b/Frontend/src/components/modules/LostFoundModule.tsx
index 4aff8aa..d615ee0 100644
--- a/Frontend/src/components/modules/LostFoundModule.tsx
+++ b/Frontend/src/components/modules/LostFoundModule.tsx
@@ -1,5 +1,15 @@
-import React, { useEffect, useState } from 'react';
+import React, { useCallback, useEffect, useState } from 'react';
 import { ArrowLeft, Check, Pencil, Plus, Trash2, X } from 'lucide-react';
 import { useCampus } from '../../context/CampusContext';
+import {
+  LOST_CATEGORIES,
+  createLostClaim,
+  createLostItem,
+  deleteLostItem as removeLostItem,
+  loadLostFound,
+  processLostClaim,
+  updateLostItem,
+  updateLostItemStatus,
+} from '../../lib/lostFoundApi';
 import { LostClaim, LostItem, LostItemStatus, LostType } from '../../types/campus';
 import {
@@ -28,8 +38,4 @@ export function LostFoundModule() {
     resources,
     events,
-    lostItems,
-    setLostItems,
-    lostClaims,
-    setLostClaims,
     getUserName,
     getResourceName,
@@ -43,4 +49,35 @@ export function LostFoundModule() {
   const isLostManager = role === 'GESTIONNAIRE_OBJETS_TROUVES' || role === 'ADMIN';
 
+  const [lostItems, setLostItems] = useState<LostItem[]>([]);
+  const [lostClaims, setLostClaims] = useState<LostClaim[]>([]);
+
+  const reload = useCallback(async () => {
+    try {
+      const data = await loadLostFound(currentUser.id, isLostManager);
+      setLostItems(data.items);
+      setLostClaims(data.claims);
+    } catch (error) {
+      showToast('error', error instanceof Error ? error.message : 'Le service ne répond pas.');
+    }
+  }, [currentUser.id, isLostManager, showToast]);
+
+  useEffect(() => {
+    void reload();
+  }, [reload]);
+
+  // Exécute l'appel, recharge les données et affiche le message d'erreur renvoyé par le service.
+  const run = async (action: () => Promise<unknown>, success: string) => {
+    try {
+      await action();
+      showToast('success', success);
+      return true;
+    } catch (error) {
+      showToast('error', error instanceof Error ? error.message : 'Le service ne répond pas.');
+      return false;
+    } finally {
+      await reload();
+    }
+  };
+
   const [activeTab, setActiveTab] = useState<string>('catalog');
   const [selectedItem, setSelectedItem] = useState<LostItem | null>(null);
@@ -67,5 +104,5 @@ export function LostFoundModule() {
     titre: '',
     description: '',
-    categorie: 'Informatique',
+    categorie: LOST_CATEGORIES.AUTRE,
     typeDeclaration: 'Perdu' as LostType,
     lieu: '',
@@ -83,5 +120,5 @@ export function LostFoundModule() {
   const categories = Array.from(new Set(lostItems.map((i) => i.categorie)));
   const locations = Array.from(new Set(lostItems.map((i) => i.lieu)));
-  const statuses: LostItemStatus[] = ['En recherche', 'Disponible', 'Réclamé', 'Restitué'];
+  const statuses: LostItemStatus[] = ['En recherche', 'Disponible', 'Réclamé', 'Restitué', 'Fermé', 'Archivé'];
 
   const tabs = [
@@ -129,5 +166,5 @@ export function LostFoundModule() {
       titre: '',
       description: '',
-      categorie: 'Effets personnels',
+      categorie: LOST_CATEGORIES.AUTRE,
       typeDeclaration: isLostManager ? 'Trouvé' : 'Perdu',
       lieu: '',
@@ -158,5 +195,5 @@ export function LostFoundModule() {
   };
 
-  const handleSaveItem = (e: React.FormEvent) => {
+  const handleSaveItem = async (e: React.FormEvent) => {
     e.preventDefault();
     if (!itemForm.titre.trim() || !itemForm.lieu.trim()) {
@@ -164,27 +201,14 @@ export function LostFoundModule() {
       return;
     }
-    const payload = {
-      ...itemForm,
-      resourceId: itemForm.resourceId || undefined,
-      eventId: itemForm.eventId || undefined,
-    };
-    if (editingItem) {
-      setLostItems((prev) =>
-        prev.map((x) => (x.id === editingItem.id ? { ...x, ...payload } : x))
-      );
-      showToast('success', 'Déclaration mise à jour.');
-    } else {
-      const created: LostItem = {
-        id: `obj-${Date.now()}`,
-        ...payload,
-        auteurId: currentUser.id,
-      };
-      setLostItems((prev) => [created, ...prev]);
-      showToast('success', 'Déclaration enregistrée.');
-    }
-    setItemFormOpen(false);
+    const saved = editingItem
+      ? await run(async () => {
+          await updateLostItem(editingItem.id, itemForm);
+          if (itemForm.statut !== editingItem.statut) await updateLostItemStatus(editingItem.id, itemForm.statut);
+        }, 'Déclaration mise à jour.')
+      : await run(() => createLostItem(itemForm), 'Déclaration enregistrée.');
+    if (saved) setItemFormOpen(false);
   };
 
-  const handleSubmitClaim = (e: React.FormEvent) => {
+  const handleSubmitClaim = async (e: React.FormEvent) => {
     e.preventDefault();
     if (!claimItem || !claimMessage.trim()) {
@@ -192,33 +216,18 @@ export function LostFoundModule() {
       return;
     }
-    const newClaim: LostClaim = {
-      id: `clm-${Date.now()}`,
-      itemId: claimItem.id,
-      userId: currentUser.id,
-      message: claimMessage.trim(),
-      date: '2026-12-05',
-      statut: 'En attente',
-    };
-    setLostClaims((prev) => [newClaim, ...prev]);
-    setLostItems((prev) =>
-      prev.map((x) => (x.id === claimItem.id && x.statut === 'Disponible' ? { ...x, statut: 'Réclamé' } : x))
+    const sent = await run(
+      () => createLostClaim(claimItem.id, claimMessage.trim()),
+      'Votre réclamation a été transmise au service des objets trouvés.'
     );
-    setClaimItem(null);
-    setClaimMessage('');
-    showToast('success', 'Votre réclamation a été transmise au service des objets trouvés.');
-  };
-
-  const handleProcessClaim = (claim: LostClaim, decision: 'Acceptée' | 'Rejetée') => {
-    setLostClaims((prev) =>
-      prev.map((c) => (c.id === claim.id ? { ...c, statut: decision } : c))
-    );
-    if (decision === 'Acceptée') {
-      setLostItems((prev) =>
-        prev.map((i) => (i.id === claim.itemId ? { ...i, statut: 'Restitué' } : i))
-      );
+    if (sent) {
+      setClaimItem(null);
+      setClaimMessage('');
+      setSelectedItem(null);
     }
-    showToast('success', `Réclamation ${decision.toLowerCase()}.`);
   };
 
+  const handleProcessClaim = (claim: LostClaim, decision: 'Acceptée' | 'Rejetée') =>
+    run(() => processLostClaim(claim.id, decision === 'Acceptée'), `Réclamation ${decision.toLowerCase()}.`);
+
   // Fiche déclaration
   if (selectedItem) {
@@ -290,5 +299,6 @@ export function LostFoundModule() {
             </div>
 
-            {selectedItem.statut !== 'Restitué' && (
+            {(selectedItem.statut === 'Disponible' || selectedItem.statut === 'Réclamé') &&
+              selectedItem.auteurId !== currentUser.id && (
               <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex justify-end">
                 <button
@@ -618,10 +628,15 @@ export function LostFoundModule() {
             </Field>
             <Field label="Catégorie" required>
-              <input
-                type="text"
+              <select
                 value={itemForm.categorie}
                 onChange={(e) => setItemForm({ ...itemForm, categorie: e.target.value })}
                 className={inputCls}
-              />
+              >
+                {Object.values(LOST_CATEGORIES).map((c) => (
+                  <option key={c} value={c}>
+                    {c}
+                  </option>
+                ))}
+              </select>
             </Field>
           </div>
@@ -767,6 +782,5 @@ export function LostFoundModule() {
         onConfirm={() => {
           if (deleteItem) {
-            setLostItems((prev) => prev.filter((i) => i.id !== deleteItem.id));
-            showToast('success', 'Déclaration supprimée.');
+            void run(() => removeLostItem(deleteItem.id), 'Déclaration supprimée.');
           }
         }}
```

## 5. `Backend/campus-fix/microservices/Gateway/src/main/java/tn/esprit/campusfix/gateway/config/SecurityConfig.java`, après la ligne 22

Aujourd'hui, `http://localhost:8089/swagger-ui.html` renvoie 401 dans un navigateur, faute de JWT. Les API restent protégées.

```diff
diff --git a/Backend/campus-fix/microservices/Gateway/src/main/java/tn/esprit/campusfix/gateway/config/SecurityConfig.java b/Backend/campus-fix/microservices/Gateway/src/main/java/tn/esprit/campusfix/gateway/config/SecurityConfig.java
index ae22da2..63a928c 100644
--- a/Backend/campus-fix/microservices/Gateway/src/main/java/tn/esprit/campusfix/gateway/config/SecurityConfig.java
+++ b/Backend/campus-fix/microservices/Gateway/src/main/java/tn/esprit/campusfix/gateway/config/SecurityConfig.java
@@ -21,4 +21,7 @@ public class SecurityConfig {
                         .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                         .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
+                        // Portail Swagger unifie et documentation OpenAPI de chaque service, sans les API.
+                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
+                                "/*/v3/api-docs", "/*/v3/api-docs/**").permitAll()
                         .anyRequest().authenticated())
                 .oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()))
```

## 6. `Backend/campus-fix/microservices/user/src/main/java/tn/esprit/campusfix/user/control/UserRestController.java`, ligne 49

lost-found transmet le jeton de l'appelant au service User. Or `GESTIONNAIRE_OBJETS_TROUVES` n'a pas le droit de lire
le compte d'un autre utilisateur : les noms et emails des réclamants restent donc vides (`null`) pour ce rôle.

```diff
diff --git a/Backend/campus-fix/microservices/user/src/main/java/tn/esprit/campusfix/user/control/UserRestController.java b/Backend/campus-fix/microservices/user/src/main/java/tn/esprit/campusfix/user/control/UserRestController.java
index 0fd033d..43923ba 100644
--- a/Backend/campus-fix/microservices/user/src/main/java/tn/esprit/campusfix/user/control/UserRestController.java
+++ b/Backend/campus-fix/microservices/user/src/main/java/tn/esprit/campusfix/user/control/UserRestController.java
@@ -47,5 +47,5 @@ public class UserRestController {
 
     @GetMapping("/{id}")
-    @PreAuthorize("hasAnyRole('ADMIN','TECHNICIEN','RESPONSABLE_MAINTENANCE') or @userAccess.isOwner(#id, authentication)")
+    @PreAuthorize("hasAnyRole('ADMIN','TECHNICIEN','RESPONSABLE_MAINTENANCE','GESTIONNAIRE_OBJETS_TROUVES') or @userAccess.isOwner(#id, authentication)")
     @Operation(summary = "Consulter un utilisateur")
     @ApiResponse(responseCode = "200", description = "Utilisateur trouvé")
```

## Service Notification

Aucun service du dépôt ne consomme les événements publiés par lost-found. Le futur consommateur devra lier sa file à
l'exchange topic `campusfix.events` avec la clé `lostfound.#`. Le format des messages est décrit dans le `README.md`.
