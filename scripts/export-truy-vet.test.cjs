// Kiểm thử hồi quy cho cách script ma trận đọc tên kiểm thử. Chạy ở gốc repo:
//   node --test scripts/export-truy-vet.test.cjs
const test = require('node:test');
const assert = require('node:assert/strict');
const { javaTests, vitestTests } = require('./export-truy-vet.cjs');

const labels = (list) => list.map((t) => t.label);

test('Vitest: đọc it.each, test lồng trong describe và tên có dấu ) lẻ', () => {
  const src = `describe('nhóm', () => {
  it.each([[1, 2]])('TC-F1.1.1-01a: bảng %s', () => {})
  it.each<Role>([['A']])('TC-F1.1.1-01b: có kiểu', () => {})
  test('TC-F1.1.1-01c: 1) Không có token )', () => {})
})`;
  assert.deepEqual(labels(vitestTests(src)), [
    'nhóm', 'TC-F1.1.1-01a: bảng %s', 'TC-F1.1.1-01b: có kiểu', 'TC-F1.1.1-01c: 1) Không có token )',
  ]);
});

test('Vitest: bỏ qua lời gọi nằm trong chú thích và trong chuỗi', () => {
  const src = `// it.each([1])('TC-F99.1.1-01a: commented example', () => {})
/* test('TC-F99.1.1-01b: trong khối chú thích', () => {}) */
const s = "it('TC-F99.1.1-01c: trong chuỗi', () => {})"
it('TC-F1.1.1-01a: thật', () => {}) // it('TC-F99.1.1-01d: cuối dòng')`;
  assert.deepEqual(labels(vitestTests(src)), ['TC-F1.1.1-01a: thật']);
});

test('Vitest: regex chứa dấu nháy không làm treo và không che kiểm thử phía sau', () => {
  const src = `const validName = /^[A-Z']+$/i
const path = /a\\/b"[/]/g
it('TC-F1.1.1-01a: sau regex', () => { expect(validName.test("O'NEIL")).toBe(true) })
const half = total / 2; it('TC-F1.1.1-01b: sau phép chia', () => {})`;
  assert.deepEqual(labels(vitestTests(src)), ['TC-F1.1.1-01a: sau regex', 'TC-F1.1.1-01b: sau phép chia']);
});

test('Vitest: chú thích trước regex không che các kiểm thử ở những dòng sau', () => {
  for (const comment of ['/* họ */', '// họ\n', '/* họ */ // cho phép dấu nháy\n']) {
    const src = `const validName = ${comment} /^[A-Z']+$/i
it('TC-F1.1.1-01a: tên hợp lệ', () => {})
test('TC-F1.1.1-01b: tên không hợp lệ', () => {})`;
    assert.deepEqual(labels(vitestTests(src)), [
      'TC-F1.1.1-01a: tên hợp lệ', 'TC-F1.1.1-01b: tên không hợp lệ',
    ], comment);
  }
});

test('Vitest: phân biệt regex và phép chia sau chú thích trong bảng it.each', () => {
  const src = `it.each([[/* mẫu */ /[)']/, total /* chia đôi */ / 2]])('TC-F1.1.1-01a: bảng dữ liệu', () => {})
it('TC-F1.1.1-01b: sau bảng', () => {})`;
  assert.deepEqual(labels(vitestTests(src)), ['TC-F1.1.1-01a: bảng dữ liệu', 'TC-F1.1.1-01b: sau bảng']);
});

test('Vitest: thẻ đóng JSX và phép chia ở cuối dòng không che kiểm thử', () => {
  const src = `render(<p>Tên</p>); it('TC-F1.1.1-01a: sau JSX', () => {})
const n = i++ / 2
it('TC-F1.1.1-01b: dòng sau phép chia', () => {})`;
  assert.deepEqual(labels(vitestTests(src)), ['TC-F1.1.1-01a: sau JSX', 'TC-F1.1.1-01b: dòng sau phép chia']);
});

test('Vitest: chuỗi hoặc regex không đóng ở cuối file vẫn dừng', () => {
  assert.deepEqual(labels(vitestTests(`it('TC-F1.1.1-01a: ok', () => {})\nconst x = 'chưa đóng`)), ['TC-F1.1.1-01a: ok']);
  assert.deepEqual(vitestTests('const r = /[a-z\'/'), []);
});

test('JUnit: DisplayName bỏ chuỗi trong chú thích, nối các chuỗi thật', () => {
  const src = `class A {
  @Test
  @DisplayName(/* "TC-F99.1.1-01a" */ "TC-F6.4.1-08z: valid")
  void a() {}

  @Test
  @DisplayName("TC-F6.4.1-08y: " // "TC-F99.1.1-01b"
      + "ghép hai chuỗi")
  void b() {}

  @ParameterizedTest
  @DisplayName("""
      TC-F6.4.1-08x: khối văn bản""")
  void c() {}

  void khongPhaiTest() {}
}`;
  assert.deepEqual(javaTests(src), [
    { name: 'a', label: 'TC-F6.4.1-08z: valid' },
    { name: 'b', label: 'TC-F6.4.1-08y: ghép hai chuỗi' },
    { name: 'c', label: '\n      TC-F6.4.1-08x: khối văn bản' },
  ]);
});
