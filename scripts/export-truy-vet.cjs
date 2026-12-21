#!/usr/bin/env node
// Sinh ma trận truy vết Chức năng → UC → US → AC → TC (ADR 0012).
// Đọc mã UC, US, AC, BR trong docs/requirements/srs/ (và specs/*/spec.md của chức năng chưa có SRS) và mã TC trong tên kiểm thử
// (JUnit @DisplayName, Vitest it/test/describe), rồi ghi docs/testing/ma-tran-truy-vet.md.
//
// Chạy ở gốc repo:
//   node scripts/export-truy-vet.cjs           # sinh lại file ma trận
//   node scripts/export-truy-vet.cjs --check   # chỉ kiểm tra; lỗi (TC trỏ AC không tồn tại) thì thoát mã 1, mã TC trùng chỉ cảnh báo
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '..');
const SRS_DIR = path.join(root, 'docs/requirements/srs');
const SPECS_DIR = path.join(root, 'specs');
const OUT = path.join(root, 'docs/testing/ma-tran-truy-vet.md');
const TEST_DIRS = [
  { dir: path.join(root, 'backend/src/test/java'), kind: 'java' },
  { dir: path.join(root, 'frontend/src'), kind: 'vitest' },
];
const checkOnly = process.argv.includes('--check');

const TC_RE = /TC-F(\d+)\.(\d+)\.(\d+)-(\d\d)([a-z])/g;
// Ba kiểu mã BR của ADR 0012, mục 5: BR-F3-06, BR-F4.7, BR-F8.6-03.
const BR_RE = /BR-F\d+(?:[-.]\d+)+/g;
const brCodes = (text) => [...text.matchAll(BR_RE)].map((m) => m[0]);
const rel = (p) => path.relative(root, p).split(path.sep).join('/');
const fNum = (code) => Number(/F(\d+)/.exec(code)[1]);
const byCode = (a, b) => a.localeCompare(b, 'en', { numeric: true });

function walk(dir, accept, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name === 'node_modules' || entry.name.startsWith('.')) continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, accept, out);
    else if (accept(entry.name)) out.push(full);
  }
  return out;
}

// ---------------------------------------------------------------- SRS
// Đường dẫn (tính từ gốc repo) của các file đặc tả cần đọc:
// - mọi file SRS trong docs/requirements/srs/;
// - specs/<số>-f<số F>-.../spec.md của chức năng CHƯA có file SRS. Chức năng làm bằng Spec Kit giữ đặc tả
//   ở specs/ trong lúc làm, đến code freeze mới dựng file SRS; khi đã có SRS thì chỉ đọc SRS để không trùng mã.
function srsFiles() {
  const srs = fs.readdirSync(SRS_DIR).filter((f) => /^dac-ta-use-case-f\d+-.*\.md$/.test(f));
  const hasSrs = new Set(srs.map((f) => Number(/^dac-ta-use-case-f(\d+)-/.exec(f)[1])));
  const out = srs.map((f) => `docs/requirements/srs/${f}`);
  if (fs.existsSync(SPECS_DIR)) {
    for (const dir of fs.readdirSync(SPECS_DIR)) {
      const m = /^\d+-f(\d+)-/.exec(dir);
      const spec = path.join(SPECS_DIR, dir, 'spec.md');
      if (m && !hasSrs.has(Number(m[1])) && fs.existsSync(spec)) out.push(rel(spec));
    }
  }
  return out;
}

function readSrs() {
  const ucs = new Map(); // UC-F3.1 -> {code, name, file, uss: []}
  const uss = new Map(); // US-F3.1.1 -> {code, name, uc, br, issue, acs: []}
  const acs = new Map(); // AC-F3.1.1-01 -> {code, name, us, br, dropped}
  for (const file of srsFiles()) {
    const lines = fs.readFileSync(path.join(root, file), 'utf8').replace(/\r\n/g, '\n').split('\n');
    let uc = null;
    let us = null;
    for (const line of lines) {
      let m = /^###\s+[\d.]*\s*(UC-F\d+\.\d+):\s*(.+?)\s*$/.exec(line);
      if (m) {
        uc = { code: m[1], name: m[2], file, uss: [] };
        ucs.set(uc.code, uc);
        us = null;
        continue;
      }
      m = /^#{4,6}\s+(US-F\d+\.\d+\.\d+):\s*(.+?)\s*$/.exec(line);
      if (m) {
        us = { code: m[1], name: m[2], uc: uc ? uc.code : null, br: [], issue: '', acs: [] };
        uss.set(us.code, us);
        if (uc) uc.uss.push(us.code);
        continue;
      }
      if (us) {
        m = /^- \*\*BR liên quan:\*\*\s*(.*)$/.exec(line);
        if (m) us.br = brCodes(m[1]);
        m = /^- \*\*Issue:\*\*\s*(.*)$/.exec(line);
        if (m) us.issue = m[1].trim();
      }
      m = /^\s*- \*\*(AC-F\d+\.\d+\.\d+-\d\d):\s*(.+?)\*\*(.*)$/.exec(line);
      if (m) {
        const owner = m[1].replace(/^AC-(F[\d.]+)-\d\d$/, 'US-$1');
        const ac = {
          code: m[1],
          name: m[2].trim(),
          us: owner,
          br: brCodes(m[3]),
          dropped: /\(bỏ ngày/.test(m[2] + m[3]),
        };
        if (acs.has(ac.code)) ac.duplicate = true;
        acs.set(ac.code, ac);
        if (uss.has(owner)) uss.get(owner).acs.push(ac.code);
      }
    }
  }
  return { ucs, uss, acs };
}

// ---------------------------------------------------------------- Kiểm thử
const QUOTE = /["'`]/;

// Vị trí ngay sau khoảng trắng và chú thích, tính từ i.
function skipBlank(text, i) {
  if (i >= text.length) return text.length; // lastIndex vượt cuối chuỗi thì regex sticky trả về 0, gây quét lại từ đầu
  const re = /(?:\s+|\/\/[^\n]*|\/\*[\s\S]*?\*\/)*/y;
  re.lastIndex = i;
  re.exec(text);
  return re.lastIndex;
}

// text[i] mở một chuỗi ('…', "…", `…`, hoặc khối """…""" của Java): trả vị trí ngay sau dấu đóng.
function skipString(text, i) {
  const quote = text.startsWith('"""', i) ? '"""' : text[i];
  let j = i + quote.length;
  while (j < text.length && !text.startsWith(quote, j)) j += text[j] === '\\' ? 2 : 1;
  return Math.min(j + quote.length, text.length);
}

// text[i] là '/': có phải mở một regex literal của JS/TS không (như /^[A-Z']+$/i)? Đúng khi ký tự có nghĩa đứng
// trước là toán tử, dấu mở ngoặc, dấu phẩy… hoặc từ khóa như return; sau tên biến, số, ) hay ] thì là phép chia.
// Không tính dấu < vì </p> là thẻ đóng JSX, không phải regex.
// prev là vị trí ngay trước khi bỏ qua khoảng trắng và chú thích bằng skipBlank().
function isRegexStart(text, i, prev) {
  if (text[i] !== '/' || text[i + 1] === '/' || text[i + 1] === '*') return false;
  if (prev < 0) return true;
  if (/[(,=:[!&|?{};+\-*%>~^]/.test(text[prev])) return true;
  const word = /[\w$]+$/.exec(text.slice(Math.max(0, prev - 10), prev + 1));
  return Boolean(word && /^(return|typeof|case|in|of|void|delete|throw|new|await|yield)$/.test(word[0]));
}

// text[i] mở một regex literal: trả vị trí ngay sau cờ (g, i, …). Dấu / trong [...] không kết thúc regex.
// Tới cuối dòng mà chưa gặp / đóng thì dừng ở đó, không đọc cờ: có thể đó là phép chia bị đoán nhầm.
function skipRegex(text, i) {
  let j = i + 1;
  let inClass = false;
  while (j < text.length && text[j] !== '\n') {
    if (text[j] === '\\') j += 2;
    else {
      if (text[j] === '[') inClass = true;
      else if (text[j] === ']') inClass = false;
      else if (text[j] === '/' && !inClass) break;
      j++;
    }
  }
  if (text[j] !== '/') return j;
  j++;
  while (j < text.length && /[a-z]/i.test(text[j])) j++;
  return j;
}

// text[i] là dấu mở: trả vị trí ngay sau dấu đóng tương ứng. Dấu ngoặc nằm trong chuỗi và chú thích không tính,
// nên tên kiểm thử có dấu ) lẻ như "1) Không có token" vẫn đọc đúng.
function skipBalanced(text, i, open, close) {
  let depth = 0;
  while (i < text.length) {
    const prev = i - 1;
    i = skipBlank(text, i);
    if (i >= text.length) break;
    if (QUOTE.test(text[i])) i = skipString(text, i);
    else if (isRegexStart(text, i, prev)) i = skipRegex(text, i);
    else {
      if (text[i] === open) depth++;
      else if (text[i] === close && text[i - 1] !== '=' && --depth === 0) return i + 1;
      i++;
    }
  }
  return i;
}

// Nội dung các chuỗi "…" (kể cả khối """…""") nằm giữa from và to, bỏ qua chú thích: dùng cho @DisplayName("a" + "b").
function stringsBetween(text, from, to) {
  const out = [];
  let i = from;
  while (i < to) {
    const next = skipBlank(text, i);
    if (next > i) { i = next; continue; }
    if (text[i] === '"') {
      const q = text.startsWith('"""', i) ? 3 : 1;
      const end = skipString(text, i);
      out.push(text.slice(i + q, end - q));
      i = end;
    } else i++;
  }
  return out;
}

// Các phương thức kiểm thử JUnit trong một file: [{name, label}], label là nội dung @DisplayName (rỗng nếu không có).
function javaTests(text) {
  const out = [];
  let names = new Set(); // chú thích Java (annotation) đang đứng ngay trước khai báo
  let label = '';
  const reset = () => { names = new Set(); label = ''; };
  const annotation = /@([A-Za-z_][\w.]*)/y;
  const method = /(?:(?:public|protected|private|static|final)\s+)*void\s+(\w+)\s*\(/y;
  const word = /\w+/y;
  let i = 0;
  while ((i = skipBlank(text, i)) < text.length) {
    annotation.lastIndex = method.lastIndex = word.lastIndex = i;
    let m = annotation.exec(text);
    if (m) {
      const name = m[1].split('.').pop();
      names.add(name);
      i = annotation.lastIndex;
      const open = skipBlank(text, i);
      if (text[open] === '(') {
        i = skipBalanced(text, open, '(', ')');
        if (name === 'DisplayName') {
          label = stringsBetween(text, open + 1, i - 1).join('');
        }
      }
      continue;
    }
    if (names.size > 0 && (m = method.exec(text))) {
      if (['Test', 'ParameterizedTest', 'RepeatedTest'].some((n) => names.has(n))) out.push({ name: m[1], label });
      i = method.lastIndex;
    } else if (QUOTE.test(text[i])) i = skipString(text, i);
    else i = word.exec(text) ? word.lastIndex : i + 1;
    reset();
  }
  return out;
}

// Các lời gọi it, test, describe trong một file Vitest, gồm cả dạng .each(bảng dữ liệu)('tên', …): [{fn, label}].
// Quét lần lượt như javaTests: bỏ qua chú thích (// …, /* … */) và nội dung chuỗi, nên lời gọi nằm trong chú thích
// hay trong chuỗi không bị tính là kiểm thử.
function vitestTests(text) {
  const out = [];
  const call = /(it|test|describe)(\.each\b)?\s*(?=[(<])/y;
  const word = /[\w$.]+/y;
  let i = 0;
  while (i < text.length) {
    const prev = i - 1;
    i = skipBlank(text, i);
    if (i >= text.length) break;
    call.lastIndex = i;
    const m = call.exec(text);
    if (m) {
      i = call.lastIndex; // không nhảy qua đối số: it, test lồng trong describe vẫn được quét
      let j = i;
      if (m[2]) {
        if (text[j] === '<') j = skipBlank(text, skipBalanced(text, j, '<', '>')); // kiểu: it.each<Role>(…)
        if (text[j] !== '(') continue;
        j = skipBlank(text, skipBalanced(text, j, '(', ')')); // bảng dữ liệu
      }
      if (text[j] !== '(') continue;
      j = skipBlank(text, j + 1);
      if (j < text.length && QUOTE.test(text[j])) out.push({ fn: m[1], label: text.slice(j + 1, skipString(text, j) - 1) });
      continue;
    }
    if (QUOTE.test(text[i])) i = skipString(text, i);
    else if (isRegexStart(text, i, prev)) i = skipRegex(text, i);
    else {
      word.lastIndex = i;
      i = word.exec(text) ? word.lastIndex : i + 1;
    }
  }
  return out;
}

function readTests() {
  const tcs = []; // {code, ac, label, where, test} – test: số thứ tự kiểm thử, để biết một mã dùng cho mấy kiểm thử
  let testId = 0;
  const untagged = new Map(); // file -> số kiểm thử không mang mã TC
  const tag = (file, label, where) => {
    testId++;
    const codes = [...label.matchAll(TC_RE)].map((m) => m[0]);
    if (codes.length === 0) {
      untagged.set(file, (untagged.get(file) || 0) + 1);
      return;
    }
    for (const code of codes) {
      tcs.push({ code, ac: code.replace(/^TC-/, 'AC-').replace(/[a-z]$/, ''), label, where, test: testId });
    }
  };
  for (const { dir, kind } of TEST_DIRS) {
    const files = walk(dir, (n) => (kind === 'java' ? n.endsWith('Test.java') : /\.test\.tsx?$/.test(n)));
    for (const file of files) {
      const text = fs.readFileSync(file, 'utf8').replace(/\r\n/g, '\n');
      const r = rel(file);
      if (kind === 'java') {
        const cls = path.basename(file, '.java');
        for (const t of javaTests(text)) tag(r, t.label, `${cls}#${t.name}`);
      } else {
        for (const t of vitestTests(text)) {
          if (t.fn === 'describe' && t.label.search(TC_RE) < 0) continue; // describe không mang mã chỉ để gom nhóm
          tag(r, t.label, `${r.replace(/^frontend\/src\//, '')} › ${t.label.slice(0, 60)}`);
        }
      }
    }
  }
  return { tcs, untagged };
}

// ---------------------------------------------------------------- Xuất báo cáo
function build() {
  const { ucs, uss, acs } = readSrs();
  const { tcs, untagged } = readTests();
  const tcByAc = new Map();
  for (const tc of tcs) {
    if (!tcByAc.has(tc.ac)) tcByAc.set(tc.ac, []);
    tcByAc.get(tc.ac).push(tc);
  }
  const live = [...acs.values()].filter((a) => !a.dropped);
  const missing = live.filter((a) => !tcByAc.has(a.code)).sort((a, b) => byCode(a.code, b.code));
  const orphans = tcs.filter((t) => !acs.has(t.ac) || acs.get(t.ac).dropped).sort((a, b) => byCode(a.code, b.code));
  const duplicates = [...acs.values()].filter((a) => a.duplicate).map((a) => a.code);
  const shared = [...Map.groupBy(tcs, (t) => t.code).entries()]
    .filter(([, list]) => new Set(list.map((t) => t.test)).size > 1)
    .sort((a, b) => byCode(a[0], b[0]));
  const usWithoutUc = [...uss.values()].filter((u) => !u.uc || !ucs.has(u.uc)).map((u) => u.code);

  const L = [];
  const p = (s = '') => L.push(s);
  p('# Ma trận truy vết UC → US → AC → TC');
  p();
  p('> **File sinh tự động, không sửa tay.** Chạy `node scripts/export-truy-vet.cjs` ở gốc repo để sinh lại.');
  p('> Nguồn: mã UC, US, AC, BR trong `docs/requirements/srs/` (chức năng chưa có SRS: `specs/*/spec.md`); mã TC trong tên kiểm thử backend (JUnit `@DisplayName`)');
  p('> và frontend (Vitest `it`, `test`, `describe`). Quy ước và cách dùng: [README](README.md), [ADR 0012](../decisions/0012-quy-uoc-ma-truy-vet.md).');
  p();

  // 1. Tổng quan
  p('## 1. Tổng quan theo chức năng');
  p();
  p('| Chức năng | UC | US | AC | AC đã có TC | AC chưa có TC | TC |');
  p('| --- | --- | --- | --- | --- | --- | --- |');
  const fs_ = [...new Set([...ucs.keys()].map(fNum))].sort((a, b) => a - b);
  let tot = { uc: 0, us: 0, ac: 0, ok: 0, tc: 0 };
  for (const f of fs_) {
    const fUc = [...ucs.values()].filter((u) => fNum(u.code) === f);
    const fUs = [...uss.values()].filter((u) => fNum(u.code) === f);
    const fAc = live.filter((a) => fNum(a.code) === f);
    const ok = fAc.filter((a) => tcByAc.has(a.code)).length;
    const nTc = tcs.filter((t) => fNum(t.code) === f && acs.has(t.ac)).length;
    tot = { uc: tot.uc + fUc.length, us: tot.us + fUs.length, ac: tot.ac + fAc.length, ok: tot.ok + ok, tc: tot.tc + nTc };
    p(`| F${f} | ${fUc.length} | ${fUs.length} | ${fAc.length} | ${ok} | ${fAc.length - ok} | ${nTc} |`);
  }
  p(`| **Tổng** | **${tot.uc}** | **${tot.us}** | **${tot.ac}** | **${tot.ok}** | **${tot.ac - tot.ok}** | **${tot.tc}** |`);
  p();
  p('Chức năng có US = 0 là chức năng chưa viết lại SRS theo ADR 0012 (chưa có mã US, AC).');
  p();

  // 2. Lỗi cần sửa
  p('## 2. Lỗi cần sửa');
  p();
  p('### 2.1. TC trỏ tới AC không tồn tại hoặc đã bỏ');
  p();
  if (orphans.length === 0) p('Không có.');
  else {
    p('| TC | AC không tìm thấy | Kiểm thử |');
    p('| --- | --- | --- |');
    for (const t of orphans) p(`| ${t.code} | ${t.ac} | \`${t.where}\` |`);
  }
  p();
  p('### 2.2. Mã AC bị trùng trong SRS');
  p();
  p(duplicates.length ? duplicates.map((c) => `- ${c}`).join('\n') : 'Không có.');
  p();
  p('### 2.3. US không nằm dưới UC nào');
  p();
  p(usWithoutUc.length ? usWithoutUc.map((c) => `- ${c}`).join('\n') : 'Không có.');
  p();

  p('### 2.4. Mã TC dùng cho nhiều kiểm thử (cảnh báo)');
  p();
  if (shared.length === 0) p('Không có.');
  else {
    p('Mỗi kiểm thử cần một mã riêng ([README, mục 2](README.md#2-đặt-mã-tc)). Đây là cảnh báo, không làm `--check` báo lỗi.');
    p();
    p('| TC | Các kiểm thử đang dùng |');
    p('| --- | --- |');
    for (const [code, list] of shared) p(`| ${code} | ${list.map((t) => `\`${t.where}\``).join('<br>')} |`);
  }
  p();

  // 3. AC chưa có TC
  p('## 3. AC chưa có TC');
  p();
  p('Một US chỉ đủ điều kiện nghiệm thu và đóng khi không còn AC nào của nó trong bảng này ([CONTRIBUTING.md, mục 5](../../CONTRIBUTING.md#5-định-nghĩa-hoàn-thành)).');
  p();
  if (missing.length === 0) p('Không có.');
  else {
    p('| AC | Tên | US |');
    p('| --- | --- | --- |');
    for (const a of missing) p(`| ${a.code} | ${a.name} | ${a.us} |`);
  }
  p();

  // 4. Cây xuôi
  p('## 4. Cây xuôi: chức năng → UC → US → AC → TC');
  p();
  for (const f of fs_) {
    const fUc = [...ucs.values()].filter((u) => fNum(u.code) === f).sort((a, b) => byCode(a.code, b.code));
    const fUs = fUc.flatMap((u) => u.uss);
    if (fUs.length === 0) continue;
    p(`### F${f}`);
    p();
    for (const uc of fUc) {
      p(`- **${uc.code}** ${uc.name}`);
      for (const usCode of uc.uss) {
        const us = uss.get(usCode);
        const done = us.acs.filter((c) => !acs.get(c).dropped).every((c) => tcByAc.has(c));
        p(`  - **${us.code}** ${us.name}${us.issue ? ` (${us.issue})` : ''}${done && us.acs.length ? ' ✅ mọi AC có TC' : ''}`);
        for (const acCode of us.acs) {
          const ac = acs.get(acCode);
          const list = tcByAc.get(acCode) || [];
          const mark = ac.dropped ? ' _(đã bỏ)_' : list.length ? '' : ' ❌ chưa có TC';
          p(`    - ${ac.code} ${ac.name}${ac.br.length ? ` (${ac.br.join(', ')})` : ''}${mark}`);
          for (const t of list.sort((a, b) => byCode(a.code, b.code))) p(`      - ${t.code} \`${t.where}\``);
        }
      }
    }
    p();
  }

  // 5. Bảng ngược
  p('## 5. Bảng ngược: TC → AC → US → UC → BR');
  p();
  p('Dùng khi một kiểm thử báo lỗi: tìm mã TC để biết nó vi phạm AC, US và quy tắc nghiệp vụ nào.');
  p();
  p('| TC | AC | US | UC | BR | Kiểm thử |');
  p('| --- | --- | --- | --- | --- | --- |');
  for (const t of tcs.filter((x) => acs.has(x.ac)).sort((a, b) => byCode(a.code, b.code))) {
    const ac = acs.get(t.ac);
    const us = uss.get(ac.us);
    const br = [...new Set([...(ac.br || []), ...((us && us.br) || [])])].join(', ');
    p(`| ${t.code} | ${ac.code} | ${ac.us} | ${us ? us.uc : ''} | ${br} | \`${t.where}\` |`);
  }
  p();

  // 6. Kiểm thử chưa gắn mã
  const untaggedTotal = [...untagged.values()].reduce((a, b) => a + b, 0);
  p('## 6. Kiểm thử chưa mang mã TC');
  p();
  p(`Có ${untaggedTotal} kiểm thử chưa mang mã TC. Gồm kiểm thử thuần kỹ thuật (JWT, cấu hình, ràng buộc database; được phép ghi mã \`S…\` hay \`BR-…\` thay mã TC) và kiểm thử của chức năng chưa gắn mã.`);
  p();
  p('| File | Số kiểm thử |');
  p('| --- | --- |');
  for (const [file, n] of [...untagged.entries()].sort((a, b) => byCode(a[0], b[0]))) p(`| \`${file}\` | ${n} |`);
  p();

  return {
    text: L.join('\n'),
    warnings: shared.map(([code, list]) => `Cảnh báo: ${code} dùng cho ${list.length} kiểm thử: ${list.map((t) => t.where).join('; ')}`),
    errors: orphans.length + duplicates.length + usWithoutUc.length,
    summary: `${tot.uc} UC, ${tot.us} US, ${tot.ac} AC (${tot.ok} có TC, ${tot.ac - tot.ok} chưa có), ${tot.tc} TC, ${untaggedTotal} kiểm thử chưa gắn mã; lỗi: ${orphans.length} TC trỏ sai, ${duplicates.length} AC trùng, ${usWithoutUc.length} US lạc; cảnh báo: ${shared.length} mã TC trùng`,
  };
}

module.exports = { javaTests, vitestTests };
if (require.main !== module) return;

const result = build();
for (const w of result.warnings) console.warn(w);
console.log(result.summary);
if (!checkOnly) {
  fs.writeFileSync(OUT, result.text, 'utf8');
  console.log('Đã ghi', rel(OUT));
}
if (result.errors > 0) process.exitCode = 1;
