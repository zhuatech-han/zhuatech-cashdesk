<!-- 知华科技（上海如静知华信息科技有限公司） · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2 -->
<script setup>
defineProps({ text: { type: String, required: true } });
</script>
<template>
  <span
    class="record-status"
    :class="{
      waiting: ['挂单', '部分退货'].includes(text),
      working: ['当班', '已取单'].includes(text),
      'record-status--success': [
        '成功',
        '启用',
        '显示',
        '已收款',
        '已交班',
        '已退清',
      ].includes(text),
      'record-status--error': ['失败', '拒绝', '有差额', '异常'].includes(text),
    }"
    ><i class="record-status-dot" aria-hidden="true"></i>{{ text || "—" }}</span
  >
</template>
