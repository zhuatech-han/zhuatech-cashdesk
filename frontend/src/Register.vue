<!-- 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2 -->
<script setup>
import { ref } from "vue";
import Till from "./Till.vue";
import Ledger from "./Ledger.vue";
import RecordDrawer from "./RecordDrawer.vue";
import { money, cents } from "./common.js";
const props = defineProps({
  kind: { type: String, required: true },
  api: { type: Function, required: true },
  me: { type: Object, required: true },
});
const list = ref(),
  detail = ref(),
  form = ref(),
  draft = ref({}),
  busy = ref(false),
  error = ref(""),
  msg = ref("");
function edit(r) {
  draft.value = r
    ? { ...r, active: !!r.active, price: (r.price / 100).toFixed(2) }
    : { active: true };
  error.value = "";
  form.value.showModal();
}
async function save() {
  if (busy.value) return;
  busy.value = true;
  error.value = "";
  try {
    const price = cents(draft.value.price);
    if (!price || price > 10000000)
      throw Error("单价需为 0.01 至 100000 元，最多两位小数");
    await props.api("product", { ...draft.value, price });
    form.value.close();
    detail.value = null;
    msg.value = "商品已保存";
    await list.value.refresh();
  } catch (e) {
    error.value = e.message;
  } finally {
    busy.value = false;
  }
}
defineExpose({ edit, refresh: () => list.value?.refresh() });
</script>
<template>
  <template v-if="kind === 'products'">
    <p v-if="msg" role="status">{{ msg }}</p>
    <Ledger
      ref="list"
      :api="api"
      kind="products"
      @edit="edit"
      @show="detail = $event"
    />
    <RecordDrawer v-if="detail" :title="detail.title" @close="detail = null">
      <div class="detail-context">
        商品档案 · {{ detail.active ? "启用" : "停用" }}
      </div>
      <div class="detail-meta">条码　{{ detail.code }}</div>
      <button class="primary" @click="edit(detail)">编辑</button>
      <div class="details-grid">
        <div class="muted">商品单价</div>
        <div>{{ money(detail.price) }}</div>
        <div class="muted">版本</div>
        <div>{{ detail.revision }}</div>
      </div>
    </RecordDrawer>
    <dialog ref="form" class="editor" @cancel="busy && $event.preventDefault()">
      <form @submit.prevent="save">
        <h2>{{ draft.revision ? "编辑" : "新增" }}商品</h2>
        <div class="editor-body">
          <label
            ><span>商品条码</span
            ><input
              v-model.trim="draft.code"
              required
              pattern="[A-Za-z0-9_\-]{1,32}"
              :readonly="!!draft.revision"
              placeholder="字母、数字、下划线或短横线"
          /></label>
          <label
            ><span>商品名称</span
            ><input v-model.trim="draft.title" maxlength="64" required
          /></label>
          <label
            ><span>单价（元）</span
            ><input v-model="draft.price" inputmode="decimal" required
          /></label>
          <label><input v-model="draft.active" type="checkbox" />启用</label>
          <p v-if="error" role="alert">{{ error }}</p>
        </div>
        <div class="bar">
          <button type="button" :disabled="busy" @click="form.close()">
            取消</button
          ><button class="primary" :disabled="busy">保存</button>
        </div>
      </form>
    </dialog>
  </template>
  <Till v-else ref="list" :api="api" :me="me" :kind="kind" />
</template>
