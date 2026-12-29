import Keycloak from 'keycloak-js';
import type { User, UserRole } from '../types/campus';

export const AUTH_ROLES: UserRole[] = [
    'ADMIN', 'RESPONSABLE_MAINTENANCE', 'TECHNICIEN', 'RESPONSABLE_EVENEMENT',
    'GESTIONNAIRE_PARKING', 'GESTIONNAIRE_OBJETS_TROUVES', 'ETUDIANT',
];

export const keycloak = new Keycloak({
    url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
    realm: import.meta.env.VITE_KEYCLOAK_REALM || 'campus-fix',
    clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'campusfix-frontend',
});

let initialization: Promise<boolean> | undefined;

export function initializeAuth(): Promise<boolean> {
    initialization ??= new Promise<boolean>((resolve, reject) => {
        const timer = window.setTimeout(
            () =>
                reject(
                    new Error(
                        'Keycloak ne répond pas. Vérifiez le serveur et le client campusfix-frontend, puis réessayez.',
                    ),
                ),
            15000,
        );

        keycloak
            .init({
                onLoad: 'login-required',
                pkceMethod: 'S256',
                checkLoginIframe: false,
            })
            .then(resolve, reject)
            .finally(() => window.clearTimeout(timer));
    });

    return initialization;
}

export function readRoles(): UserRole[] {
    const assigned = keycloak.realmAccess?.roles || [];
    return AUTH_ROLES.filter((role) => assigned.includes(role));
}

export function readIdentity(): User {
    const claims = keycloak.tokenParsed || {};

    return {
        id: '',
        keycloakId: claims.sub,
        username: claims.preferred_username || '',
        prenom: claims.given_name || claims.preferred_username || '',
        nom: claims.family_name || '',
        email: claims.email || '',
        role: readRoles()[0] || 'SANS_ROLE',
        statut: 'Actif',
        telephone: '',
        departement: '',
    };
}

export async function getAccessToken(): Promise<string> {
    if (!keycloak.authenticated) {
        throw new Error('Connectez-vous avec Keycloak pour accéder à vos données.');
    }

    try {
        await keycloak.updateToken(30);
    } catch {
        keycloak.clearToken();
        throw new Error('Votre session a expiré. Reconnectez-vous.');
    }

    if (!keycloak.token) {
        throw new Error('Aucun jeton de session disponible.');
    }

    return keycloak.token;
}

export const login = () => keycloak.login({ redirectUri: window.location.origin + '/' });
export const logout = () => keycloak.logout({ redirectUri: window.location.origin + '/' });
export const register = () => keycloak.register({ redirectUri: window.location.origin + '/' });
export const openAccount = () => keycloak.accountManagement();