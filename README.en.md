# CashDesk · Store point of sale

[中文](README.md) · [Operations manual in Chinese](docs/operations.md) · [License](LICENSE) · [Release](https://github.com/zhuatech-han/zhuatech-cashdesk/releases/tag/v1.0.0)

ZhuaTech · Shanghai Rujing Zhihua Information Technology Co., Ltd. (上海如静知华信息科技有限公司) · [Website](https://www.zhuatech.cn/)

For commercial licensing or custom development contact [han@zhuatech.cn](mailto:han@zhuatech.cn) or [jack@zhuatech.cn](mailto:jack@zhuatech.cn). WhatsApp [+86 17521234993](https://wa.me/8617521234993). WeChat zhuatech / zhuatech2.

Open a shift with a cash float, scan barcodes with a keyboard wedge or find an item by name. Hold and retrieve baskets, apply authorized discounts, calculate change and print receipts. Track cash and other offline payments separately. Record returns by line and quantity, including returns in a later shift. Staff can reconcile the drawer and explain discrepancies.

This single-store, single-instance application records payments and refunds performed separately by staff. It never moves money. No payment gateway, inventory ledger or fiscal invoicing is included. The interface and sample catalog are in Chinese. Amounts are in CNY, stored as integer fen. Discounts round half up per line. Refunds use the difference between cumulative prorated amounts rounded down. Each request carries a unique identifier. Shift and ticket row locks protect concurrent operations.

## Start locally

Node.js 24.19 · Vue 3.5.43 · Vite 8.1.5 · Wind · Java 21 · Spring Boot 4.0.7 · MySQL 8.4 · Docker Compose v2

```sh
npm ci --ignore-scripts
npm run verify
node scripts/init-env.js
docker compose up -d --build --wait --wait-timeout 240
```

Visit http://127.0.0.1:4352/ and sign in as admin using ADMIN_PASSWORD from the generated .env. Keep it private. Change the password and disable the 12 fictitious sample products before use. Configure same-origin HTTPS and COOKIE_SECURE=true before exposing the service. Back up with npm run backup. Restore only into an empty database. Run tests only on a disposable instance using CASH_TEST_ENV=.env CHANNEL=chromium npm test after installing Playwright Chromium.

## Screenshots

The sample basket has four items. After a 10% discount the total is CNY 29.50. A CNY 50 note leaves CNY 20.50 in change. Images use test data in Edge Chromium with simulated mobile viewports.

### Register

![Register](docs/images/pos-1440.png)

### Product catalog

![Product catalog](docs/images/products-1440.png)

### Product details

![Product details](docs/images/detail-1440.png)

### Price editor

![Price editor](docs/images/edit-1440.png)

### Opening float

![Opening float](docs/images/open.png)

### Tickets and held baskets

![Tickets and held baskets](docs/images/held.png)

### Resume a held basket

![Resume a held basket](docs/images/resume.png)

### Cash and change

![Cash and change](docs/images/pay.png)

### Printable receipt

![Printable receipt](docs/images/receipt.png)

### Till reconciliation

![Till reconciliation](docs/images/close.png)

### Shift history

![Shift history](docs/images/reports.png)

### Shift breakdown

![Shift breakdown](docs/images/shift.png)

### Refunds in this shift

![Refunds in this shift](docs/images/shift-returns.png)

### Role permissions

![Role permissions](docs/images/roles.png)

### Staff directory

![Staff directory](docs/images/accounts.png)

### Audit log

![Audit log](docs/images/audit.png)

### Retry after a read failure

![Retry after a read failure](docs/images/retry.png)

### Staff sign-in

![Staff sign-in](docs/images/login.png)

### Mobile views

<img src="docs/images/pos-390.png" alt="Mobile basket" width="275"> <img src="docs/images/pay-phone.png" alt="Cash entry" width="275">

<img src="docs/images/offline.png" alt="Offline non-cash entry" width="275"> <img src="docs/images/receipt-phone.png" alt="Mobile receipt" width="275">

<img src="docs/images/refund.png" alt="Partial return" width="275"> <img src="docs/images/returned.png" alt="Refund history" width="275">

<img src="docs/images/products-390.png" alt="Mobile catalog" width="275"> <img src="docs/images/edit-390.png" alt="Mobile editor" width="275">

[Desktop register](docs/images/pos-1366.png)　[Narrow register](docs/images/pos-360.png)　[Desktop catalog](docs/images/products-1366.png)　[Narrow catalog](docs/images/products-360.png)　[Mobile details](docs/images/detail-390.png)

## License and contact

Personal study, technical research and non-commercial exchange only. Prior written authorization is required for commercial use, enterprise deployment and customization. Provided as is under the [ZhuaTech Non-Commercial Source License](LICENSE). See [third-party notices](vendor/README.md). Report issues with sanitized reproduction steps. Send security reports privately to [han@zhuatech.cn](mailto:han@zhuatech.cn).

[unslop](https://github.com/heydamir/unslop) by Damir Sokolovsky (@heydamir) · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)

| WeChat zhuatech | WeChat zhuatech2 |
| --- | --- |
| <img src="public/brand/wechat-zhuatech.png" width="180" alt="WeChat zhuatech"> | <img src="public/brand/wechat-zhuatech2.png" width="180" alt="WeChat zhuatech2"> |
