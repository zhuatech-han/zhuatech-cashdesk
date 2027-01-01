# CashDesk · 知华门店收银系统

[English](README.en.md) · [部署与操作手册](docs/operations.md) · [许可](LICENSE) · [下载 v1.0.0](https://github.com/zhuatech-han/zhuatech-cashdesk/releases/tag/v1.0.0)

上海如静知华信息科技有限公司 · [知华科技](https://www.zhuatech.cn/)

**商业授权与定制开发**　微信 zhuatech、zhuatech2 · [双微信二维码](#授权与联系) · [han@zhuatech.cn](mailto:han@zhuatech.cn)

收银员清点备用金后开班，用扫码枪或名称查找商品。顾客暂时离开可以挂单，回来后取单继续结算。店长可授权折扣和分次退货，按班次核对收款、退款及钱箱差额。

| 环节 | 操作与核对 |
| --- | --- |
| 开单 | 商品条码、启停与价格维护，按行计算折扣，保存成交快照 |
| 收款 | 现金实收找零、线下非现金登记、小票查询与重打 |
| 退货 | 按原单商品和件数分次退，累计不超实付，跨班退款记入经办班次 |
| 交班 | 分列两类收退款，实点现金与应有金额核对，差额需说明 |
| 管理 | 部门、员工、角色、菜单、审计与数据备份 |

单店单实例。现金与非现金均由门店线下完成收付，本系统只登记，不代扣、不自动退款。无库存账、支付渠道对接或税务开票。金额以整数分存储，折后行金额四舍五入，累计退款按件数向下取整、最后一件补差。请求号、原单和班次锁用于防重与对账。

## 本机启动

Node.js 24.19 · Vue 3.5.43 · Vite 8.1.5 · Wind · Java 21 · Spring Boot 4.0.7 · MySQL 8.4 · Docker Compose v2

```sh
npm ci --ignore-scripts
npm run verify
node scripts/init-env.js
docker compose up -d --build --wait --wait-timeout 240
```

访问 http://127.0.0.1:4352/ ，用 admin 与本机 .env 中随机生成的 ADMIN_PASSWORD 登录。请保密并及时改密。首次建库含 12 件虚构示例商品。营业前停用示例，配置同源 HTTPS 与 COOKIE_SECURE=true。备份用 npm run backup，恢复只允许空库。测试命令会写入数据，限独立测试实例，详见手册。

## 实测截图

示例中 4 件商品原价 32.78 元，九折后应收 29.50 元，收到 50 元找零 20.50 元。截图使用模拟业务数据和 Edge Chromium 桌面及手机视口。

### 收银台

![收银台](docs/images/pos-1440.png)

### 商品档案

![商品档案](docs/images/products-1440.png)

### 商品详情

![商品详情](docs/images/detail-1440.png)

### 编辑单价

![编辑单价](docs/images/edit-1440.png)

### 开班备用金

![开班备用金](docs/images/open.png)

### 小票与挂单

![小票与挂单](docs/images/held.png)

### 取单

![取单](docs/images/resume.png)

### 现金实收与找零

![现金实收与找零](docs/images/pay.png)

### 销售小票

![销售小票](docs/images/receipt.png)

### 交班对账

![交班对账](docs/images/close.png)

### 交班记录

![交班记录](docs/images/reports.png)

### 班次明细

![班次明细](docs/images/shift.png)

### 本班退款

![本班退款](docs/images/shift-returns.png)

### 角色权限

![角色权限](docs/images/roles.png)

### 员工账号

![员工账号](docs/images/accounts.png)

### 审计日志

![审计日志](docs/images/audit.png)

### 读取失败与重试

![读取失败与重试](docs/images/retry.png)

### 员工登录

![员工登录](docs/images/login.png)

### 手机操作

<img src="docs/images/pos-390.png" alt="手机开单" width="275"> <img src="docs/images/pay-phone.png" alt="现金登记" width="275">

<img src="docs/images/offline.png" alt="非现金登记" width="275"> <img src="docs/images/receipt-phone.png" alt="手机小票" width="275">

<img src="docs/images/refund.png" alt="分次退货" width="275"> <img src="docs/images/returned.png" alt="退款记录" width="275">

<img src="docs/images/products-390.png" alt="手机商品列表" width="275"> <img src="docs/images/edit-390.png" alt="手机编辑" width="275">

[桌面收银台](docs/images/pos-1366.png)　[窄屏收银台](docs/images/pos-360.png)　[桌面商品档案](docs/images/products-1366.png)　[窄屏商品档案](docs/images/products-360.png)　[手机商品详情](docs/images/detail-390.png)

## 授权与联系

自有源码仅限个人学习、技术研究与非商业交流。商用、企业私有化部署、二次开发与定制须事先取得书面授权。软件按现状提供，详见[非商业许可](LICENSE)及[第三方声明](vendor/README.md)。[问题反馈](https://github.com/zhuatech-han/zhuatech-cashdesk/issues)请附复现步骤与脱敏截图，安全问题请私下联系 [han@zhuatech.cn](mailto:han@zhuatech.cn)。

[unslop](https://github.com/heydamir/unslop) by Damir Sokolovsky (@heydamir) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)

| 微信 zhuatech | 微信 zhuatech2 |
| --- | --- |
| <img src="public/brand/wechat-zhuatech.png" width="180" alt="微信 zhuatech"> | <img src="public/brand/wechat-zhuatech2.png" width="180" alt="微信 zhuatech2"> |
