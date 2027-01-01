<!-- 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2 -->
<script setup>
import { ref, computed, onMounted, nextTick } from "vue";
import Receipt from "./Receipt.vue";
import Ledger from "./Ledger.vue";
import RecordDrawer from "./RecordDrawer.vue";
import StatusText from "./StatusText.vue";
import { token, date, money, cents, line, back } from "./common.js";
const props = defineProps({
  api: { type: Function, required: true },
  me: { type: Object, required: true },
  kind: { type: String, required: true },
});
const pos = props.kind === "pos",
  can = (k) => props.me.admin || props.me.permissions.includes(k);
const shift = ref(),
  report = ref(),
  mode = ref(pos ? "pick" : "reports"),
  lines = ref([]),
  rate = ref(100),
  basket = ref(token()),
  held = ref(null),
  receipt = ref(),
  book = ref(),
  dialog = ref(),
  op = ref(""),
  form = ref({}),
  busy = ref(false),
  loading = ref(false),
  failure = ref(""),
  error = ref(""),
  notice = ref(""),
  source = ref(),
  tab = ref("tickets");
const due = computed(() =>
  lines.value.reduce((sum, l) => sum + line(l.price, l.qty, rate.value), 0),
);
const gross = computed(() =>
  lines.value.reduce((sum, l) => sum + l.price * l.qty, 0),
);
const amount = computed(() => cents(form.value.amount));
const actions = {
  open: "开班",
  pay: "登记收款",
  close: "交班对账",
  refund: "退货退款",
  void: "取消挂单",
  clear: "清空本单",
  hold: "挂单",
};
const ownHeld = computed(
  () =>
    pos &&
    receipt.value?.state === "挂单" &&
    receipt.value?.shift_id === shift.value?.id,
);
const summary = (s) => ({
  收银员: s.clerk,
  开班时间: date(s.started),
  交班时间: s.ended ? date(s.ended) : "当班",
  备用金: money(s.opening),
  "收款 / 退款": s.sales + " 笔 / " + s.refunds + " 笔",
  现金收款: money(s.cash),
  现金退款: money(s.cash_back),
  非现金收款: money(s.offline),
  非现金退款: money(s.offline_back),
  应有现金: money(s.expected),
  ...(s.ended
    ? {
        实点现金: money(s.counted),
        现金差额: money(s.counted - s.expected),
        差额说明: s.note || "—",
      }
    : {}),
});
const printTicket = () => window.print();
function clear() {
  lines.value = [];
  rate.value = 100;
  basket.value = token();
  held.value = null;
}
function add(r) {
  notice.value = "";
  const l = lines.value.find((x) => x.code === r.code);
  if (l) {
    if (l.qty >= 99) {
      notice.value = "每种商品最多 99 件";
      return;
    }
    l.qty++;
  } else if (lines.value.length < 40) lines.value.push({ ...r, qty: 1 });
  else notice.value = "每单最多 40 种商品";
}
async function refresh() {
  if (loading.value || busy.value) return;
  failure.value = "";
  loading.value = true;
  try {
    if (pos) {
      const s = (await props.api("current")).rows[0];
      if (s?.id !== shift.value?.id) clear();
      shift.value = s;
    }
    await book.value?.refresh();
  } catch (e) {
    failure.value = e.message;
  } finally {
    loading.value = false;
  }
}
onMounted(() => {
  if (pos) refresh();
});
defineExpose({ refresh });
async function show(r) {
  if (mode.value === "reports" && !report.value) {
    report.value = r;
    tab.value = "tickets";
    return;
  }
  if (busy.value) return;
  busy.value = true;
  error.value = "";
  notice.value = "";
  try {
    receipt.value = await props.api("ticket/" + (r.ticket || r.id));
  } catch (e) {
    error.value = e.message;
  } finally {
    busy.value = false;
  }
}
function resume() {
  const r = receipt.value;
  if (lines.value.length) return;
  lines.value = r.items.map((i) => ({ ...i }));
  basket.value = r.basket;
  rate.value = r.rate;
  held.value = r.id;
  mode.value = "pick";
  receipt.value = null;
  notice.value = "";
}
function ask(k, l) {
  if (busy.value || loading.value) return;
  op.value = k;
  source.value = l;
  error.value = "";
  notice.value = "";
  form.value = {
    token: token(),
    amount: k === "pay" ? (due.value / 100).toFixed(2) : "",
    qty: 1,
    reason: "",
    method: "现金",
  };
  dialog.value.showModal();
}
async function submit() {
  if (busy.value) return;
  busy.value = true;
  error.value = "";
  const k = op.value,
    s = shift.value,
    f = form.value;
  let key;
  try {
    if (k === "clear") clear();
    else if (k === "open" || k === "close") {
      if (amount.value === null) throw Error("金额最多两位小数，请检查输入");
      const result = await props.api(k, {
        amount: amount.value,
        id: s?.id,
        revision: s?.revision,
        note: f.reason,
      });
      if (k === "close") {
        shift.value = null;
        notice.value =
          "班次 " +
          s.id +
          " 已交班，现金差额 " +
          money(result.counted - result.expected);
      } else shift.value = result;
      clear();
    } else {
      const action = { op: k, token: f.token, shift: s.id };
      if (k === "refund") {
        const l = source.value;
        Object.assign(action, {
          ticket: receipt.value.id,
          code: l.code,
          qty: f.qty,
          taken: l.taken,
          reason: f.reason,
        });
      } else if (k === "void")
        Object.assign(action, {
          ticket: receipt.value.id,
          basket: receipt.value.basket,
        });
      else {
        if (
          !Number.isInteger(rate.value) ||
          rate.value < 50 ||
          rate.value > 100
        )
          throw Error("折扣比例需为 50 至 100 的整数");
        Object.assign(action, {
          basket: basket.value,
          ticket: held.value,
          rate: rate.value,
          items: lines.value.map(({ code, qty, price }) => ({
            code,
            qty,
            price,
          })),
        });
        if (k === "pay") {
          if (
            f.method === "现金" &&
            (amount.value === null || amount.value < due.value)
          )
            throw Error("实收金额不足或格式有误");
          Object.assign(action, {
            method: f.method,
            tender: f.method === "现金" ? amount.value : due.value,
          });
        }
      }
      const result = await props.api("checkout", action);
      key = result.ticket;
      if (k === "pay" || k === "hold" || (k === "void" && held.value === key))
        clear();
      receipt.value = null;
      if (k === "hold") mode.value = "tickets";
      notice.value =
        "小票 " +
        key +
        " · " +
        { pay: "已收款", refund: "已登记退款", hold: "已挂单", void: "已取消" }[
          k
        ];
    }
    dialog.value.close();
  } catch (e) {
    error.value = e.message;
    busy.value = false;
    return;
  }
  busy.value = false;
  op.value = "";
  if (k === "open" || k === "clear" || k === "close") return;
  await nextTick();
  await refresh();
  if (key && (k === "pay" || k === "refund")) {
    const msg = notice.value;
    await show({ id: key });
    notice.value = msg;
  }
}
</script>
<template>
  <p v-if="failure" role="alert">
    班次读取失败，{{ failure }}
    <button class="link" @click="refresh">重试</button>
  </p>
  <p v-else-if="pos && loading && !shift" role="status">正在加载…</p>
  <template v-else>
    <template v-if="pos">
      <div class="session">
        <StatusText :text="shift ? '当班' : '未开班'" />
        <template v-if="shift"
          ><span>班次 {{ shift.id }}</span
          ><span>备用金 {{ money(shift.opening) }}</span
          ><span>应有现金 {{ money(shift.expected) }}</span>
          <button
            :disabled="!!lines.length || !!held || busy"
            @click="ask('close')"
          >
            交班对账
          </button></template
        >
        <button v-else class="primary" @click="ask('open')">开班</button>
      </div>
      <div class="views">
        <button
          v-for="(v, k) in {
            pick: '开单',
            tickets: '小票与挂单',
            returns: '退款明细',
          }"
          :key="k"
          :class="{ selected: mode === k }"
          @click="
            mode = k;
            notice = '';
            error = '';
          "
        >
          {{ v }}
        </button>
      </div>
    </template>
    <p v-if="notice" role="status">{{ notice }}</p>
    <p v-if="error && !op" role="alert">{{ error }}</p>
    <div :class="{ counter: mode === 'pick' }">
      <div v-if="mode === 'pick'" class="ticket">
        <div class="session">
          <h2>{{ held ? "挂单 " + held : "本单商品" }}</h2>
          <span class="spacer"></span
          ><button
            v-if="lines.length || held"
            class="link"
            @click="ask('clear')"
          >
            清空
          </button>
        </div>
        <div v-if="lines.length" class="items">
          <div v-for="(l, i) in lines" :key="l.code" class="item">
            <div>
              {{ l.title
              }}<small class="code-line">{{ money(l.price) }} / 件</small>
            </div>
            <div class="stepper">
              <button
                :aria-label="'减少' + l.title"
                :disabled="l.qty <= 1"
                @click="l.qty--"
              >
                −</button
              >{{ l.qty
              }}<button
                :aria-label="'增加' + l.title"
                :disabled="l.qty >= 99"
                @click="l.qty++"
              >
                +
              </button>
            </div>
            <span>{{ money(line(l.price, l.qty, rate || 0)) }}</span
            ><button class="link" @click="lines.splice(i, 1)">移除</button>
          </div>
        </div>
        <p v-else class="empty">
          {{ shift ? "扫码或选择商品" : "开班后可添加商品" }}
        </p>
        <label v-if="can('discount')" class="pair"
          >折后比例（%）<input
            v-model.number="rate"
            type="number"
            min="50"
            max="100"
            required
        /></label>
        <p v-if="rate !== 100" class="pair">
          优惠<span>{{ money(gross - due) }}</span>
        </p>
        <div class="pair total">
          应收 · {{ lines.reduce((v, l) => v + l.qty, 0) }} 件<strong>{{
            money(due)
          }}</strong>
        </div>
        <div class="bar">
          <button
            :disabled="!lines.length || !!held || busy"
            @click="ask('hold')"
          >
            挂单</button
          ><button
            class="primary"
            :disabled="
              !lines.length ||
              busy ||
              !shift ||
              !Number.isInteger(rate) ||
              rate < 50 ||
              rate > 100
            "
            @click="ask('pay')"
          >
            收款
          </button>
        </div>
      </div>
      <div class="listing">
        <Ledger
          :key="mode"
          ref="book"
          :kind="mode"
          :api="api"
          :disabled="!shift || busy"
          @add="add"
          @show="show"
        />
      </div>
    </div>
  </template>
  <RecordDrawer
    v-if="report"
    :title="'班次 ' + report.id"
    @close="report = null"
  >
    <div class="details-grid">
      <template v-for="(v, k) in summary(report)" :key="k"
        ><div class="muted">{{ k }}</div>
        <div>{{ v }}</div></template
      >
    </div>
    <div class="views">
      <button :class="{ selected: tab === 'tickets' }" @click="tab = 'tickets'">
        小票</button
      ><button
        :class="{ selected: tab === 'returns' }"
        @click="tab = 'returns'"
      >
        退款
      </button>
    </div>
    <p v-if="error" role="alert">{{ error }}</p>
    <Ledger :key="tab" :kind="tab" :shift="report.id" :api="api" @show="show" />
  </RecordDrawer>
  <RecordDrawer
    v-if="receipt"
    :title="'小票 ' + receipt.id"
    @close="receipt = null"
  >
    <div class="detail-context">
      <StatusText :text="receipt.state" /><button
        v-if="receipt.paid"
        @click="printTicket"
      >
        打印小票
      </button>
    </div>
    <Receipt :receipt="receipt" /><Teleport to="body"
      ><Receipt class="print-copy" :receipt="receipt"
    /></Teleport>
    <div v-if="ownHeld" class="action-bar">
      <button class="primary" :disabled="!!lines.length" @click="resume">
        取单</button
      ><button @click="ask('void')">取消挂单</button
      ><small v-if="lines.length">请先处理本单商品</small>
    </div>
    <template
      v-if="
        pos &&
        shift &&
        can('refund') &&
        receipt.paid &&
        receipt.state !== '已退清'
      "
    >
      <h3>退货退款</h3>
      <div
        v-for="i in receipt.items.filter((x) => x.qty > x.taken)"
        :key="i.code"
        class="pair"
      >
        {{ i.title }} · 可退 {{ i.qty - i.taken }} 件<button
          class="link"
          @click="ask('refund', i)"
        >
          退货
        </button>
      </div>
    </template>
  </RecordDrawer>
  <dialog
    ref="dialog"
    class="editor"
    @cancel="busy && $event.preventDefault()"
    @close="
      op = '';
      error = '';
    "
  >
    <form @submit.prevent="submit">
      <h2>{{ actions[op] }}</h2>
      <div class="editor-body">
        <label v-if="op === 'open'"
          ><span>备用金（元）</span
          ><input v-model="form.amount" inputmode="decimal" required autofocus
        /></label>
        <template v-if="op === 'pay'"
          ><div class="pair total">
            应收<strong>{{ money(due) }}</strong>
          </div>
          <label
            ><span>收款方式</span
            ><select v-model="form.method">
              <option>现金</option>
              <option>线下非现金</option>
            </select></label
          >
          <template v-if="form.method === '现金'"
            ><label
              ><span>实收（元）</span
              ><input v-model="form.amount" inputmode="decimal" required
            /></label>
            <div class="pair total">
              找零<strong>{{
                amount !== null && amount >= due ? money(amount - due) : "—"
              }}</strong>
            </div></template
          >
          <label><input type="checkbox" required />已核实线下收款</label>
        </template>
        <template v-if="op === 'close' && shift">
          <div class="details-grid">
            <template v-for="(v, k) in summary(shift)" :key="k"
              ><div class="muted">{{ k }}</div>
              <div>{{ v }}</div></template
            >
          </div>
          <label
            ><span>实点现金（元）</span
            ><input v-model="form.amount" required inputmode="decimal"
          /></label>
          <p class="pair">
            现金差额
            <strong>{{
              amount === null ? "—" : money(amount - shift.expected)
            }}</strong>
          </p>
          <label v-if="amount !== null && amount !== shift.expected"
            ><span>差额说明</span
            ><input v-model.trim="form.reason" maxlength="96" required
          /></label>
        </template>
        <template v-if="op === 'refund' && receipt">
          <p>
            小票 {{ receipt.id }} · {{ source.title }} · {{ receipt.method }}
          </p>
          <label
            ><span>退货件数</span
            ><input
              v-model.number="form.qty"
              required
              type="number"
              min="1"
              :max="source.qty - source.taken"
          /></label>
          <label
            ><span>退货原因</span
            ><input v-model.trim="form.reason" maxlength="96" required
          /></label>
          <p class="pair total">
            应退<strong>{{
              form.qty > 0 && form.qty <= source.qty - source.taken
                ? money(back(source, form.qty))
                : "—"
            }}</strong>
          </p>
          <label
            ><input type="checkbox" required />已收回商品并完成线下退款</label
          >
        </template>
        <p v-if="op === 'hold'">
          将本单 {{ money(due) }} 保存为挂单，暂不登记收款。
        </p>
        <p v-if="op === 'clear'">
          清空当前选择的商品{{ held ? "，原挂单仍保留" : "" }}。
        </p>
        <p v-if="op === 'void'">取消挂单 {{ receipt?.id }} 后无法取回。</p>
        <p v-if="error" role="alert">{{ error }}</p>
      </div>
      <div class="bar">
        <button type="button" :disabled="busy" @click="dialog.close()">
          返回</button
        ><button class="primary" :disabled="busy">确认{{ actions[op] }}</button>
      </div>
    </form>
  </dialog>
</template>
