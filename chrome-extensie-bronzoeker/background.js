// Service worker: vang netwerkverkeer voor afbeeldingen op, inclusief de
// definitieve URL na redirects en de content-length (bytes).
const pending = new Map();

chrome.webRequest.onBeforeRequest.addListener(
  (details) => {
    if (details.type === 'image' || /\.(jpe?g|png|gif|webp|avif|bmp|svg)(\?|$)/i.test(details.url)) {
      pending.set(details.requestId, details.url);
    }
  },
  { urls: ['<all_urls>'] }
);

chrome.webRequest.onCompleted.addListener(
  (details) => {
    if (!pending.has(details.requestId)) return;
    pending.delete(details.requestId);
    const lenHeader = (details.responseHeaders || []).find(
      (h) => h.name.toLowerCase() === 'content-length'
    );
    const entry = {
      url: details.url,
      tabId: details.tabId,
      bytes: lenHeader ? Number(lenHeader.value) : 0,
      time: Date.now()
    };
    chrome.storage.session.get(['imgNet'], (res) => {
      const arr = res.imgNet || [];
      arr.push(entry);
      if (arr.length > 3000) arr.splice(0, arr.length - 3000);
      chrome.storage.session.set({ imgNet: arr });
    });
  },
  { urls: ['<all_urls>'] },
  ['responseHeaders']
);

chrome.webRequest.onErrorOccurred.addListener(
  (details) => { pending.delete(details.requestId); },
  { urls: ['<all_urls>'] }
);
