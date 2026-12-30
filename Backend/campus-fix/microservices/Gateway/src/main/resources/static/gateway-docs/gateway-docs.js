(() => {
  'use strict';

  const apiPrefixes = ['/user/', '/intervention/', '/greencampus/', '/event/',
    '/maintenance/', '/room-resource/', '/lost-found/', '/api/lost-found/', '/training-workshop/'];
  const loginUrl = '/oauth2/authorization/keycloak';
  const errorBox = document.getElementById('gateway-error');

  async function readSession() {
    const response = await fetch('/gateway-docs/session', {
      credentials: 'same-origin',
      cache: 'no-store',
      headers: { Accept: 'application/json' },
    });
    if (response.status === 401) {
      window.location.assign(loginUrl);
      throw new Error('Votre session a expiré. Reconnexion à Keycloak…');
    }
    if (!response.ok) throw new Error('La session Keycloak ne peut pas être chargée.');
    return response.json();
  }

  function showError(error) {
    errorBox.textContent = error instanceof Error ? error.message : 'Chargement impossible.';
    errorBox.hidden = false;
  }

  async function secureRequest(request) {
    const url = new URL(request.url, window.location.origin);
    if (url.origin !== window.location.origin) {
      throw new Error('Cette requête doit utiliser une URL de la Gateway.');
    }
    const documentation = /(?:^|\/)v3\/api-docs(?:\/|$)/.test(url.pathname);
    if (apiPrefixes.some(prefix => url.pathname.startsWith(prefix))) {
      request.headers = request.headers || {};
      const authorizationKeys = Object.keys(request.headers).filter(key => key.toLowerCase() === 'authorization');
      if (documentation) {
        // The Gateway session grants access to the full API documentation.
        // Keep the execution token out of schema requests so roles do not hide routes.
        await readSession();
        authorizationKeys.forEach(key => { delete request.headers[key]; });
        request.credentials = 'same-origin';
      } else if (!document.getElementById('send-session-token').checked) {
        authorizationKeys.forEach(key => { delete request.headers[key]; });
      } else if (authorizationKeys.length === 0) {
        const session = await readSession();
        request.headers.Authorization = 'Bearer ' + session.accessToken;
      }
    }
    return request;
  }

  document.getElementById('gateway-logout').addEventListener('click', async () => {
    try {
      const session = await readSession();
      const form = document.createElement('form');
      form.method = 'POST';
      form.action = '/logout';
      const token = document.createElement('input');
      token.type = 'hidden';
      token.name = session.csrfParameterName;
      token.value = session.csrfToken;
      form.appendChild(token);
      document.body.appendChild(form);
      form.submit();
    } catch (error) {
      showError(error);
    }
  });

  async function initialize() {
    const session = await readSession();
    document.getElementById('gateway-account').textContent = 'Connecté : ' + session.username;
    const response = await fetch('/v3/api-docs/swagger-config', {
      credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'application/json' },
    });
    if (!response.ok) throw new Error('La configuration Swagger ne peut pas être chargée.');
    const config = await response.json();
    window.ui = SwaggerUIBundle({
      ...config,
      dom_id: '#swagger-ui',
      presets: [SwaggerUIBundle.presets.apis, SwaggerUIStandalonePreset],
      layout: 'StandaloneLayout',
      persistAuthorization: false,
      validatorUrl: null,
      requestInterceptor: secureRequest,
    });
  }

  initialize().catch(showError);
})();
