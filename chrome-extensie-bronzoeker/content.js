// Content script: speurt de pagina af naar echte afbeeldingsbronnen.
function unescapeUrl(u) {
  return u
    .replace(/\\u0026/gi, '&')
    .replace(/\\u003d/gi, '=')
    .replace(/\\u003f/gi, '?')
    .replace(/\\\//g, '/');
}

function parseSrcset(srcset) {
  return srcset.split(',').map((s) => s.trim()).filter(Boolean).map((part) => {
    const m = part.match(/^(\S+)(?:\s+(.*))?$/);
    const url = m[1];
    const descriptor = m[2] || '';
    const wm = descriptor.match(/(\d+)w/);
    const xm = descriptor.match(/([\d.]+)x/);
    return {
      url,
      w: wm ? Number(wm[1]) : xm ? Math.round(parseFloat(xm[1]) * 1000) : 0
    };
  });
}

function getDimensions(url) {
  return new Promise((resolve) => {
    const img = new Image();
    const done = (w, h) => resolve({ w, h });
    img.onload = () => done(img.naturalWidth, img.naturalHeight);
    img.onerror = () => done(0, 0);
    img.src = url;
    setTimeout(() => done(0, 0), 8000);
  });
}

async function scan() {
  const found = new Map();
  const add = (rawUrl, source) => {
    if (!rawUrl || typeof rawUrl !== 'string') return;
    let url = unescapeUrl(rawUrl.trim());
    if (!/^https?:\/\//i.test(url)) return;
    if (!found.has(url)) found.set(url, { url, sources: new Set(), w: 0, h: 0, srcsetW: 0 });
    const e = found.get(url);
    if (source) e.sources.add(source);
  };

  // 1. DOM: img, source, video poster, meta tags, link tags, CSS backgrounds
  document.querySelectorAll('img').forEach((img) => {
    if (img.currentSrc) add(img.currentSrc, 'img.currentSrc');
    if (img.src && img.src !== img.currentSrc) add(img.src, 'img.src');
    if (img.srcset) parseSrcset(img.srcset).forEach((e) => {
      add(e.url, 'img.srcset');
      const entry = found.get(unescapeUrl(e.url.trim()));
      if (entry && e.w > entry.srcsetW) entry.srcsetW = e.w;
    });
  });
  document.querySelectorAll('source').forEach((s) => {
    if (s.src) add(s.src, 'source.src');
    if (s.srcset) parseSrcset(s.srcset).forEach((e) => {
      add(e.url, 'source.srcset');
      const entry = found.get(unescapeUrl(e.url.trim()));
      if (entry && e.w > entry.srcsetW) entry.srcsetW = e.w;
    });
  });
  document.querySelectorAll('video').forEach((v) => { if (v.poster) add(v.poster, 'video.poster'); });
  document.querySelectorAll('meta').forEach((m) => {
    const c = m.getAttribute('content');
    if (!c) return;
    const p = ((m.getAttribute('property') || '') + ' ' + (m.getAttribute('name') || ''));
    if (/image/i.test(p)) add(c, 'meta ' + p.trim());
  });
  document.querySelectorAll('link[rel~="image_src" i]').forEach((l) => add(l.href, 'link.image_src'));
  document.querySelectorAll('*').forEach((el) => {
    const bg = el.style && el.style.backgroundImage;
    if (bg) {
      const m = bg.match(/url\(["']?(.*?)["']?\)/i);
      if (m) add(m[1], 'css background-image');
    }
  });

  // 2. Netwerk entries die al geladen zijn (performance API)
  try {
    performance.getEntriesByType('resource').forEach((e) => {
      if (e.initiatorType === 'img' || /\.(jpe?g|png|gif|webp|avif|bmp|svg)(\?|$)/i.test(e.name)) {
        add(e.name, 'netwerk (performance)');
      }
    });
  } catch (_) { /* negeer */ }

  // 3. Ruwe HTML opnieuw ophalen en regex-en op afbeeldings-URLs.
  //    Dit vangt de "echte" originele URL in JSON/JS data (bv. AF_initDataCallback
  //    van Google) die niet in de DOM staat.
  let html = '';
  try {
    const res = await fetch(location.href, { credentials: 'include' });
    html = await res.text();
  } catch (_) {
    html = document.documentElement.outerHTML;
  }
  // backslash toestaan in het URL-deel: JS-data escapt slashes als \/ en \u0026
  const re = /https?:\\?\/\\?\/[^"'\s<>]+?\.(?:jpe?g|jpeg|png|gif|webp|avif|bmp|tiff?|svg)(?:[\\?][^"'\s<>]*)?/gi;
  let m;
  const seen = new Set();
  while ((m = re.exec(html)) !== null) {
    const u = unescapeUrl(m[0]);
    if (seen.has(u)) continue;
    seen.add(u);
    add(u, 'pagina-HTML/JS');
  }

  // 4. Resoluties opmeten door de afbeeldingen te laden
  const entries = [...found.values()];
  const limited = entries.slice(0, 300); //perk om het laden behapbaar te houden
  await Promise.all(limited.map(async (e) => {
    const d = await getDimensions(e.url);
    e.w = d.w;
    e.h = d.h;
  }));

  return entries.map((e) => ({
    url: e.url,
    w: e.w,
    h: e.h,
    srcsetW: e.srcsetW,
    sources: [...e.sources]
  }));
}

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  if (msg.cmd === 'scan') {
    scan()
      .then((results) => sendResponse({ ok: true, results }))
      .catch((err) => sendResponse({ ok: false, error: String(err) }));
    return true; // async response
  }
});
