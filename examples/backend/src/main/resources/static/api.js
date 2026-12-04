// Small fetch wrapper shared by both pages.
// Throws an Error that carries the JSON error body from the backend (status, message, fieldErrors, problems).
async function api(method, url, body) {
  const options = { method, headers: {} };
  if (body !== undefined) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }
  let res;
  try {
    res = await fetch(url, options);
  } catch (networkError) {
    const err = new Error("Cannot reach the server. Is the backend running?");
    err.data = {};
    throw err;
  }
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    const err = new Error((data && data.message) || `HTTP ${res.status}`);
    err.status = res.status;
    err.data = data || {};
    throw err;
  }
  return data;
}

function setStatus(msg, isError = false) {
  const el = document.getElementById("status");
  el.textContent = msg;
  el.className = isError ? "error" : "";
}

function hideError() {
  const box = document.getElementById("error-box");
  if (box) { box.hidden = true; box.innerHTML = ""; }
}

// Shows backend errors in a readable way, including the model's raw answer for 502 errors.
function showError(e) {
  const box = document.getElementById("error-box");
  if (!box) { setStatus(e.message, true); return; }
  box.innerHTML = "";
  const title = document.createElement("strong");
  title.textContent = (e.status ? `Error ${e.status}: ` : "Error: ") + e.message;
  box.appendChild(title);

  const details = [];
  if (e.data && e.data.fieldErrors) {
    for (const [field, msg] of Object.entries(e.data.fieldErrors)) details.push(`${field}: ${msg}`);
  }
  if (e.data && e.data.problems) details.push(...e.data.problems);
  if (details.length) {
    const ul = document.createElement("ul");
    for (const d of details) { const li = document.createElement("li"); li.textContent = d; ul.appendChild(li); }
    box.appendChild(ul);
  }
  if (e.data && e.data.rawResponse) {
    const p = document.createElement("p");
    p.textContent = "Raw model answer:";
    const pre = document.createElement("pre");
    pre.textContent = e.data.rawResponse;
    box.append(p, pre);
  }
  box.hidden = false;
}
