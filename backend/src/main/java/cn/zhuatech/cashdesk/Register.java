// 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
package cn.zhuatech.cashdesk;

import static cn.zhuatech.cashdesk.Accounts.*;

import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

/** 单店收银与交班。所有金额使用整数分。 */
@RestController
@RequestMapping("/api")
class Register {
  final JdbcTemplate db;
  final Accounts auth;
  final ObjectMapper json;

  Register(JdbcTemplate db, Accounts auth, ObjectMapper json) {
    this.db = db;
    this.auth = auth;
    this.json = json;
  }

  record Product(String code, String title, Long price, Boolean active, Integer revision) {}

  record Shift(Long id, Long amount, Integer revision, String note) {}

  record Item(String code, Integer qty, Long price) {}

  record Action(
      String token,
      String op,
      Long shift,
      String basket,
      Long ticket,
      List<Item> items,
      Integer rate,
      String method,
      Long tender,
      String code,
      Integer qty,
      String reason,
      Integer taken) {}

  static void expect(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  static void validKey(String key) {
    check(key != null && key.matches("[a-zA-Z0-9_-]{16,48}"));
  }

  static boolean codeOk(String code) {
    return code != null && code.matches("[A-Za-z0-9_-]{1,32}");
  }

  static long n(Map<String, Object> m, String key) {
    return ((Number) m.get(key)).longValue();
  }

  static long discounted(long price, int qty, int rate) {
    check(price >= 1 && price <= 10000000 && qty >= 1 && qty <= 99 && rate >= 50 && rate <= 100);
    return (price * qty * rate + 50) / 100;
  }

  // 累计应退额作差，尾件自动补齐分摊差。
  static long refund(long amount, int qty, int taken, int count) {
    expect(count > 0 && taken >= 0 && taken < qty && count <= qty - taken, "退货数量超过剩余件数");
    return amount * (taken + count) / qty - amount * taken / qty;
  }

  Map<String, Object> one(String sql, Object... args) {
    var rows = db.queryForList(sql, args);
    expect(rows.size() == 1, "记录不存在或已变化，请刷新");
    return rows.getFirst();
  }

  long id() {
    return db.queryForObject("select last_insert_id()", Long.class);
  }

  static final String SUMMARY =
      "select id,clerk,started,ended,opening,cash,offline,cash_back,offline_back,sales,refunds,counted,note,revision,opening+cash-cash_back as expected from shifts";
  static final String SALES =
      "select t.id,t.shift_id,s.clerk,t.created,t.paid,t.state,t.method,t.tender,t.gross,t.rate,t.due,t.returned from tickets t join shifts s on s.id=t.shift_id";
  static final String RETURNS =
      "select r.*,s.clerk,l.title,t.method from returns_log r join shifts s on s.id=r.shift_id join sale_lines l on l.ticket=r.ticket and l.code=r.code join tickets t on t.id=r.ticket";

  @GetMapping("/page")
  Map<String, Object> page(
      HttpSession session,
      @RequestParam String kind,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "") String state,
      @RequestParam(defaultValue = "0") long shift) {
    check(q.length() <= 64 && page > 0 && page <= 10000000);
    var args = new ArrayList<Object>();
    String sql, order = "id desc";
    switch (kind) {
      case "products", "pick" -> {
        auth.require(session, kind.equals("products") ? "products" : "pos");
        sql = "select * from products where (locate(?,title)>0 or locate(?,code)>0)";
        args.add(q);
        args.add(q);
        if (kind.equals("pick")) sql += " and active=true";
        else if (!state.isEmpty()) {
          check(state.matches("[01]"));
          sql += " and active=" + state;
        }
        order = "code=? desc,code";
      }
      case "reports" -> {
        auth.require(session, "reports");
        sql = SUMMARY + " where (locate(?,clerk)>0 or id=?)";
        args.add(q);
        args.add(q.matches("[0-9]{1,15}") ? Long.parseLong(q) : 0);
        if (!state.isBlank())
          sql += state.equals("open") ? " and ended is null" : " and ended is not null";
      }
      case "tickets", "returns" -> {
        boolean back = kind.equals("returns");
        Actor a = auth.require(session, shift > 0 ? "reports" : "pos");
        String alias = back ? "r" : "t";
        sql =
            (back ? RETURNS : SALES)
                + " where (locate(?,s.clerk)>0 or "
                + (back ? "r.ticket" : "t.id")
                + "=?)";
        args.add(q);
        args.add(q.matches("[0-9]{1,15}") ? Long.parseLong(q) : 0);
        if (shift > 0) {
          sql += " and " + alias + ".shift_id=?";
          args.add(shift);
        } else if (!a.can("refund") && !a.can("reports")) {
          sql += " and s.clerk=?";
          args.add(a.login());
        }
        if (!back && !state.isEmpty()) {
          sql += " and t.state=?";
          args.add(state);
        }
        order = alias + ".id desc";
      }
      default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
    var total =
        db.queryForObject(
            "select count(*) from (" + sql + ") entries_view", Integer.class, args.toArray());
    int current = Math.min(page, Math.max(1, (total + 9) / 10));
    if (order.startsWith("code")) args.add(q);
    args.add((current - 1) * 10);
    return Map.of(
        "rows",
        db.queryForList(sql + " order by " + order + " limit 10 offset ?", args.toArray()),
        "total",
        total,
        "page",
        current);
  }

  @Transactional
  @PostMapping("/product")
  Map<String, Object> product(HttpSession session, @RequestBody Product p) {
    Actor a = auth.require(session, "products");
    check(
        codeOk(p.code)
            && p.price != null
            && p.price > 0
            && p.price <= 10000000
            && p.active != null);
    String name = text(p.title, 64);
    if (p.revision == null)
      db.update(
          "insert into products(code,title,price,active) values(?,?,?,?)",
          p.code,
          name,
          p.price,
          p.active);
    else
      expect(
          db.update(
                  "update products set title=?,price=?,active=?,revision=revision+1 where code=? and revision=?",
                  name,
                  p.price,
                  p.active,
                  p.code,
                  p.revision)
              == 1,
          "商品已更新，请刷新后重试");
    auth.audit(a.login(), "product", p.code, "成功");
    return Map.of("ok", true);
  }

  @GetMapping("/current")
  Map<String, Object> current(HttpSession session) {
    Actor a = auth.require(session, "pos");
    return Map.of("rows", db.queryForList(SUMMARY + " where current_clerk=?", a.login()));
  }

  @Transactional
  @PostMapping("/open")
  Map<String, Object> open(HttpSession session, @RequestBody Shift p) {
    Actor a = auth.require(session, "pos");
    check(p.amount != null && p.amount >= 0 && p.amount <= 100000000);
    db.update(
        "insert into shifts(clerk,started,opening) values(?,?,?)",
        a.login(),
        System.currentTimeMillis(),
        p.amount);
    long key = id();
    auth.audit(a.login(), "open", "班次 " + key, "成功");
    return one(SUMMARY + " where id=?", key);
  }

  Map<String, Object> lock(Actor a, Long id) {
    check(id != null);
    return one(SUMMARY + " where id=? and clerk=? and ended is null for update", id, a.login());
  }

  @Transactional
  @PostMapping("/close")
  Map<String, Object> close(HttpSession session, @RequestBody Shift p) {
    Actor a = auth.require(session, "pos");
    var shift = lock(a, p.id);
    check(p.amount != null && p.amount >= 0 && p.amount <= 999999999999L && p.revision != null);
    expect(p.revision == n(shift, "revision"), "班次流水已变化，请刷新核账");
    expect(
        db.queryForObject(
                "select count(*) from tickets where shift_id=? and state='挂单'", Integer.class, p.id)
            == 0,
        "请先结清或取消挂单");
    String note = p.amount != n(shift, "expected") ? text(p.note, 96) : "";
    db.update(
        "update shifts set ended=?,counted=?,note=? where id=?",
        System.currentTimeMillis(),
        p.amount,
        note,
        p.id);
    auth.audit(a.login(), "close", "班次 " + p.id, "成功");
    return one(SUMMARY + " where id=?", p.id);
  }

  @GetMapping("/ticket/{id}")
  @Transactional(
      isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ,
      readOnly = true)
  Map<String, Object> ticket(HttpSession session, @PathVariable long id) {
    Actor a = auth.actor(session);
    auth.require(session, a.can("reports") ? "reports" : "pos");
    var sale = one(SALES + " where t.id=?", id);
    if (!a.can("reports") && !a.can("refund") && !a.login().equals(sale.get("clerk")))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只能查看本人小票");
    sale.put("items", db.queryForList("select * from sale_lines where ticket=? order by seq", id));
    sale.put("returns", db.queryForList(RETURNS + " where r.ticket=? order by r.id desc", id));
    if (sale.get("state").equals("挂单"))
      sale.put("basket", one("select basket from tickets where id=?", id).get("basket"));
    return sale;
  }

  // 所有记账先锁操作者班次，再锁原单，最后按货号锁商品。
  @PostMapping("/checkout")
  @Transactional
  Map<String, Object> checkout(HttpSession session, @RequestBody Action p) {
    Actor a = auth.require(session, "pos");
    validKey(p.token);
    check(p.op != null);
    if (p.op.equals("refund")) auth.require(session, "refund");
    if (p.rate != null && p.rate != 100) auth.require(session, "discount");
    var shift = lock(a, p.shift);
    String payload = json.writeValueAsString(p);
    var replay = db.queryForList("select * from requests where token=?", p.token);
    if (!replay.isEmpty()) {
      var old = replay.getFirst();
      expect(old.get("clerk").equals(a.login()) && old.get("payload").equals(payload), "请求号已使用");
      return Map.of("ticket", old.get("ticket"), "replay", true);
    }
    long key =
        switch (p.op) {
          case "refund" -> takeBack(p);
          case "hold", "pay", "void" -> sale(p);
          default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
    db.update("insert into requests values(?,?,?,?)", p.token, a.login(), payload, key);
    db.update("update shifts set revision=revision+1 where id=?", n(shift, "id"));
    auth.audit(a.login(), p.op, "小票 " + key, "成功");
    return Map.of("ticket", key, "replay", false);
  }

  long sale(Action p) {
    validKey(p.basket);
    long key;
    if (p.ticket != null) {
      var orig =
          one(
              "select * from tickets where id=? and shift_id=? and basket=? for update",
              p.ticket,
              p.shift,
              p.basket);
      expect(orig.get("state").equals("挂单"), "原单已处理");
      key = p.ticket;
      if (p.op.equals("void")) {
        db.update("update tickets set state='已取消' where id=?", key);
        return key;
      }
      check(p.op.equals("pay"));
      db.update("delete from sale_lines where ticket=?", key);
    } else {
      check(!p.op.equals("void"));
      db.update(
          "insert into tickets(shift_id,basket,created,state,gross,rate,due) values(?,?,?,'挂单',0,100,0)",
          p.shift,
          p.basket,
          System.currentTimeMillis());
      key = id();
    }
    check(p.items != null && !p.items.isEmpty() && p.items.size() <= 40 && p.rate != null);
    Map<String, String> titles = new TreeMap<>();
    for (Item i : p.items) {
      check(
          i != null
              && codeOk(i.code)
              && i.qty != null
              && i.price != null
              && titles.put(i.code, "") == null);
    }
    Map<String, Long> prices = new HashMap<>();
    for (String code : titles.keySet()) {
      var prod =
          one("select title,price from products where active=true and code=? for update", code);
      titles.put(code, (String) prod.get("title"));
      prices.put(code, n(prod, "price"));
    }
    long gross = 0, due = 0;
    int seq = 0;
    for (Item i : p.items) {
      expect(prices.get(i.code).equals(i.price), "商品价格已变，请移除后重新添加");
      long part = discounted(i.price, i.qty, p.rate);
      gross += i.qty * i.price;
      due += part;
      db.update(
          "insert into sale_lines(ticket,seq,code,title,price,qty,amount) values(?,?,?,?,?,?,?)",
          key,
          ++seq,
          i.code,
          titles.get(i.code),
          i.price,
          i.qty,
          part);
    }
    check(due <= 999999999);
    db.update("update tickets set gross=?,due=?,rate=? where id=?", gross, due, p.rate, key);
    if (p.op.equals("hold")) return key;
    check("现金".equals(p.method) || "线下非现金".equals(p.method));
    boolean cash = p.method.equals("现金");
    expect(
        p.tender != null && p.tender >= due && p.tender <= 1000000000 && (cash || p.tender == due),
        "请核对实收金额");
    db.update(
        "update tickets set method=?,tender=?,paid=?,state='已收款' where id=?",
        p.method,
        p.tender,
        System.currentTimeMillis(),
        key);
    db.update(
        "update shifts set sales=sales+1,cash=cash+?,offline=offline+? where id=?",
        cash ? due : 0,
        cash ? 0 : due,
        p.shift);
    return key;
  }

  long takeBack(Action p) {
    check(p.ticket != null && codeOk(p.code) && p.qty != null && p.taken != null);
    var sale = one("select * from tickets where id=? for update", p.ticket);
    expect(List.of("已收款", "部分退货").contains(sale.get("state")), "原单不可退");
    var l = one("select * from sale_lines where ticket=? and code=? for update", p.ticket, p.code);
    expect(n(l, "taken") == p.taken, "已退数量已变，请核对小票");
    long amount = refund(n(l, "amount"), (int) n(l, "qty"), p.taken, p.qty);
    long total = n(sale, "returned") + amount;
    expect(total <= n(sale, "due"), "累计退款超过实付");
    db.update(
        "update sale_lines set taken=taken+? where ticket=? and code=?", p.qty, p.ticket, p.code);
    boolean done =
        db.queryForObject(
                "select count(*) from sale_lines where ticket=? and taken<qty",
                Integer.class,
                p.ticket)
            == 0;
    db.update(
        "update tickets set returned=?,state=? where id=?", total, done ? "已退清" : "部分退货", p.ticket);
    db.update(
        "insert into returns_log(shift_id,ticket,code,qty,amount,created,reason) values(?,?,?,?,?,?,?)",
        p.shift,
        p.ticket,
        p.code,
        p.qty,
        amount,
        System.currentTimeMillis(),
        text(p.reason, 96));
    boolean cash = sale.get("method").equals("现金");
    db.update(
        "update shifts set refunds=refunds+1,cash_back=cash_back+?,offline_back=offline_back+? where id=?",
        cash ? amount : 0,
        cash ? 0 : amount,
        p.shift);
    return p.ticket;
  }
}
