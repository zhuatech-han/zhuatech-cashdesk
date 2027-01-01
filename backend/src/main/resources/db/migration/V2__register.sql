-- 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
CREATE TABLE products (
 code VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
 title VARCHAR(64) NOT NULL, price BIGINT NOT NULL CHECK(price BETWEEN 1 AND 10000000),
 active BOOLEAN NOT NULL DEFAULT TRUE, revision INT NOT NULL DEFAULT 1
);
INSERT INTO products(code,title,price) VALUES
 ('69010001','原味鲜牛奶 250 ml',550),('69010002','全麦吐司 400 g',1390),
 ('69010003','冷萃咖啡 300 ml',1280),('69010004','海盐苏打饼干 120 g',650),
 ('69010005','茉莉花茶 500 ml',490),('69010006','矿泉水 550 ml',200),
 ('69010007','红豆面包',580),('69010008','白桃气泡水 330 ml',590),
 ('69010009','每日坚果 25 g',699),('69010010','香草酸奶 150 g',760),
 ('69010011','黑巧克力 80 g',2290),('69010012','手提纸袋',30);
CREATE TABLE shifts (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, clerk VARCHAR(40) NOT NULL,
 started BIGINT NOT NULL, ended BIGINT, opening BIGINT NOT NULL,
 cash BIGINT NOT NULL DEFAULT 0, offline BIGINT NOT NULL DEFAULT 0,
 cash_back BIGINT NOT NULL DEFAULT 0, offline_back BIGINT NOT NULL DEFAULT 0,
 sales INT NOT NULL DEFAULT 0, refunds INT NOT NULL DEFAULT 0,
 counted BIGINT, note VARCHAR(96), revision INT NOT NULL DEFAULT 0,
 current_clerk VARCHAR(40) GENERATED ALWAYS AS (IF(ended IS NULL,clerk,NULL)) STORED UNIQUE,
 FOREIGN KEY(clerk) REFERENCES m_account(login)
);
CREATE TABLE tickets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, shift_id BIGINT NOT NULL,
 basket VARCHAR(48) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
 created BIGINT NOT NULL, paid BIGINT, state VARCHAR(16) NOT NULL,
 method VARCHAR(12), tender BIGINT, gross BIGINT NOT NULL, rate INT NOT NULL,
 due BIGINT NOT NULL, returned BIGINT NOT NULL DEFAULT 0,
 CHECK(returned BETWEEN 0 AND due), FOREIGN KEY(shift_id) REFERENCES shifts(id)
);
CREATE TABLE sale_lines (
 ticket BIGINT NOT NULL, seq INT NOT NULL, code VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 title VARCHAR(64) NOT NULL, price BIGINT NOT NULL, qty INT NOT NULL,
 amount BIGINT NOT NULL, taken INT NOT NULL DEFAULT 0,
 PRIMARY KEY(ticket,code), CHECK(taken BETWEEN 0 AND qty), FOREIGN KEY(ticket) REFERENCES tickets(id)
);
CREATE TABLE returns_log (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, shift_id BIGINT NOT NULL, ticket BIGINT NOT NULL,
 code VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL, qty INT NOT NULL,
 amount BIGINT NOT NULL, created BIGINT NOT NULL, reason VARCHAR(96) NOT NULL,
 FOREIGN KEY(shift_id) REFERENCES shifts(id), FOREIGN KEY(ticket,code) REFERENCES sale_lines(ticket,code)
);
CREATE TABLE requests (
 token VARCHAR(48) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
 clerk VARCHAR(40) NOT NULL, payload TEXT NOT NULL, ticket BIGINT NOT NULL
);
