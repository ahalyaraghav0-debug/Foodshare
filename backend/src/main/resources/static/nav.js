// Simple client-side navigation and navbar
const NAV_HTML = `
  <nav style="background:#1e90ff;color:white;padding:12px;">
    <div style="max-width:800px;margin:0 auto;display:flex;align-items:center;justify-content:space-between;">
      <div><a href="#" id="homeLink" style="color:white;text-decoration:none;font-weight:600;">FoodShare</a></div>
      <div>
        <a href="#" id="navIndex" style="color:white;margin-right:12px;">Home</a>
        <a href="#" id="navLogin" style="color:white;margin-right:12px;">Login</a>
        <span id="navUser" style="margin-right:12px"></span>
        <a href="#" id="navLogout" style="color:white;display:none;">Logout</a>
      </div>
    </div>
  </nav>
`;

document.getElementById('nav-placeholder').innerHTML = NAV_HTML;

function showPage(name) {
  const pages = ['indexPage','loginPage'];
  pages.forEach(p => {
    const el = document.getElementById(p);
    if (!el) return;
    el.style.display = (p === name) ? 'block' : 'none';
  });
}

document.getElementById('navIndex').addEventListener('click', e => { e.preventDefault(); showPage('indexPage'); });
document.getElementById('navLogin').addEventListener('click', e => { e.preventDefault(); showPage('loginPage'); });

document.getElementById('navLogout').addEventListener('click', async e => {
  e.preventDefault();
  await fetch('/api/auth/logout', { method: 'POST' });
  if (window.refreshNav) window.refreshNav();
  showPage('indexPage');
});

// refreshNav: query /api/auth/me and update the nav
window.refreshNav = async function() {
  try {
    const res = await fetch('/api/auth/me');
    if (!res.ok) throw new Error('no session');
    const body = await res.json();
    document.getElementById('navUser').textContent = body.username + ' (' + body.role + ')';
    document.getElementById('navLogout').style.display = 'inline';
    document.getElementById('navLogin').style.display = 'none';
    // show role-based UI controls
    if (body.role === 'DONOR') {
      const el = document.getElementById('manageDonationsBtn'); if (el) el.style.display = 'inline-block';
    }
    if (body.role === 'ADMIN') {
      const el = document.getElementById('adminPanelBtn'); if (el) el.style.display = 'inline-block';
    }
  } catch (e) {
    document.getElementById('navUser').textContent = '';
    document.getElementById('navLogout').style.display = 'none';
    document.getElementById('navLogin').style.display = 'inline';
    // hide protected controls
    const d = document.getElementById('manageDonationsBtn'); if (d) d.style.display = 'none';
    const a = document.getElementById('adminPanelBtn'); if (a) a.style.display = 'none';
  }
};

// run once to initialize
window.refreshNav();

// show correct initial page based on presence
if (document.getElementById('indexPage')) showPage('indexPage');
else if (document.getElementById('loginPage')) showPage('loginPage');
else showPage('indexPage');
