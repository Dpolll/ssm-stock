-- ============================================================
-- 初始化数据（小样本，正式交付的 02_seed.sql 由全量抓取后导出）
-- 用法：mysql -uroot -p stock_ssm < 02_seed_sample.sql
-- ============================================================
USE stock_ssm;

-- 管理员账号：password 列必须是 BCrypt 哈希，下面这串是占位符，先替换再执行！
-- 生成方式（在你项目的任意 main 或测试里跑一行）：
--   System.out.println(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("admin123"));
-- 或者用在线 BCrypt 生成器，cost=10，明文选 admin123，把结果粘到下面。
INSERT INTO sys_user (username, password, role)
VALUES ('admin', 'REPLACE_WITH_BCRYPT_OF_admin123', 'ADMIN')
ON DUPLICATE KEY UPDATE role = VALUES(role);

-- 三只样例股票（部分沪深300 成分股，market：1=沪 0=深）
INSERT INTO stock (code, name, market, is_hs300) VALUES
  ('600519', '贵州茅台', 1, 1),
  ('000001', '平安银行', 0, 1),
  ('300750', '宁德时代', 0, 1)
ON DUPLICATE KEY UPDATE name = VALUES(name);

-- 一条抓取历史（可选）
INSERT INTO fetch_task (started_at, finished_at, total, ok, failed, status, message)
VALUES (NOW(), NOW(), 0, 0, 0, 'DONE', 'seed');
