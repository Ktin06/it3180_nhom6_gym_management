// Dựng trang tiến độ Sprint 3: node build.cjs <gốc repo> [thư mục ra]
// Đọc deps.json, gọi gh lấy trạng thái issue và PR, ghi <thư mục ra>/index.html (mặc định: thư mục này).
// Workflow .github/workflows/tien-do.yml chạy file này định kỳ và đăng kết quả lên GitHub Pages.
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const ROOT = path.resolve(process.argv[2]);
const HERE = __dirname;
const gh = (args) => JSON.parse(execFileSync('gh', args, { cwd: ROOT, encoding: 'utf8', maxBuffer: 64 << 20 }));

const deps = JSON.parse(fs.readFileSync(path.join(HERE, 'deps.json'), 'utf8'));
const ROLE = { DV: 'BE #1', HL: 'BE #2', TV: 'BE #3', AT: 'FE #1', GB: 'FE #2', MQ: 'FE #3', PT: 'QA', KT: 'Trưởng nhóm' };
const SHORT = { DV: 'Đức Việt', HL: 'Hùng Lân', TV: 'Trọng Việt', AT: 'Anh Tú', GB: 'Gia Bảo', MQ: 'Minh Quân', PT: 'Phú Trọng', KT: 'Kim Tiến' };
const people = {};
for (const k of ['DV', 'HL', 'TV', 'AT', 'GB', 'MQ', 'PT', 'KT']) people[k] = { name: deps.people[k].name, short: SHORT[k], role: ROLE[k] };

const N = [
  { code: 'S3-10', num: 290, who: 'AT', side: 'frontend', title: 'N1: khung giao diện (route, quyền, menu, trang tạm)', rev: ['GB'], extraRev: 'Hoàng Kim Tiến' },
  { code: 'S3-11', num: 293, who: 'HL', side: 'backend', title: 'N2: hóa đơn nhiều dòng, phân bổ giảm giá', rev: ['TV'], extraRev: 'Hoàng Kim Tiến' },
  { code: 'S3-12', num: 291, who: 'DV', side: 'backend', title: 'N3: AuditLogService ghi nhật ký chung', rev: ['HL'], extraRev: 'Hoàng Kim Tiến' },
  { code: 'S3-13', num: 289, who: 'PT', side: 'backend', title: 'N4: nền backend, thư viện, dữ liệu mẫu', rev: ['KT'] },
  { code: 'S3-14', num: 292, who: 'MQ', side: 'backend', title: 'N5: phát sự kiện CheckinRecordedEvent', rev: ['DV'], extraRev: 'Hoàng Kim Tiến' },
].map((t) => ({ ...t, start: 2, due: 3, waits: [], type: 'chore', screens: null, dueText: null }));

const tasks = [...N, ...deps.tasks.map((t) => ({ code: t.code, num: t.num, who: t.who, side: t.side, type: t.type, title: t.title, start: t.start, due: t.due, dueText: t.dueText, waits: t.waits, rev: t.rev, extraRev: t.extraRev, screens: t.screens }))];

const issues = gh(['issue', 'list', '--state', 'all', '--limit', '200', '--json', 'number,state,closedAt']);
const prs = gh(['pr', 'list', '--state', 'all', '--limit', '100', '--json', 'number,state,body,title,headRefName,reviewDecision,mergedAt']);
const vnDay = (iso) => {
  const f = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh', month: 'numeric', day: 'numeric' }).formatToParts(new Date(iso));
  const m = +f.find((x) => x.type === 'month').value, d = +f.find((x) => x.type === 'day').value;
  return m === 12 ? d : m < 12 ? 1 : 32;
};
const issueBy = Object.fromEntries(issues.map((i) => [i.number, i]));
for (const pr of prs) {
  pr.refs = [...(pr.body || '').matchAll(/(?:close[sd]?|fix(?:e[sd])?|resolve[sd]?)\s*:?\s*#(\d+)/gi)].map((m) => +m[1]);
  pr.codes = ((pr.title + ' ' + pr.headRefName).match(/S[23]-\d+[ab]?/gi) || []).map((s) => s.toUpperCase());
}
for (const t of tasks) {
  const is = issueBy[t.num];
  const cands = prs.filter((p) => p.state !== 'CLOSED' && (p.refs.includes(t.num) || p.codes.includes(t.code.toUpperCase())));
  const pr = cands.find((p) => p.state === 'OPEN') || cands.find((p) => p.state === 'MERGED') || null;
  t.pr = pr ? { number: pr.number, state: pr.state, review: pr.reviewDecision } : null;
  if (is && is.state === 'CLOSED') { t.status = 'done'; t.doneDay = vnDay(is.closedAt); }
  else if (pr && pr.state === 'MERGED') { t.status = 'done'; t.doneDay = vnDay(pr.mergedAt); }
  else if (pr && pr.reviewDecision === 'CHANGES_REQUESTED') t.status = 'changes';
  else if (pr) t.status = 'review';
  else t.status = 'todo';
}
const now = new Date();
const snap = new Intl.DateTimeFormat('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric', hour12: false }).format(now);
const data = { repo: 'Ktin06/it3180_nhom6_gym_management', snapshot: snap, snapDay: vnDay(now.toISOString()), people, tasks };
const json = JSON.stringify(data).replace(/</g, '\\u003c');
const html = fs.readFileSync(path.join(HERE, 'template.html'), 'utf8').replace('/*DATA*/', () => json);
const OUT = path.resolve(process.argv[3] || HERE);
fs.mkdirSync(OUT, { recursive: true });
const page = /^\s*<!doctype/i.test(html) ? html
  : `<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
</head>
<body>
${html}
</body>
</html>
`;
fs.writeFileSync(path.join(OUT, 'index.html'), page);
const c = (s) => tasks.filter((t) => t.status === s).length;
console.log(`${tasks.length} việc · xong ${c('done')} · chờ duyệt ${c('review')} · cần sửa ${c('changes')} · chưa PR ${c('todo')} · chụp ${snap}`);

// Tóm tắt: chạy đúng phần tính toán của trang trên một DOM giả, in ra chữ.
{
  const vm = require('node:vm');
  const els = {};
  const el = (id) => (els[id] ??= { innerHTML: '', textContent: id === 'data' ? json : '', addEventListener() {}, scrollIntoView() {}, scrollTo() {} });
  const sandbox = { document: { getElementById: el, addEventListener() {} }, window: { matchMedia: () => ({ matches: false }) }, Intl, Date, Math, JSON, Object, Set, String, Number };
  const script = html.split('<script>')[1].split('</script>')[0];
  vm.runInNewContext(script, sandbox);
  const text = (h) => h.replace(/<br>/g, ' ').replace(/<[^>]+>/g, ' ').replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim();
  const items = (h) => [...h.matchAll(/<li>([\s\S]*?)<\/li>/g)].map((m) => '  - ' + text(m[1]));
  console.log('\n== Số liệu ==\n' + text(els.stats.innerHTML));
  const panels = els.action.innerHTML.split('<div class="panel">').slice(1);
  for (const p of panels) {
    const h = text(p.split('</h3>')[0]);
    console.log(`\n== ${h} ==`);
    const li = items(p);
    console.log(li.length ? li.join('\n') : '  (không có)');
  }
  const chains = els.chains.innerHTML.split('<div class="chain">').slice(1).map((c) => {
    const nodes = [...c.matchAll(/class="code">([^<]+)<\/span><span class="who">([^<]+)/g)].map((m) => `${m[1]} (${m[2]})`);
    return '  - ' + nodes.join(' → ') + (c.includes('vượt code freeze') ? '  [DỰ KIẾN VƯỢT CODE FREEZE]' : '');
  });
  console.log('\n== Chuỗi găng ==\n' + (chains.join('\n') || '  (không có)'));
  const near = els.chains.innerHTML.split('Sát găng')[1] || '';
  console.log('\n== Sát găng (dư 1 ngày) ==\n' + (items(near).join('\n') || '  (không có)'));
  const rows = [...els.blockers.innerHTML.matchAll(/<tr class="click"[^>]*>([\s\S]*?)<\/tr>/g)].slice(0, 6).map((m) => '  - ' + text(m[1]));
  console.log('\n== Chặn nhiều người nhất (6 đầu) ==\n' + (rows.join('\n') || '  (không có)'));
}
