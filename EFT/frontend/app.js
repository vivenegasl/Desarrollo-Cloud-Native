// Configuración MSAL para Azure AD B2C (Tenant: victorlindzay)
const msalConfig = {
    auth: {
        clientId: "59dbb82f-4bd4-4230-a236-7613abcfdd45",
        authority: "https://victorlindzay.b2clogin.com/victorlindzay.onmicrosoft.com/B2C_1_susi",
        knownAuthorities: ["victorlindzay.b2clogin.com"],
        redirectUri: window.location.origin
    },
    cache: {
        cacheLocation: "sessionStorage",
        storeAuthStateInCookie: false
    }
};

let msalApp = null;
let msalInitError = null;
try {
    if (typeof msal === "undefined") {
        throw new Error("Librería MSAL no cargada.");
    }
    msalApp = new msal.PublicClientApplication(msalConfig);
    msalApp.handleRedirectPromise().then(async resp => {
        if (resp && resp.idToken) {
            const token = resp.accessToken || resp.idToken;
            setToken(token, resp.account?.username || "Usuario Azure AD B2C");
            logJson({ azureB2CAuth: "OK", account: resp.account?.username, claims: decodeJwtPayload(token) });
        } else {
            const accounts = msalApp.getAllAccounts();
            if (accounts.length > 0) {
                try {
                    const silent = await msalApp.acquireTokenSilent({ scopes: ["openid", "profile"], account: accounts[0] });
                    const token = silent.accessToken || silent.idToken;
                    setToken(token, accounts[0].username || "Usuario Azure AD B2C");
                } catch (silentErr) {
                    document.getElementById("authStatus").innerText = "Sesión B2C detectada (re-autenticar): " + accounts[0].username;
                    document.getElementById("btnLogout").style.display = "inline-block";
                }
            }
        }
    }).catch(err => logJson({ msalError: err.message }));
} catch (e) {
    msalInitError = e.message;
    console.warn("MSAL no disponible:", e);
}

function decodeJwtPayload(token) {
    try {
        const base64Url = token.split('.')[1];
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
        return JSON.parse(decodeURIComponent(atob(base64).split('').map(c =>
            '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)).join('')));
    } catch {
        return {};
    }
}

function getBaseUrl() {
    return document.getElementById("bffBaseUrl").value.replace(/\/$/, "");
}

function getToken() {
    return document.getElementById("jwtTokenInput").value.trim();
}

function setToken(token, label) {
    document.getElementById("jwtTokenInput").value = token;
    document.getElementById("authStatus").innerText = "Autenticado IDaaS: " + label;
    document.getElementById("btnLogout").style.display = "inline-block";
}

function loginAzureB2C() {
    if (!msalApp) {
        alert("MSAL no pudo inicializarse (" + (msalInitError || "usa HTTPS en https://54.163.222.236") + "). También puedes pegar el JWT manual abajo.");
        return;
    }
    msalApp.loginRedirect({ scopes: ["openid", "profile"] }).catch(err => {
        logJson({ msalLoginError: err.message });
        alert("Error iniciando Azure AD B2C: " + err.message);
    });
}

function logoutB2C() {
    sessionStorage.clear();
    document.getElementById("jwtTokenInput").value = "";
    document.getElementById("authStatus").innerText = "Estado IDaaS: No autenticado";
    if (msalApp && msalApp.getAllAccounts().length > 0) {
        msalApp.logoutRedirect();
    }
}

async function loginQuickToken(role) {
    try {
        const res = await fetch(`${getBaseUrl()}/api/bff/auth/mock-token?role=${role}`, { method: "POST" });
        const data = await res.json();
        setToken(data.access_token, `Prueba (${role})`);
        logJson(data);
        loadEvents();
    } catch (e) {
        logJson({ error: "Error conectando al BFF: " + e.message });
    }
}

async function apiFetch(path, options = {}) {
    const token = getToken();
    const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
    if (token) headers["Authorization"] = `Bearer ${token}`;

    const res = await fetch(`${getBaseUrl()}${path}`, { ...options, headers });
    const text = await res.text();
    let json;
    try { json = JSON.parse(text); } catch { json = { raw: text }; }
    if (!res.ok) {
        logJson({ httpStatus: res.status, error: json });
        throw new Error(`HTTP ${res.status}`);
    }
    return json;
}

async function loadEvents() {
    const events = await apiFetch("/api/bff/events");
    logJson(events);
    const container = document.getElementById("eventsContainer");
    container.innerHTML = "";
    events.forEach(ev => {
        const div = document.createElement("div");
        div.className = "event-item";
        div.innerHTML = `
            <div>
                <strong>${ev.name}</strong> <small style="color:#60a5fa;">(${ev.eventCode})</small><br>
                <small style="color:#94a3b8;">📍 ${ev.venue} | 🗓️ ${ev.eventDate} | Cupos: ${ev.availableCapacity}</small>
            </div>
            <div style="font-weight:700; color:#10b981;">$${Number(ev.basePrice).toLocaleString()}</div>
        `;
        div.onclick = () => selectEvent(ev.eventCode, div);
        container.appendChild(div);
    });
}

function selectEvent(eventCode, element) {
    document.querySelectorAll(".event-item").forEach(el => el.classList.remove("selected"));
    element.classList.add("selected");
    document.getElementById("selectedEventCode").value = eventCode;
    calculateSummary();
}

async function createEvent() {
    const payload = {
        eventCode: document.getElementById("newEventCode").value,
        name: document.getElementById("newEventName").value,
        description: "Evento agregado desde Frontend EFT",
        venue: document.getElementById("newEventVenue").value,
        eventDate: document.getElementById("newEventDate").value + ":00",
        basePrice: Number(document.getElementById("newEventPrice").value),
        totalCapacity: Number(document.getElementById("newEventCapacity").value)
    };
    const created = await apiFetch("/api/bff/events", { method: "POST", body: JSON.stringify(payload) });
    logJson(created);
    await loadEvents();
}

async function calculateSummary() {
    const eventCode = document.getElementById("selectedEventCode").value;
    if (!eventCode) return;
    const qty = Number(document.getElementById("ticketQty").value || 1);
    const summary = await apiFetch(`/api/bff/events/${eventCode}/summary?quantity=${qty}`);
    document.getElementById("summaryBox").style.display = "block";
    document.getElementById("sumEventName").innerText = summary.eventName;
    document.getElementById("sumEventDate").innerText = summary.eventDate;
    document.getElementById("sumVenue").innerText = summary.venue;
    document.getElementById("sumQty").innerText = summary.quantity;
    document.getElementById("sumUnitPrice").innerText = "$" + Number(summary.unitPrice).toLocaleString();
    document.getElementById("sumTotal").innerText = "$" + Number(summary.totalPrice).toLocaleString();
    logJson(summary);
}

async function produceOrderToQueue(simulateError) {
    const eventCode = document.getElementById("selectedEventCode").value || "evento123";
    const quantity = Number(document.getElementById("ticketQty").value || 1);
    const data = await apiFetch("/api/bff/queues/produce", {
        method: "POST",
        body: JSON.stringify({ eventCode, quantity, simulateError })
    });
    logJson(data);
}

async function consumeOrdersFromQueue() {
    const data = await apiFetch("/api/bff/queues/consume?maxMessages=10", { method: "POST" });
    logJson(data);
    await loadEvents();
}

function logJson(obj) {
    document.getElementById("jsonConsole").innerText = JSON.stringify(obj, null, 2);
}
