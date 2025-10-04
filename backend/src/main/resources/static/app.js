async function fetchJson(path, opts) {
  const res = await fetch(path, opts);
  if (!res.ok) throw new Error('Network error');
  return res.json();
}

async function load() {
  const donations = await fetchJson('/api/donations');
  const requests = await fetchJson('/api/requests');

  const dList = document.getElementById('donations');
  dList.innerHTML = '';
  donations.forEach(d => {
    const li = document.createElement('li');
    li.textContent = `${d.name} — ${d.quantity} — ${d.contact}`;
    dList.appendChild(li);
  });

  const rList = document.getElementById('requests');
  rList.innerHTML = '';
  requests.forEach(r => {
    const li = document.createElement('li');
    li.textContent = `${r.name} — ${r.quantity} — ${r.contact}`;
    rList.appendChild(li);
  });
}

document.getElementById('donationForm').addEventListener('submit', async e => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const payload = { name: fd.get('name'), quantity: Number(fd.get('quantity')), contact: fd.get('contact') };
  await fetchJson('/api/donations', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
  e.target.reset();
  load();
});

document.getElementById('requestForm').addEventListener('submit', async e => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const payload = { name: fd.get('name'), quantity: Number(fd.get('quantity')), contact: fd.get('contact') };
  await fetchJson('/api/requests', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
  e.target.reset();
  load();
});

load().catch(err => { console.error(err); });
