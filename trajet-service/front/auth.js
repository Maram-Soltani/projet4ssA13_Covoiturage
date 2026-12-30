// Connexion Keycloak (Authorization Code + PKCE) pour le front Covoiturage
(() => {
    const KC = "http://localhost:8180/realms/covoiturage/protocol/openid-connect";
    const CLIENT = "covoiturage-front";
    const REDIRECT = "http://localhost:3005/";
    const realFetch = window.fetch.bind(window);

    const b64 = bytes => btoa(String.fromCharCode(...new Uint8Array(bytes)))
        .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
    const random = () => b64(crypto.getRandomValues(new Uint8Array(32)));
    const tokens = () => JSON.parse(sessionStorage.getItem("tokens") || "null");
    const claims = t => JSON.parse(new TextDecoder().decode(Uint8Array.from(
        atob(t.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")), c => c.charCodeAt(0))));

    // interface ajoutée dans l'en-tête
    const bar = document.createElement("p");
    const who = document.createElement("span");
    const button = document.createElement("button");
    bar.append(who, " ", button);
    document.querySelector("header").append(bar);

    function showUser() {
        const t = tokens();
        button.textContent = t ? "Se déconnecter" : "Se connecter";
        button.onclick = t ? logout : login;
        if (!t) { who.textContent = "Non connecté"; return; }
        const c = claims(t.access_token);
        const roles = (c.realm_access?.roles || [])
            .filter(r => ["ADMIN", "CONDUCTEUR", "PASSAGER"].includes(r));
        who.textContent = `${c.preferred_username} (${roles.join(", ")})`;
    }

    async function login() {
        const verifier = random(), state = random();
        sessionStorage.setItem("pkce", JSON.stringify({ verifier, state }));
        const hash = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
        location.href = `${KC}/auth?` + new URLSearchParams({
            client_id: CLIENT, redirect_uri: REDIRECT, response_type: "code", scope: "openid",
            state, code_challenge: b64(hash), code_challenge_method: "S256"
        });
    }

    function logout() {
        const id = tokens()?.id_token;
        sessionStorage.removeItem("tokens");
        location.href = `${KC}/logout?` + new URLSearchParams({
            client_id: CLIENT, post_logout_redirect_uri: REDIRECT, ...(id && { id_token_hint: id })
        });
    }

    async function askToken(params) {
        const r = await realFetch(`${KC}/token`, {
            method: "POST", body: new URLSearchParams({ client_id: CLIENT, ...params })
        });
        if (!r.ok) {
            sessionStorage.removeItem("tokens");
            showUser();
            return;
        }
        const t = await r.json();
        t.expires = Date.now() + (t.expires_in - 20) * 1000;
        sessionStorage.setItem("tokens", JSON.stringify(t));
    }

    async function start() {
        const q = new URLSearchParams(location.search);
        if (q.has("code")) {
            const saved = JSON.parse(sessionStorage.getItem("pkce") || "{}");
            history.replaceState(null, "", "/");
            if (q.get("state") === saved.state) {
                await askToken({ grant_type: "authorization_code", code: q.get("code"),
                    redirect_uri: REDIRECT, code_verifier: saved.verifier });
            }
        }
        showUser();
    }

    const ready = start().catch(showUser);
    let refreshing = null;

    // ajoute le jeton à tous les appels vers /api/
    window.fetch = async (url, options = {}) => {
        if (!String(url).startsWith("/api/")) return realFetch(url, options);
        await ready;
        if (tokens() && Date.now() > tokens().expires) {
            refreshing ??= askToken({ grant_type: "refresh_token", refresh_token: tokens().refresh_token })
                .finally(() => { refreshing = null; });
            await refreshing;
        }
        const headers = new Headers(options.headers);
        if (tokens()) headers.set("Authorization", "Bearer " + tokens().access_token);
        return realFetch(url, { ...options, headers });
    };
})();