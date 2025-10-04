async function fetchJson(path, opts) {
  const res = await fetch(path, opts);
  if (!res.ok) {
    const contentType = res.headers.get('Content-Type') || '';
    if (res.status === 400 && contentType.includes('application/json')) {
      const body = await res.json();
      const err = new Error('validation');
      err.fields = body;
      throw err;
    }
    throw new Error('Network error ' + res.status);
  }
  return res.json();
}

async function loadFoodList() {
  const donations = await fetchJson('/api/donations');
  const tbody = document.querySelector('#foodListTable tbody');
  tbody.innerHTML = '';
  donations.forEach(d => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${escapeHtml(d.name)}</td><td>${d.quantity}</td><td>${d.expiry || ''}</td><td>${escapeHtml(d.location || '')}</td>`;
    tbody.appendChild(tr);
  });
}

async function loadMatches() {
  const matches = await fetchJson('/api/matches');
  const tbody = document.querySelector('#matchesTable tbody');
  tbody.innerHTML = '';
  matches.forEach(m => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${escapeHtml(m.name)}</td><td>${m.quantity}</td><td>${m.expiry || ''}</td><td>${escapeHtml(m.location || '')}</td>`;
    tbody.appendChild(tr);
  });
}

function escapeHtml(s) {
  if (!s) return '';
  return s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;');
}

document.getElementById('foodForm').addEventListener('submit', async e => {
  e.preventDefault();
  // require authentication
  try {
    const meRes = await fetch('/api/auth/me');
    if (!meRes.ok) throw new Error('not-auth');
  } catch (ex) {
    const errorsDiv = document.getElementById('foodErrors');
    errorsDiv.textContent = 'You must be logged in to donate. Please login.';
    return;
  }
  const name = document.getElementById('foodName').value;
  const quantity = Number(document.getElementById('foodQty').value);
  const contact = document.getElementById('foodContact').value;
  const expiry = document.getElementById('foodExpiry').value || null;
  const location = document.getElementById('foodLocation').value;
  const payload = { name, quantity, contact, expiry, location };
  const errorsDiv = document.getElementById('foodErrors');
  errorsDiv.textContent = '';
  try {
    await fetchJson('/api/donations', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
    e.target.reset();
    loadFoodList();
  } catch (err) {
    if (err.message === 'validation' && err.fields) {
      errorsDiv.innerHTML = Object.entries(err.fields).map(([k,v]) => `<div>${k}: ${v}</div>`).join('');
    } else {
      errorsDiv.textContent = err.message;
    }
  }
});

document.getElementById('requestForm').addEventListener('submit', async e => {
  e.preventDefault();
  // require authentication
  try {
    const meRes = await fetch('/api/auth/me');
    if (!meRes.ok) throw new Error('not-auth');
  } catch (ex) {
    const errorsDiv = document.getElementById('requestErrors');
    errorsDiv.textContent = 'You must be logged in to request food. Please login.';
    return;
  }
  const name = document.getElementById('requestName').value;
  const quantity = Number(document.getElementById('requestQty').value);
  const contact = document.getElementById('requestContact').value;
  const expiry = document.getElementById('requestExpiry').value || null;
  const location = document.getElementById('requestLocation').value || '';
  const payload = { name, quantity, contact, expiry, location };
  const errorsDiv = document.getElementById('requestErrors');
  errorsDiv.textContent = '';
  try {
    await fetchJson('/api/requests', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
    e.target.reset();
    loadRequests();
  } catch (err) {
    if (err.message === 'validation' && err.fields) {
      errorsDiv.innerHTML = Object.entries(err.fields).map(([k,v]) => `<div>${k}: ${v}</div>`).join('');
    } else {
      errorsDiv.textContent = err.message;
    }
  }
});

async function loadRequests() {
  const requests = await fetchJson('/api/requests');
  const tbody = document.querySelector('#requestListTable tbody');
  tbody.innerHTML = '';
  requests.forEach(r => {
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${escapeHtml(r.name)}</td><td>${r.quantity}</td><td>${r.expiry || ''}</td><td>${escapeHtml(r.location||'')}</td>`;
    tbody.appendChild(tr);
  });
}

// initial load
loadFoodList().catch(err => console.error(err));
loadRequests().catch(err => console.error(err));
