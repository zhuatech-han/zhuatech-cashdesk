// 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
import assert from "node:assert/strict";
import { randomUUID as key } from "node:crypto";
import { setTimeout as pause } from "node:timers/promises";
assert(process.env.CASH_TEST_ENV);
process.loadEnvFile(process.env.CASH_TEST_ENV);
const url = "http://127.0.0.1:" + process.env.WEB_PORT + "/api/";
let count = 0;
function client() {
  let cookie = "";
  return async (path, body, status = 200, head = true) => {
    const r = await fetch(url + path, {
      headers: {
        cookie,
        "Content-Type": "application/json",
        ...(head ? { "X-Cash": "1" } : {}),
      },
      ...(body ? { method: "POST", body: JSON.stringify(body) } : {}),
    });
    cookie = r.headers.get("set-cookie")?.split(";")[0] || cookie;
    const result = await r.json().catch(() => ({}));
    count++;
    if (status === null) return r.status;
    assert.equal(r.status, status, path + " " + JSON.stringify(result));
    return result;
  };
}
const a = client(),
  b = client(),
  c = client(),
  admin = { login: "admin", password: process.env.ADMIN_PASSWORD };
const race = async (n, fn) => {
  await pause(750);
  const all = await Promise.all(Array.from({ length: n }, (_, i) => fn(i)));
  console.log("race", all);
  assert.equal(all.filter((v) => v === 200).length, 1);
  assert(all.every((v) => [200, 409].includes(v)));
};
await a("current", null, 401);
await a("login", admin, 403, false);
await a("login", { ...admin, password: key() }, 401);
await a("login", admin);
const user = {
  kind: "accounts",
  key: "till" + key().slice(0, 8),
  password: key(),
  title: "测试收银员",
  role: 2,
  org: 1,
  enabled: true,
};
await a("directory", user);
await b("login", { login: user.key, password: user.password });
await b("directory/page?kind=accounts", null, 403);
await b("page?kind=reports", null, 403);
await b("product", {}, 403);
await b("page?kind=products", null, 403);
const item = { code: "69010009", qty: 3, price: 699 };
await race(3, () => a("open", { amount: 10000 }, null));
const sh = (await a("current")).rows[0],
  other = await b("open", { amount: 0 });
const pay = (shift = sh.id) => ({
  token: key(),
  op: "pay",
  basket: key(),
  shift,
  items: [item],
  rate: 50,
  method: "现金",
  tender: 2000,
});
const run = (p, status = 200) => a("checkout", p, status);
await b("checkout", pay(other.id), 403);
await b("checkout", { ...pay(), rate: 100, tender: 3000 }, 409);
await b("checkout", { ...pay(), op: "refund", rate: 100 }, 403);
await b("close", { id: sh.id, amount: 0, revision: 0 }, 409);
await a(
  "product",
  { code: "AB", title: "无效单价", price: 1.01, active: true },
  400,
);
await a(
  "product",
  { code: "AB", title: "无效单价", price: 0, active: true },
  400,
);
const product = (await a("page?kind=products&q=69010009")).rows[0];
await a("product", { ...product, active: true, revision: 0 }, 409);
await pause(800);
for (const [override, code] of [
  [{ tender: 1048 }, 409],
  [{ tender: 1049.5 }, 400],
  [{ rate: 49 }, 400],
  [{ items: [item, item] }, 400],
  [{ items: [{ ...item, qty: -1 }] }, 400],
  [{ items: [{ ...item, price: 1 }] }, 409],
  [{ method: "线下非现金" }, 409],
])
  await run({ ...pay(), ...override }, code);
const p = pay();
const replies = await Promise.all(Array.from({ length: 5 }, () => run(p)));
const ticket = replies[0].ticket;
assert(replies.every((v) => v.ticket === ticket));
assert.equal(replies.filter((v) => !v.replay).length, 1);
console.log("5 retries / 1 sale", ticket);
await run({ ...p, tender: 3000 }, 409);
await run({ ...p, token: key() }, 409);
await b("ticket/" + ticket, null, 403);
let sale = await a("ticket/" + ticket);
assert.equal(sale.due, 1049);
assert.equal(sale.tender - sale.due, 951);
const ret = (taken, qty = 1) => ({
  op: "refund",
  shift: sh.id,
  ticket,
  code: item.code,
  taken,
  qty,
  reason: "包装破损",
  token: key(),
});
await race(4, () => run(ret(0), null));
assert.equal((await a("ticket/" + ticket)).returned, 349);
await run(ret(1, 3), 409);
const refund = ret(1);
await run(refund);
assert((await run(refund)).replay);
await run(ret(2));
await run(ret(3), 409);
sale = await a("ticket/" + ticket);
assert.deepEqual(
  sale.returns.map((v) => v.amount),
  [350, 350, 349],
);
assert.equal(sale.returned, 1049);
const hold = { ...pay(), op: "hold" };
const h = await run(hold);
const close = async () =>
  a(
    "close",
    {
      id: sh.id,
      amount: 10000,
      revision: (await a("current")).rows[0].revision,
    },
    409,
  );
await close();
await race(3, () =>
  run(
    {
      ...hold,
      token: key(),
      ticket: h.ticket,
      op: "pay",
      method: "线下非现金",
      tender: 1049,
    },
    null,
  ),
);
await a("close", { id: sh.id, amount: 10000, revision: 0 }, 409);
const snapshot = (await a("current")).rows[0];
assert.deepEqual(
  [snapshot.cash, snapshot.cash_back, snapshot.offline, snapshot.expected],
  [1049, 1049, 1049, 10000],
);
await a("close", { id: sh.id, amount: 0, revision: snapshot.revision }, 400);
const closeData = { id: sh.id, revision: snapshot.revision, amount: 10000 };
await race(3, () => a("close", closeData, null));
await run(pay(), 409);
const second = await a("open", { amount: 0 });
await run({ ...ret(0, 3), shift: second.id, ticket: h.ticket });
let summary = (await a("current")).rows[0];
assert.equal(summary.offline_back, 1049);
assert.equal(summary.expected, 0);
await race(2, (i) =>
  i
    ? run(pay(second.id), null)
    : a(
        "close",
        { id: second.id, amount: 0, revision: summary.revision },
        null,
      ),
);
summary = (await a("current")).rows[0];
if (summary) {
  assert.equal(summary.cash, 1049);
  await a("close", {
    id: summary.id,
    amount: 1049,
    revision: summary.revision,
  });
}
await b("close", { id: other.id, amount: 0, revision: 0 });
await a("directory", { ...user, existing: true, password: "", enabled: false });
await b("current", null, 401);
await c("login", { login: user.key, password: user.password }, 401);
assert((await a("page?kind=returns")).total >= 4);
assert((await a("directory/page?kind=audit&keyword=refund")).total >= 4);
console.log(count, "HTTP responses checked");
