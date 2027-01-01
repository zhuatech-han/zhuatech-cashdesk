<!-- 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2 -->
<script setup>
import { money, date } from "./common.js";
defineProps({ receipt: { type: Object, required: true } });
</script>
<template>
  <div class="paper">
    <h2>销售小票 · {{ receipt.id }}</h2>
    <p>班次 {{ receipt.shift_id }}　收银员 {{ receipt.clerk }}</p>
    <p>{{ date(receipt.paid || receipt.created) }}</p>
    <div class="perforation">
      <div v-for="i in receipt.items" :key="i.code" class="pair">
        <div>
          {{ i.title
          }}<small class="code-line"
            >{{ money(i.price) }} × {{ i.qty }}
            <span v-if="i.taken"> · 已退 {{ i.taken }}</span></small
          >
        </div>
        <span>{{ money(i.amount) }}</span>
      </div>
    </div>
    <div class="pair">
      原价<span>{{ money(receipt.gross) }}</span>
    </div>
    <div class="pair">
      优惠（按 {{ receipt.rate }}% 计）<span>{{
        money(receipt.gross - receipt.due)
      }}</span>
    </div>
    <div class="pair total">
      应收<strong>{{ money(receipt.due) }}</strong>
    </div>
    <template v-if="receipt.paid">
      <div class="pair">
        {{ receipt.method }}实收<span>{{ money(receipt.tender) }}</span>
      </div>
      <div v-if="receipt.method === '现金'" class="pair">
        找零<span>{{ money(receipt.tender - receipt.due) }}</span>
      </div>
      <div v-if="receipt.returned" class="pair">
        累计退款<span>{{ money(receipt.returned) }}</span>
      </div>
      <div v-for="r in receipt.returns" :key="r.id" class="perforation">
        <div class="pair">
          {{ r.title }} × {{ r.qty }}<span>退 {{ money(r.amount) }}</span>
        </div>
        {{ date(r.created) }} · {{ r.clerk }} · {{ r.reason }}
      </div>
    </template>
  </div>
</template>
