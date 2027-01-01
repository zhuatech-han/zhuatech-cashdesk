// 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
import { test } from "node:test";
import assert from "node:assert/strict";
import { line, cents, back } from "../frontend/src/common.js";
test("按分输入", () => {
  assert.equal(cents("0.01"), 1);
  assert.equal(cents("5.5"), 550);
  for (const v of ["1e2", "0.001", "-1", "", " 2"])
    assert.equal(cents(v), null);
});
test("按行计价", () => assert.equal(line(699, 3, 50), 1049));
test("尾件补差", () =>
  assert.deepEqual(
    [0, 1, 2].map((taken) => back({ qty: 3, taken, amount: 1049 }, 1)),
    [349, 350, 350],
  ));
