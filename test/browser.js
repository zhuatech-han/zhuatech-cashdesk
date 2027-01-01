// 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
import { chromium } from "playwright";
import assert from "node:assert/strict";
import { mkdirSync } from "node:fs";
assert(process.env.CASH_TEST_ENV);
process.loadEnvFile(process.env.CASH_TEST_ENV);
const url = "http://127.0.0.1:" + process.env.WEB_PORT;
const browser = await chromium.launch({
  channel: process.env.CHANNEL || "msedge",
});
const p = await browser.newPage({
  locale: "zh-CN",
  timezoneId: "Asia/Shanghai",
});
p.setDefaultTimeout(12000);
const errors = [];
p.on("pageerror", (e) => errors.push(e.message));
const loc = (s) => p.locator(s).filter({ visible: true }),
  btn = (name) => p.getByRole("button", { name, exact: true }),
  click = async (name) => btn(name).first().click(),
  field = (name, v) =>
    p
      .getByLabel(name, { exact: false })
      .filter({ visible: true })
      .first()
      .fill(String(v));
const size = (width) =>
  p.setViewportSize({
    width,
    height: { 1440: 900, 1366: 768, 390: 844 }[width] || 800,
  });
const widths = [320, 360, 390, 420, 421, 720, 721, 768, 1366, 1440];
const shot = async (name, publish = true) => {
  await p.evaluate(() => document.fonts.ready);
  assert(
    await p.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    name + " overflow",
  );
  const folder = publish ? "docs/images" : "review/screens";
  mkdirSync(folder, { recursive: true });
  await p.screenshot({ path: folder + "/" + name + ".png" });
  console.log(name, "OK");
};
async function menu(k) {
  if (p.viewportSize().width <= 720) await click("导航菜单");
  await p.locator('[data-menu="' + k + '"]').click();
  await p
    .locator('[data-menu="' + k + '"][aria-current]')
    .waitFor({ state: "attached" });
}
try {
  console.log("Browser", browser.version());
  await size(1440);
  await p.goto(url);
  await btn("登录").waitFor();
  await shot("login");
  await field("员工账号", "admin");
  await field("密码", process.env.ADMIN_PASSWORD);
  await click("登录");
  await menu("products");
  await loc(".ledger td,.mobile-record-list article").first().waitFor();
  for (const w of widths) {
    await size(w);
    assert.equal(await loc(".mobile-record-list").count(), Number(w <= 720));
    await shot("products-" + w, [360, 390, 1366, 1440].includes(w));
    if ([390, 1440].includes(w)) {
      await click("下一页");
      await btn("手提纸袋").first().waitFor();
      await field("关键词", "69010001");
      await loc(".filters input").press("Enter");
      await click("原味鲜牛奶 250 ml");
      await shot("detail-" + w);
      await loc(".record-drawer").getByRole("button", { name: "编辑" }).click();
      await shot("edit-" + w);
      await field("单价", "0.001");
      await click("保存");
      await loc("dialog [role=alert]").waitFor();
      await field("单价", "5.50");
      await click("保存");
      await loc(".editor").waitFor({ state: "hidden" });
      await click("重置");
      await btn("下一页").waitFor();
    }
  }
  await menu("pos");
  const dialog = loc("dialog.editor"),
    confirm = async (name) =>
      dialog.getByRole("button", { name: "确认" + name }).click();
  if ((await btn("开班").isVisible()) || !(await btn("交班对账").isVisible()))
    await btn("开班").or(btn("交班对账")).waitFor();
  if (await btn("开班").isVisible()) {
    await click("开班");
    await field("备用金", "100");
    await shot("open");
    await confirm("开班");
  }
  await btn("交班对账").waitFor();
  await btn("每日坚果 25 g").waitFor();
  await field("关键词", "69010009");
  await loc(".filters input").press("Enter");
  await loc(".item").waitFor();
  await click("增加每日坚果 25 g");
  await click("全麦吐司 400 g");
  await click("茉莉花茶 500 ml");
  await field("折后比例", "90");
  assert.equal(await loc(".ticket strong").innerText(), "¥29.50");
  for (const w of widths) {
    await size(w);
    await shot("pos-" + w, [1440, 1366, 390, 360].includes(w));
  }
  await click("挂单");
  await confirm("挂单");
  await loc(".ledger td").first().waitFor();
  await shot("held");
  await click("查看");
  await btn("取单").waitFor();
  await shot("resume");
  await click("取单");
  await click("收款");
  await field("实收", "50");
  await loc("dialog input[type=checkbox]").check();
  await shot("pay");
  await size(360);
  await shot("pay-phone");
  await size(1440);
  await p.route(
    "**/api/checkout",
    (route) =>
      route.fulfill({ status: 409, json: { error: "请核对实收金额" } }),
    { times: 1 },
  );
  await confirm("登记收款");
  await loc("dialog [role=alert]").waitFor();
  assert.equal(
    await dialog.locator("input[inputmode=decimal]").inputValue(),
    "50",
  );
  await confirm("登记收款");
  await btn("打印小票").waitFor();
  await shot("receipt");
  assert.match(await loc(".paper").innerText(), /20.50/);
  await p.emulateMedia({ media: "print" });
  await shot("print", false);
  const pdf = await p.pdf({
    path: "review/screens/ticket.pdf",
    width: "80mm",
    height: "220mm",
    margin: { top: "2mm", bottom: "2mm", left: "2mm", right: "2mm" },
  });
  assert.match(pdf.toString("latin1"), /\/Count 1\b/);
  console.log("PDF 1 page");
  await p.emulateMedia({ media: "screen" });
  await size(390);
  await shot("receipt-phone");
  await click("退货");
  await field("退货原因", "商品包装破损");
  await loc("dialog input[type=checkbox]").check();
  await shot("refund");
  await confirm("退货退款");
  await loc(".paper").getByText("累计退款", { exact: false }).waitFor();
  await shot("returned");
  await click("关闭详情");
  await click("开单");
  await click("原味鲜牛奶 250 ml");
  await click("收款");
  await dialog.locator("select").selectOption({ label: "线下非现金" });
  await loc("dialog input[type=checkbox]").check();
  await shot("offline");
  await confirm("登记收款");
  await btn("打印小票").waitFor();
  await click("关闭详情");
  await size(1440);
  await click("交班对账");
  await field("实点现金", "123.20");
  await field("差额说明", "清点少一分，交由店长复核");
  await shot("close");
  await confirm("交班对账");
  await btn("开班").waitFor();
  await menu("reports");
  await loc(".ledger td").first().waitFor();
  await shot("reports");
  await click("查看");
  await loc(".record-drawer .ledger td").first().waitFor();
  await shot("shift");
  await click("退款");
  await loc(".record-drawer .ledger td").first().waitFor();
  await shot("shift-returns");
  await click("关闭详情");
  await p.route(/\/api\/page\?/, (route) => route.fulfill({ status: 503 }), {
    times: 1,
  });
  await click("刷新");
  await btn("重试").waitFor();
  await shot("retry");
  await click("重试");
  await loc(".ledger td").first().waitFor();
  for (const k of ["roles", "accounts", "audit"]) {
    await menu(k);
    await loc("tbody td").first().waitFor();
    await shot(k);
  }
  await click("退出");
  await btn("登录").waitFor();
  assert.equal((await p.request.get(url + "/api/current")).status(), 401);
  assert.deepEqual(errors, []);
} catch (e) {
  console.log(
    errors,
    await p
      .locator("body")
      .innerText()
      .catch(() => ""),
  );
  throw e;
} finally {
  await browser.close();
}
