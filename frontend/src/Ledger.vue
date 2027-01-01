<!-- 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2 -->
<script setup>
import { ref, onMounted, computed, onBeforeUnmount } from "vue";
import StatusText from "./StatusText.vue";
import { date, money } from "./common.js";
const props = defineProps({
  kind: { type: String, required: true },
  api: { type: Function, required: true },
  shift: { type: Number, default: 0 },
  disabled: Boolean,
});
const emit = defineEmits(["show", "edit", "add"]);
const result = ref({ rows: [] }),
  query = ref(""),
  filter = ref(""),
  busy = ref(true),
  error = ref(""),
  input = ref(),
  table = ref();
const products = ["products", "pick"].includes(props.kind),
  pick = props.kind === "pick",
  reports = props.kind === "reports",
  returns = props.kind === "returns";
const fields = products
  ? ["商品名称", "状态", "单价"]
  : reports
    ? ["班次", "状态", "开班时间", "净收款", "现金差额"]
    : returns
      ? ["原小票", "退款方式", "退货时间", "商品", "退款"]
      : ["小票", "状态", "开单时间", "收款方式", "应收", "已退"];
const states = products
  ? { 1: "启用", 0: "停用" }
  : reports
    ? { open: "当班", closed: "已交班" }
    : Object.fromEntries(
        ["挂单", "已收款", "部分退货", "已退清", "已取消"].map((v) => [v, v]),
      );
const active = ref({ q: "", state: "", page: 1 });
const rows = computed(() =>
  result.value.rows.map((r) => ({
    raw: r,
    id: products ? r.code : r.id,
    name: products
      ? r.title
      : reports
        ? "班次 " + r.id
        : "小票 " + (r.ticket || r.id),
    meta: products ? r.code : r.clerk,
    state: products
      ? r.active
        ? "启用"
        : "停用"
      : reports
        ? r.ended
          ? "已交班"
          : "当班"
        : returns
          ? r.method
          : r.state,
    values: products
      ? [money(r.price)]
      : reports
        ? [
            date(r.started),
            money(r.cash + r.offline - r.cash_back - r.offline_back),
            r.ended ? money(r.counted - r.expected) : "—",
          ]
        : returns
          ? [date(r.created), r.title + " × " + r.qty, money(r.amount)]
          : [date(r.created), r.method || "—", money(r.due), money(r.returned)],
  })),
);
let generation = 0;
async function refresh(params = active.value, scan = false) {
  const id = ++generation;
  busy.value = true;
  error.value = "";
  active.value = params;
  try {
    const data = await props.api(
      "page?" +
        new URLSearchParams({
          ...params,
          kind: props.kind,
          shift: props.shift,
        }),
    );
    if (id !== generation) return;
    if (scan && params.q && data.rows[0]?.code === params.q) {
      emit("add", data.rows[0]);
      query.value = "";
      input.value.focus();
      return refresh({ page: 1, q: "", state: "" });
    }
    result.value = data;
    active.value.page = data.page;
    if (table.value) table.value.scrollTop = 0;
  } catch (e) {
    if (id === generation) error.value = e.message;
  } finally {
    if (id === generation) busy.value = false;
  }
}
function search(reset = false) {
  if (reset) {
    query.value = "";
    filter.value = "";
  }
  return refresh(
    { page: 1, q: query.value, state: filter.value },
    pick && !props.disabled,
  );
}
function turn(d) {
  refresh({ ...active.value, page: result.value.page + d });
}
onMounted(() => refresh());
onBeforeUnmount(() => generation++);
defineExpose({ refresh });
</script>
<template>
  <form class="filters" @submit.prevent="search()">
    <input
      ref="input"
      v-model.trim="query"
      aria-label="关键词"
      type="search"
      :placeholder="
        pick
          ? '扫码后回车，或输入商品名称'
          : products
            ? '商品名称或条码'
            : reports
              ? '班次号或收银员'
              : '小票号或收银员'
      "
      maxlength="64"
      :readonly="busy && pick"
    />
    <select v-if="!pick && !returns" v-model="filter" aria-label="状态">
      <option value="">全部状态</option>
      <option v-for="(v, k) in states" :key="k" :value="k">{{ v }}</option>
    </select>
    <button class="primary" :disabled="busy">查询</button
    ><button type="button" @click="search(true)">重置</button>
  </form>
  <div class="results">
    <p v-if="error" role="alert">
      读取失败，{{ error }}
      <button class="link" @click="refresh()">重试</button>
    </p>
    <p v-else-if="busy" class="empty" role="status">正在加载…</p>
    <template v-else>
      <div ref="table" class="desktop-record-table ledger">
        <table>
          <thead>
            <tr>
              <th
                v-for="v in fields"
                :key="v"
                :class="{ amount: /价|款$|差额|应收|已退/.test(v) }"
              >
                {{ v }}
              </th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in rows" :key="r.id">
              <td>
                <button
                  class="link name"
                  :disabled="pick && disabled"
                  @click="emit(pick ? 'add' : 'show', r.raw)"
                >
                  {{ r.name }}</button
                ><small class="code-line">{{ r.meta }}</small>
              </td>
              <td>
                <span v-if="returns">{{ r.state }}</span
                ><StatusText v-else :text="r.state" />
              </td>
              <td
                v-for="(v, i) in r.values"
                :key="i"
                :class="{ amount: v.startsWith('¥') }"
              >
                {{ v }}
              </td>
              <td>
                <div class="row-actions">
                  <button
                    class="link"
                    :disabled="pick && disabled"
                    @click="emit(pick ? 'add' : 'show', r.raw)"
                  >
                    {{ pick ? "加入" : "查看" }}</button
                  ><button
                    v-if="products && !pick"
                    class="link"
                    @click="emit('edit', r.raw)"
                  >
                    编辑
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="mobile-record-list">
        <article v-for="r in rows" :key="r.id">
          <div class="mobile-record-heading">
            <button
              class="link name"
              :disabled="pick && disabled"
              @click="emit(pick ? 'add' : 'show', r.raw)"
            >
              {{ r.name }}</button
            ><span v-if="returns">{{ r.state }}</span
            ><StatusText v-else :text="r.state" />
          </div>
          <small>{{ r.meta }}</small>
          <p>
            <span v-for="(v, i) in r.values" :key="i" class="datum"
              >{{ fields[i + 2] }} {{ v }}</span
            >
          </p>
          <div class="row-actions">
            <button
              class="link"
              :disabled="pick && disabled"
              @click="emit(pick ? 'add' : 'show', r.raw)"
            >
              {{ pick ? "加入" : "查看" }}</button
            ><button
              v-if="products && !pick"
              class="link"
              @click="emit('edit', r.raw)"
            >
              编辑
            </button>
          </div>
        </article>
      </div>
      <p v-if="!rows.length" class="empty">
        {{ active.q || active.state ? "无匹配记录" : "暂无记录" }}
        <button
          v-if="active.q || active.state"
          class="link"
          @click="search(true)"
        >
          重置条件
        </button>
      </p>
      <div v-else class="pager">
        共 {{ result.total }} 条<button
          :disabled="result.page === 1"
          @click="turn(-1)"
        >
          上一页</button
        >{{ result.page }} / {{ Math.ceil(result.total / 10)
        }}<button :disabled="result.page * 10 >= result.total" @click="turn(1)">
          下一页
        </button>
      </div>
    </template>
  </div>
</template>
