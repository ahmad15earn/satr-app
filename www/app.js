'use strict';

const SIZES = { A4: [794, 1123], A5: [559, 794], Letter: [816, 1056] };
const PAD = 76, GAP = 32, MAX_PAGES = 300, MAX_FONT = 8 * 1024 * 1024, KEY = 'satr-v2';
const PH_TEXT = 'এখানে লিখুন\nWrite here\nاكتب هنا';
const ICONS = {
  undo: '<path d="M9 14 4 9l5-5"/><path d="M4 9h10.5a5.5 5.5 0 0 1 0 11H11"/>',
  redo: '<path d="m15 14 5-5-5-5"/><path d="M20 9H9.5a5.5 5.5 0 0 0 0 11H13"/>',
  zin: '<circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3M8 11h6M11 8v6"/>',
  zout: '<circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3M8 11h6"/>',
  help: '<circle cx="12" cy="12" r="9"/><path d="M9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.6V14M12 17.5h.01"/>',
  down: '<path d="M12 3v12m-5-5 5 5 5-5M5 21h14"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  alL: '<path d="M3 6h18M3 12h12M3 18h16"/>',
  alC: '<path d="M3 6h18M6 12h12M4 18h16"/>',
  alR: '<path d="M3 6h18M9 12h12M5 18h16"/>',
  alJ: '<path d="M3 6h18M3 12h18M3 18h18"/>'
};

const $ = s => document.querySelector(s);
const holder = $('#pages'), stage = $('#stage');
const bn = n => String(n).replace(/\d/g, d => '০১২৩৪৫৬৭৮৯'[d]);
let PW = 794, PH = 1123, sizeName = 'A4', zm = 1, busy = false, saved = null, raf = 0, sraf = 0, si = 0;

const bodies = () => [...holder.querySelectorAll('.body')];
const bodyOf = i => holder.children[i].querySelector('.body');
const bodyH = () => PH - 2 * PAD - 40;
const over = b => b.scrollHeight > b.clientHeight + 1;
const sched = () => { cancelAnimationFrame(raf); raf = requestAnimationFrame(reflow); };

function toast(msg) {
  const t = $('#toast');
  t.textContent = msg; t.classList.add('show');
  clearTimeout(t._h); t._h = setTimeout(() => t.classList.remove('show'), 2400);
}

/* ---------- layout ---------- */
function fit(z) {
  z = z ?? Math.min(1, (innerWidth - 24) / PW) * zm;
  holder.style.transform = `scale(${z})`;
  const n = holder.children.length;
  stage.style.width = PW * z + 'px';
  stage.style.height = (n * PH + (n - 1) * GAP) * z + 'px';
}
function stylePage(p) {
  p.style.cssText = `width:${PW}px;height:${PH}px;padding:${PAD}px`;
  p.querySelector('.body').style.height = bodyH() + 'px';
}
function newPage() {
  const p = document.createElement('section');
  p.className = 'page';
  p.innerHTML = `<div class="body" contenteditable="true" dir="auto" spellcheck="true" data-empty="true" data-ph="${PH_TEXT}"><div><br></div></div><div class="pnum"></div>`;
  holder.appendChild(p);
  stylePage(p);
  return p.querySelector('.body');
}
function setSize(n) {
  if (!SIZES[n]) return;
  sizeName = n;
  [PW, PH] = SIZES[n];
  holder.style.width = PW + 'px';
  holder.querySelectorAll('.page').forEach(stylePage);
  document.querySelectorAll('.chip').forEach(c => c.setAttribute('aria-checked', String(c.dataset.size === n)));
  sched();
}

/* ---------- pagination ---------- */
function splitTail(b, nb) {
  // one very long paragraph: move its last word to the next page
  const w = document.createTreeWalker(b, NodeFilter.SHOW_TEXT);
  let t = null, x;
  while ((x = w.nextNode())) if (x.data.trim()) t = x;
  if (!t) return null;
  const k = t.data.replace(/\s+$/, '').lastIndexOf(' ');
  if (k < 0) return null;
  let cur = t.splitText(k + 1), p = cur.parentNode;
  while (p !== b) { const c = p.cloneNode(false); c.appendChild(cur); cur = c; p = p.parentNode; }
  const row = document.createElement('div');
  row.appendChild(cur);
  nb.insertBefore(row, nb.firstChild);
  return row;
}
function caretEnd(el) {
  const r = document.createRange();
  r.selectNodeContents(el); r.collapse(false);
  const s = getSelection(); s.removeAllRanges(); s.addRange(r);
  saved = r.cloneRange();
}
function reflow() {
  try {
    const s = getSelection(), an = s.anchorNode;
    const el = an && (an.nodeType === 1 ? an : an.parentElement);
    const fb = (el && el.closest && el.closest('.body>div')) || null, fp = fb && fb.parentNode;
    let split = null;

    // push overflow forward
    for (let i = 0; i < holder.children.length; i++) {
      const b = bodyOf(i);
      while (over(b)) {
        if (i + 1 >= holder.children.length) {
          if (holder.children.length >= MAX_PAGES) { toast('সর্বোচ্চ পেজ সংখ্যায় পৌঁছেছেন'); break; }
          newPage();
        }
        const nb = bodyOf(i + 1);
        if (b.children.length > 1) nb.insertBefore(b.lastElementChild, nb.firstChild);
        else { const n = splitTail(b, nb); if (!n) break; split = n; }
      }
    }
    // pull content back when there is room
    for (let i = 0; i + 1 < holder.children.length; i++) {
      const b = bodyOf(i), nb = bodyOf(i + 1);
      while (nb.firstElementChild) {
        const f = nb.firstElementChild;
        b.appendChild(f);
        if (over(b)) { nb.insertBefore(f, nb.firstChild); break; }
      }
    }
    for (let i = holder.children.length - 1; i > 0; i--) if (!bodyOf(i).children.length) holder.children[i].remove();
    bodies().forEach(b => {
      if (!b.children.length) b.innerHTML = '<div><br></div>';
      b.dataset.empty = String(!b.textContent.trim());
    });
    holder.querySelectorAll('.pnum').forEach((p, i) => p.textContent = `পৃষ্ঠা ${bn(i + 1)}`);
    const words = bodies().map(b => b.textContent.trim()).join(' ').split(/\s+/).filter(Boolean).length;
    $('#stat').textContent = `${bn(holder.children.length)} পৃষ্ঠা · ${bn(words)} শব্দ`;
    fit();
    if (split) caretEnd(split);
    else if (fb && fb.parentNode !== fp) caretEnd(fb);
    save();
  } catch (e) {
    console.error(e);
    toast('পেজ সাজাতে সমস্যা হয়েছে');
  }
}

/* ---------- formatting ---------- */
function restore() { if (saved) { const s = getSelection(); s.removeAllRanges(); s.addRange(saved); } }
function fmt(c, v) { restore(); document.execCommand(c, false, v ?? null); sched(); }
function convertFonts(css) {
  holder.querySelectorAll('font').forEach(f => {
    const s = document.createElement('span');
    s.style.cssText = css;
    while (f.firstChild) s.appendChild(f.firstChild);
    f.replaceWith(s);
  });
}
function applySize(pt) {
  restore(); document.execCommand('styleWithCSS', false, false);
  document.execCommand('fontSize', false, '7');
  convertFonts(`font-size:${pt}pt`); sched();
}
function applyFont(v) {
  restore(); document.execCommand('styleWithCSS', false, false);
  document.execCommand('fontName', false, v);
  convertFonts(`font-family:${v}`); sched();
}
function hilite(c) {
  restore(); document.execCommand('styleWithCSS', false, true);
  document.execCommand('hiliteColor', false, c); sched();
}
function updateState() {
  document.querySelectorAll('[data-c]').forEach(b => {
    let on = false;
    try { on = document.queryCommandState(b.dataset.c); } catch (e) { /* unsupported */ }
    b.setAttribute('aria-pressed', String(on));
  });
}

/* ---------- sanitising (saved or pasted HTML is never trusted) ---------- */
const SKIP = new Set(['SCRIPT', 'STYLE', 'IFRAME', 'OBJECT', 'EMBED', 'IMG', 'SVG', 'VIDEO', 'AUDIO', 'LINK', 'META', 'FORM', 'INPUT', 'TEXTAREA', 'BUTTON', 'SELECT']);
const KEEP = new Set(['DIV', 'BR', 'SPAN', 'B', 'STRONG', 'I', 'EM', 'U', 'SUP', 'SUB', 'FONT']);
const RULES = {
  fontSize: /^\d{1,3}(\.\d+)?pt$/,
  fontFamily: /^[\p{L}\p{N} ",\-]{1,200}$/u,
  backgroundColor: /^(#[0-9a-f]{3,8}|transparent|rgba?\([\d\s.,%]+\))$/i
};
function cleanInto(src, dst) {
  for (const c of [...src.childNodes]) {
    if (c.nodeType === 3) { dst.appendChild(document.createTextNode(c.data)); continue; }
    if (c.nodeType !== 1 || SKIP.has(c.tagName)) continue;
    if (!KEEP.has(c.tagName)) { cleanInto(c, dst); continue; }
    if (c.tagName === 'BR') { dst.appendChild(document.createElement('br')); continue; }
    const isSpan = c.tagName === 'FONT' || c.tagName === 'SPAN';
    const el = document.createElement(isSpan ? 'span' : c.tagName.toLowerCase());
    if (isSpan) {
      const st = c.style || {};
      const vals = { fontSize: st.fontSize, fontFamily: st.fontFamily, backgroundColor: st.backgroundColor };
      if (c.tagName === 'FONT' && c.getAttribute('face')) vals.fontFamily = c.getAttribute('face');
      for (const k in RULES) if (vals[k] && RULES[k].test(vals[k])) el.style[k] = vals[k];
    }
    cleanInto(c, el);
    dst.appendChild(el);
  }
}
function fill(b, html) {
  const t = document.createElement('template');
  t.innerHTML = html;
  const w = document.createElement('div');
  w.appendChild(t.content);
  b.innerHTML = '';
  for (const c of [...w.childNodes]) {
    const row = document.createElement('div');
    if (c.nodeType === 1 && c.tagName === 'DIV') cleanInto(c, row);
    else { const tmp = document.createElement('div'); tmp.appendChild(c); cleanInto(tmp, row); }
    if (!row.firstChild) row.appendChild(document.createElement('br'));
    b.appendChild(row);
  }
  if (!b.firstChild) b.innerHTML = '<div><br></div>';
}

/* ---------- save / load ---------- */
function save() {
  try {
    localStorage.setItem(KEY, JSON.stringify({
      v: 2, size: sizeName, title: $('#title').value.slice(0, 60),
      pages: bodies().map(b => b.innerHTML)
    }));
  } catch (e) { console.warn('save failed', e); }
}
function load() {
  let d = null;
  try { d = JSON.parse(localStorage.getItem(KEY) || 'null'); } catch (e) { d = null; }
  if (!d || typeof d !== 'object') d = {};
  $('#title').value = typeof d.title === 'string' ? d.title.slice(0, 60) : '';
  if (SIZES[d.size]) sizeName = d.size;
  [PW, PH] = SIZES[sizeName];
  holder.style.width = PW + 'px';
  if (Array.isArray(d.pages)) d.pages.slice(0, MAX_PAGES).forEach(h => { if (typeof h === 'string') fill(newPage(), h); });
  if (!holder.children.length) newPage();
  document.querySelectorAll('.chip').forEach(c => c.setAttribute('aria-checked', String(c.dataset.size === sizeName)));
}

/* ---------- PDF: each page is captured exactly as shown on screen ---------- */
function safeName() {
  return ($('#title').value || '').replace(/[^\p{L}\p{N} _-]/gu, '').trim().slice(0, 40) || 'Satr';
}
async function deliver(name, b64) {
  const C = window.Capacitor;
  if (C && C.isNativePlatform && C.isNativePlatform() && C.Plugins.Filesystem) {
    const FS = C.Plugins.Filesystem, SH = C.Plugins.Share;
    await FS.writeFile({ path: name, data: b64, directory: 'CACHE', recursive: true });
    if (SH) {
      const { uri } = await FS.getUri({ path: name, directory: 'CACHE' });
      await SH.share({ title: name, files: [uri], dialogTitle: 'PDF পাঠান বা সেভ করুন' }).catch(() => {});
    }
  } else {
    const a = document.createElement('a');
    a.href = `data:application/pdf;base64,${b64}`;
    a.download = name;
    document.body.appendChild(a); a.click(); a.remove();
  }
}
async function exportPDF() {
  if (busy) return;
  busy = true; $('#pdf').disabled = true;
  toast('PDF বানানো হচ্ছে…');
  fit(1);
  try {
    await document.fonts.ready;
    await new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r)));
    const mm = v => v * 25.4 / 96;
    const pdf = new window.jspdf.jsPDF({ unit: 'mm', format: [mm(PW), mm(PH)], compress: true });
    const pages = [...holder.querySelectorAll('.page')];
    for (let i = 0; i < pages.length; i++) {
      const c = await html2canvas(pages[i], { scale: 2, backgroundColor: '#ffffff', logging: false });
      if (i) pdf.addPage([mm(PW), mm(PH)]);
      pdf.addImage(c.toDataURL('image/jpeg', 0.92), 'JPEG', 0, 0, mm(PW), mm(PH));
    }
    const name = `${safeName()}-${Date.now()}.pdf`;
    await deliver(name, pdf.output('datauristring').split(',')[1]);
    toast('PDF তৈরি হয়েছে');
  } catch (e) {
    console.error(e);
    toast('PDF বানানো যায়নি। আবার চেষ্টা করুন।');
  } finally {
    fit(); busy = false; $('#pdf').disabled = false;
  }
}

/* ---------- font upload (validated) ---------- */
const FONT_SIGS = ['0 1 0 0', '116 114 117 101', '79 84 84 79', '119 79 70 70', '119 79 70 50'];
async function addFont(f) {
  if (f.size > MAX_FONT) return toast('ফন্ট ফাইল ৮ MB-এর বেশি হতে পারবে না');
  const buf = await f.arrayBuffer();
  const sig = Array.from(new Uint8Array(buf.slice(0, 4))).join(' ');
  if (!FONT_SIGS.includes(sig)) return toast('এটি বৈধ ফন্ট ফাইল নয়');
  const name = f.name.replace(/\.[^.]+$/, '').replace(/[^\p{L}\p{N} _-]/gu, '').trim().slice(0, 40) || 'Custom';
  try {
    const ff = new FontFace(name, buf);
    await ff.load();
    document.fonts.add(ff);
    const v = `"${name}",system-ui`;
    const sel = $('#font');
    if (![...sel.options].some(o => o.value === v)) sel.add(new Option(name, v));
    sel.value = v;
    applyFont(v);
    toast('ফন্ট যোগ হয়েছে: ' + name);
  } catch (e) {
    console.error(e);
    toast('ফন্ট লোড করা যায়নি');
  }
}

/* ---------- walkthrough ---------- */
const SL = [
  ['স্বাগতম', 'বাংলা, ইংরেজি এবং আরবি লিখুন। আলাদা মোড বদলাতে হবে না।'],
  ['লেখা সাজান', 'লেখার অংশ select করুন। নিচের বারে bold, highlight, ফন্ট, size, alignment, উপরে বা নিচে লেখা বেছে নিন। চালু থাকা বোতাম কালো দেখাবে।'],
  ['পেজ নিজে থেকে তৈরি হয়', 'এক পেজ ভরে গেলে পরের পেজ নিজে শুরু হয়। পেজের ফাঁক ও পৃষ্ঠা নম্বর আপনি যেমন দেখছেন তেমনই থাকে।'],
  ['PDF নিন', 'উপরের PDF বাটনে চাপলে লেখা ঠিক যেমন দেখা যাচ্ছে তেমন PDF হবে। তারপর শেয়ার করে যেখানে খুশি সেভ বা পাঠাতে পারবেন।']
];
function showSlide(i) {
  si = i;
  $('#ob-step').textContent = i + 1;
  $('#ob-t').textContent = SL[i][0];
  $('#ob-p').textContent = SL[i][1];
  $('#dots').innerHTML = SL.map((_, k) => `<span class="${k === i ? 'on' : ''}"></span>`).join('');
  $('#ob-n').textContent = i === SL.length - 1 ? 'শুরু করুন' : 'পরবর্তী';
  $('#ob-s').style.display = i === SL.length - 1 ? 'none' : '';
}
function openHelp() { showSlide(0); $('#ob').classList.add('show'); }
function closeHelp() {
  $('#ob').classList.remove('show');
  try { localStorage.setItem('satr-seen', '1'); } catch (e) { /* ignore */ }
}

/* ---------- events ---------- */
document.querySelectorAll('[data-i]').forEach(el => {
  el.innerHTML = `<svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[el.dataset.i]}</svg>`;
});
$('#ob-n').onclick = () => si < SL.length - 1 ? showSlide(si + 1) : closeHelp();
$('#ob-s').onclick = closeHelp;
$('#help').onclick = openHelp;
$('#pdf').onclick = exportPDF;
$('#undo').onclick = () => fmt('undo');
$('#redo').onclick = () => fmt('redo');
$('#zi').onclick = () => { zm = Math.min(2, zm * 1.2); fit(); };
$('#zo').onclick = () => { zm = Math.max(0.5, zm / 1.2); fit(); };
document.querySelectorAll('.chip').forEach(c => c.onclick = () => setSize(c.dataset.size));
$('#title').addEventListener('input', save);

// keep the editor's selection when tapping toolbar controls
document.addEventListener('mousedown', e => {
  if (e.target.closest && e.target.closest('.ib,.pill,.chip,.sep')) e.preventDefault();
});
$('#tb').addEventListener('click', e => {
  const b = e.target.closest('[data-c]');
  if (b) fmt(b.dataset.c);
});
$('#font').onchange = e => applyFont(e.target.value);
$('#size').onchange = e => applySize(e.target.value);
$('#hl').onchange = e => hilite(e.target.value);
$('#fontIn').onchange = async e => {
  const f = e.target.files[0];
  e.target.value = '';
  if (f) await addFont(f);
};
holder.addEventListener('input', sched);
holder.addEventListener('paste', e => {
  e.preventDefault();
  const t = (e.clipboardData || window.clipboardData).getData('text/plain');
  document.execCommand('insertText', false, t);
});
document.addEventListener('selectionchange', () => {
  const s = getSelection();
  if (!s.rangeCount || !holder.contains(s.anchorNode)) return;
  saved = s.getRangeAt(0).cloneRange();
  cancelAnimationFrame(sraf); sraf = requestAnimationFrame(updateState);
});
addEventListener('resize', () => fit());
if (window.visualViewport) {
  const vv = visualViewport;
  const upd = () => document.documentElement.style.setProperty('--kb', Math.max(0, innerHeight - vv.height - vv.offsetTop) + 'px');
  vv.addEventListener('resize', upd); vv.addEventListener('scroll', upd); upd();
}
addEventListener('error', () => toast('কিছু একটা সমস্যা হয়েছে। লেখা সেভ আছে।'));
addEventListener('unhandledrejection', () => toast('কিছু একটা সমস্যা হয়েছে। লেখা সেভ আছে।'));

/* ---------- start ---------- */
(function init() {
  try { document.execCommand('defaultParagraphSeparator', false, 'div'); } catch (e) { /* ignore */ }
  load();
  reflow();
  updateState();
  if (!localStorage.getItem('satr-seen')) openHelp();
})();
