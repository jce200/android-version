const scanBtn = document.getElementById('scanBtn');
const copyBestBtn = document.getElementById('copyBestBtn');
const statusEl = document.getElementById('status');
const resultsEl = document.getElementById('results');

function fmtBytes(bytes) {
  if (!bytes) return '';
  if (bytes >= 1048576) return (bytes / 1048576).toFixed(2) + ' MB';
  if (bytes >= 1024) return Math.round(bytes / 1024) + ' kB';
  return bytes + ' B';
}

function fmtRes(r) {
  const w = r.w || (r.srcsetW >= 1000 ? r.srcsetW : 0);
  if (w && r.h) return `${w} × ${r.h}`;
  if (w) return `~${w}px breed`;
  return '<span class="unknown">onbekend</span>';
}

async function scan() {
  statusEl.textContent = 'Bezig met scannen…';
  resultsEl.innerHTML = '';
  copyBestBtn.disabled = true;

  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!tab) { statusEl.textContent = 'Geen actief tabblad.'; return; }

  let scanRes;
  try {
    scanRes = await chrome.tabs.sendMessage(tab.id, { cmd: 'scan' });
  } catch (e) {
    statusEl.textContent = 'Kon niet scannen: ' + e.message +
      ' (herlaad de pagina en probeer opnieuw)';
    return;
  }
  if (!scanRes || !scanRes.ok) {
    statusEl.textContent = 'Scan mislukt: ' + (scanRes && scanRes.error || 'onbekende fout');
    return;
  }

  // Netwerk-data uit de service worker samenvoegen (bytes per URL)
  const net = await chrome.storage.session.get(['imgNet']);
  const bytesByUrl = new Map();
  (net.imgNet || []).forEach((e) => {
    if (e.tabId === tab.id) {
      const cur = bytesByUrl.get(e.url) || 0;
      bytesByUrl.set(e.url, Math.max(cur, e.bytes));
    }
  });

  const results = scanRes.results.map((r) => ({
    ...r,
    bytes: bytesByUrl.get(r.url) || 0
  }));

  // Sorteer: hoogste resolutie eerst, daarna meeste bytes
  results.sort((a, b) => {
    const pa = (a.w * a.h) || (a.srcsetW || 0);
    const pb = (b.w * b.h) || (b.srcsetW || 0);
    if (pb !== pa) return pb - pa;
    return (b.bytes || 0) - (a.bytes || 0);
  });

  render(results);
}

function render(results) {
  resultsEl.innerHTML = '';
  if (!results.length) {
    statusEl.textContent = 'Geen afbeeldingsbronnen gevonden.';
    return;
  }
  statusEl.textContent = `${results.length} bron-URL(s) gevonden — hoogste resolutie bovenaan.`;

  results.forEach((r, i) => {
    const row = document.createElement('div');
    row.className = 'row' + (i === 0 ? ' best' : '');

    const thumb = document.createElement('img');
    thumb.className = 'thumb';
    thumb.src = r.url;
    thumb.loading = 'lazy';

    const info = document.createElement('div');
    info.className = 'info';

    const res = document.createElement('div');
    res.className = 'res';
    res.innerHTML = (i === 0 ? '🏆 ' : '') + fmtRes(r) +
      (r.bytes ? ' · ' + fmtBytes(r.bytes) : '');

    const url = document.createElement('a');
    url.className = 'url';
    url.href = r.url;
    url.textContent = r.url;
    url.target = '_blank';
    url.title = r.url;

    const src = document.createElement('div');
    src.className = 'src';
    src.textContent = 'gevonden via: ' + r.sources.join(', ');

    info.appendChild(res);
    info.appendChild(url);
    info.appendChild(src);

    const btns = document.createElement('div');
    btns.className = 'btns';
    const copyBtn = document.createElement('button');
    copyBtn.textContent = '⧉ kopieer';
    copyBtn.onclick = () => {
      navigator.clipboard.writeText(r.url);
      copyBtn.textContent = '✓';
      setTimeout(() => { copyBtn.textContent = '⧉ kopieer'; }, 1200);
    };
    const openBtn = document.createElement('button');
    openBtn.textContent = '↗ open';
    openBtn.onclick = () => chrome.tabs.create({ url: r.url });
    btns.appendChild(copyBtn);
    btns.appendChild(openBtn);

    row.appendChild(thumb);
    row.appendChild(info);
    row.appendChild(btns);
    resultsEl.appendChild(row);
  });

  copyBestBtn.disabled = false;
  copyBestBtn.onclick = () => {
    navigator.clipboard.writeText(results[0].url);
    statusEl.textContent = 'Hoogste-resolutie URL gekopieerd: ' + results[0].url;
  };
}

scanBtn.addEventListener('click', scan);
