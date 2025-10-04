async function fetchJson(path, opts) {
  const res = await fetch(path, opts);
  if (!res.ok) {
    const ct = res.headers.get('Content-Type') || '';
    if (res.status === 400 && ct.includes('application/json')) {
      const body = await res.json();
      const err = new Error('validation');
      err.fields = body;
      throw err;
    }
    const text = await res.text().catch(() => '');
    throw new Error(text || ('Network error ' + res.status));
  }
  return res.json();
}

document.getElementById('registerForm').addEventListener('submit', async e => {
  e.preventDefault();
  const payload = {
    username: document.getElementById('regUsername').value,
    password: document.getElementById('regPassword').value,
    role: document.getElementById('regRole').value,
    contact: document.getElementById('regContact').value
  };
  const out = document.getElementById('regResult');
  out.textContent = '';
  try {
  const res = await fetchJson('/api/auth/register', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(payload) });
  out.textContent = 'Registered ' + res.username + ' (' + res.role + ')';
  if (window.refreshNav) window.refreshNav();
  } catch (err) {
    if (err.message === 'validation' && err.fields) {
      out.innerHTML = Object.entries(err.fields).map(([k,v]) => `<div>${k}: ${v}</div>`).join('');
    } else {
      out.textContent = err.message;
    }
  }
});

document.getElementById('loginForm').addEventListener('submit', async e => {
  e.preventDefault();
  const payload = {
    username: document.getElementById('loginUsername').value,
    password: document.getElementById('loginPassword').value
  };
  const out = document.getElementById('loginResult');
  out.textContent = '';
  try {
    const res = await fetchJson('/api/auth/login', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(payload) });
    out.textContent = 'Welcome ' + res.username + ' (' + res.role + ')';
    // refresh nav state if available
    if (window.refreshNav) window.refreshNav();
  } catch (err) {
    out.textContent = err.message;
  }
});

// check session on load
(async function(){
  try {
    const me = await fetchJson('/api/auth/me');
    const out = document.getElementById('loginResult');
    out.textContent = 'Signed in as ' + me.username + ' (' + me.role + ')';
    if (window.refreshNav) window.refreshNav();
  } catch (e) {
    // not signed in
  }
})();

