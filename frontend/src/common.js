// 知华科技 · https://www.zhuatech.cn/ · 微信 zhuatech / zhuatech2
export const money = (n) => "¥" + (n / 100).toFixed(2);
export const date = (n) =>
  new Date(n).toLocaleString("zh-CN", {
    hour12: false,
    timeZone: "Asia/Shanghai",
  });
export async function request(path, data) {
  let r;
  try {
    r = await fetch("/api/" + path, {
      signal: AbortSignal.timeout?.(15000),
      ...(data
        ? {
            method: "POST",
            headers: { "Content-Type": "application/json", "X-Cash": "1" },
            body: JSON.stringify(data),
          }
        : {}),
    });
  } catch {
    throw Error(data ? "未确认提交结果，请先核对记录" : "网络连接失败");
  }
  const v = await r.json().catch(() => null);
  if (!r.ok || !v)
    throw Object.assign(
      Error(
        r.status === 429 ? "请求频繁，请稍后重试" : v?.error || "服务暂不可用",
      ),
      { status: r.status },
    );
  return v;
}
export function cents(value) {
  if (!/^(0|[1-9]\d{0,9})(\.\d{1,2})?$/.test(String(value))) return null;
  const [yuan, fraction = ""] = String(value).split(".");
  return Number(yuan) * 100 + Number(fraction.padEnd(2, "0"));
}
export const line = (price, qty, rate) =>
  Math.floor((price * qty * rate + 50) / 100);
export const back = (l, n) =>
  Math.floor((l.amount * (l.taken + n)) / l.qty) -
  Math.floor((l.amount * l.taken) / l.qty);
export function token() {
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) =>
    b.toString(16).padStart(2, "0"),
  ).join("");
}
