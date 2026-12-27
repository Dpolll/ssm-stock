# ssm-stock ——《基于 SSM 的股票 K 线分析与选股系统》

共识基线（六轮拷打定下来的）对应的落地代码：**A 骨架 → B 数据通道 → C 图表页**。
Spring 5.3 + SpringMVC + MyBatis 3.5 + JDK8 + Tomcat9 + MySQL8。

---

## 一、已交付内容

```
ssm-stock/
├─ pom.xml                                   war 打包：spring-webmvc/mybatis/druid/mysql/jackson/spring-security-crypto
├─ sql/
│  ├─ 01_schema.sql                          建库建表（5 张表）
│  ├─ 02_seed.sql                            ★ 15 万行初始数据（9.2MB，mysqldump 导出）
│  ├─ 03_universe.sql                        沪深300 名单（300 只，新浪 hs300 接口）
│  └─ 02_seed_sample.sql                     旧的三行样本，已被 02_seed.sql 取代
├─ scripts/
│  ├─ fetch_universe.ps1                     抓 300 只名单 → 03_universe.sql
│  ├─ export_seed.ps1                        mysqldump → 02_seed.sql
│  ├─ import_seed.ps1                        一键建库 + 灌数据 + 核对行数
│  └─ e2e_chart.py                           Playwright 端到端（登录→K线→切4指标→截图＋console）
├─ src/main/java/com/campus/stock/
│  ├─ common/Result.java · GlobalExceptionHandler.java
│  ├─ entity/  Stock · StockDaily · SysUser · Watchlist · FetchTask
│  ├─ mapper/  StockMapper · StockDailyMapper · SysUserMapper · WatchlistMapper · FetchTaskMapper
│  ├─ service/ IndicatorService · StockKlineFetcher · MarketDataService · KlineService
│  ├─ controller/ LoginController · PageController · KlineApiController · AdminFetchController
│  ├─ interceptor/AuthInterceptor.java      未登录 401/302，非 ADMIN 403
│  ├─ runner/ FetchAllRunner · FetchMissingRunner   （命令行全量抓 / 补抓）
│  └─ tool/ PasswordHashGen.java             BCrypt 哈希生成
├─ src/main/resources/
│  ├─ spring-mybatis.xml · spring-mvc.xml · mybatis-config.xml · jdbc.properties · logback.xml
│  └─ mapper/*.xml                           5 个 XML（含 batchUpsert）
├─ src/main/webapp/
│  ├─ WEB-INF/web.xml
│  ├─ WEB-INF/jsp/  login.jsp · index.jsp · chart.jsp · error.jsp
│  └─ static/js/ lightweight-charts.standalone.production.js（v4.1.3 本地单文件）
│                 chart.js  ·  static/css/app.css
└─ src/test/java/ IndicatorSelfTest（20 条手算断言）· FetchSmokeTest
```

---

## 二、实测结果（本轮真的跑过）

| 检查 | 结果 |
|---|---|
| `mvn -B -DskipTests package` | **BUILD SUCCESS**，23 个源文件，`target/ssm-stock.war` 19.5MB |
| 建库 + 灌数据（`import_seed.ps1`） | 三步全过，**15 万行导入 4.1 秒** |
| 数据库 | `stock` 300 · `stock_daily` **150,000**（300 只全到齐） · `sys_user` 1 · 最后交易日 2026-12-25 |
| Tomcat 9.0.125 部署 | `/ssm-stock/login` 200 → 登录 POST 302 → `/index` 300 行 → `/chart?code=600519` 200 |
| `/api/kline?code=600519&indicator=ma` | 200，`code:0`，**dates=500，kline=500**，`ma5/macd/rsi/boll` 都有值 |
| `/api/kline` 未登录 | **401**（拦截器生效） |
| 静态资源 | `lightweight-charts...js` 160,940 bytes · `chart.js` 6,477 bytes，均 200 |
| Playwright 端到端 | 登录→列表 300 行→K 线页 `#stock-title` = "600519 贵州茅台"→切 MACD/RSI/BOLL → canvas 7 个，**console errors = 0** |
| 截图 | `scripts/shot-ma.png` / `shot-macd.png` / `shot-rsi.png` / `shot-boll.png`（肉眼看过，蜡烛+均线+成交量+MACD 柱都在） |

---

## 三、跑起来

```powershell
# 1) 改连接：src\main\resources\jdbc.properties（本机 MySQL 账号密码 / 端口）
# 2) 建库 + 灌种子数据
pwsh -File scripts\import_seed.ps1 -Port 3307 -User root -Password 你的密码
# 3) 打包 + 部署
mvn -B -DskipTests package
copy target\ssm-stock.war <TOMCAT_HOME>\webapps\
<TOMCAT_HOME>\bin\startup.bat
# 4) 打开
http://localhost:8080/ssm-stock/login      admin / admin123
```

**重新抓数**（不需要 Tomcat）：

```powershell
mvn -q compile exec:java -Dexec.mainClass=com.campus.stock.runner.FetchAllRunner      # 全量 300 只
mvn -q compile exec:java -Dexec.mainClass=com.campus.stock.runner.FetchMissingRunner  # 只补没数据的
```

后台按钮：`POST /api/admin/fetch`（ADMIN）→ 状态看 `GET /api/admin/fetch/latest`。
定时：`MarketDataService.scheduledFetch()` @Scheduled `0 30 17 * * ?`（`spring-mybatis.xml` 里 `task:annotation-driven` 打开了）。

---

## 四、踩到的坑（答辩讲这些比讲“我用了 SSM”值钱）

1. **东财 `f58` 是振幅，`f59` 才是涨跌幅**。第一次写解析时按公开示例把 `p[7]` 当涨跌幅，实际 `p[7]` 是振幅（茅台 12-23：振幅 1.35 / 涨跌幅 0.38）。已按 `p[8]=f59` 取值。
2. **东财 `clist` 的 `pz` 上限 100**：写 `pz=500` 只回 100 条，必须 `pn=1..3&pz=100` 翻页（`fetchHs300` 已翻页）。
3. **东财会限流**：批量 300 只后 `push2his` 连 `lmt=5` 都直接断流（Java 侧报 `Tag mismatch`/连接被关），`clist` 一直 502。
   → `StockKlineFetcher.fetchDaily` 做成 **东财（1 次，失败熔断 10 分钟）→ 腾讯 fqkline（重试 3 次）**两段式。
4. **腾讯 `fqkline` 也会限流**：首轮 300 只跑到第 263 只时开始连续回 **HTTP 501**（连 600519 都 501，说明是 IP 级限流不是代码坏了）。
   → 已记 failed=37，`FetchMissingRunner` 只补缺的 37 只、每只 sleep 1.2s。
   ✅ 后续：腾讯恢复后重跑 `FetchMissingRunner`，**ok=37 fail=0 → 300/300 到齐，150,000 行**。
5. **新浪 `getKLineData` 是不复权数据**（2024-12-05 收盘 1511，库里的腾讯前复权是 1381.937），**不能当同口径备胎**，混进去会使除权日 MA 跳空，所以没接。
6. **腾讯源没有成交额**：`amount` 填 0，`pct_chg` 用前收盘自己算（第一个 bar 置 0）。K 线和指标都不依赖 amount，页面没影响。
7. **PowerShell 传参坑**：`-h127.0.0.1` 会被 PS 拆参数（报 `Unknown MySQL server host '127'`）；`$common = "-h ... -P ..."` 这一整串会被当成**一个**参数传下去。要用数组 splatting `@argList` 或 `cmd /c` 重定向（Windows PowerShell 的 `>` 会写成 UTF-16，MySQL 读不了中文注释，`Get-Content | mysql` 会按 GBK 读成乱码 → SQL 1064）。最终统一 `cmd /c "... < file"`。
8. **`@Scheduled` 在 SSM 里不会自动生效**：得 `spring-mybatis.xml` 里 `<task:annotation-driven/>` + `<task:scheduler>`（已配）。
9. **`mvn -q exec:java` 的 `-Dexec.mainClass` 一定要带引号**（PS 会把 `=` 后面的点解构）。
10. **数据口径**：`StockKlineFetcher` 内部按 `fqt=1` 前复权；`amount` 与 `pctChg` 的差异 / 缺口都在上文第 6 条。
11. **重新部署会杀掉正在跑的抓取线程**：`fetch_task` 会留下 `status=RUNNING` 的僵尸记录（页面按钮永久禁用）。
    → 加 `StartupCleanup`（InitializingBean）：启动时把 RUNNING 全部置 `FAILED`；后台页面也改成看接口的 `running` 字段判活，而不是看 `status`。

---

## 五、页面与接口清单（已实现）

### 页面（JSP，共用 `_nav.jspf` 导航 + `static/js/app.js`）

| 页面 | 路径 | 说明 |
|---|---|---|
| 登录 | `/login` | 表单登录（BCrypt + Session） |
| 行情首页 | `/index` | 4 张统计卡（总量/涨/跌/平）+ 涨幅榜·跌幅榜 TOP8 + 股票列表（搜索、分页 20 条） |
| K 线 | `/chart?code=600519` | lightweight-charts 蜡烛+成交量，MA/MACD/RSI/BOLL 切换；顶部现价/涨跌幅；+加自选 |
| 选股 | `/screen` | 4 张策略卡，点击即跑，结果表（含命中详情） |
| 自选 | `/watchlist` | 自选列表（现价/涨跌幅/日期），输入代码添加，移除 |
| 后台 | `/admin` | 股票数/数据日/最近任务 ok·failed，立即抓取按钮（3 秒轮询任务状态），最近 10 次任务 |
| 错误 | `error.jsp` | 404 / 500 |

### 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/login` · GET `/logout` | 表单登录 / 退出 |
| GET | `/api/kline?code=&indicator=ma\|macd\|rsi\|boll` | 日期 + K 线 + 当前指标（500 根） |
| GET | `/api/stocks?keyword=&page=&size=` | 分页搜索 |
| GET | `/api/me` | 当前登录人 |
| GET | `/api/market/overview` | 最新交易日涨跌统计 + 涨跌幅 TOP8 |
| GET | `/api/screen/strategies` | 4 个策略（key / name / desc） |
| GET | `/api/screen?strategy=` | 跑策略 → {name,count,total,date,list[]} |
| GET | `/api/watchlist` | 我的自选（含最新价 / 涨跌幅） |
| POST | `/api/watchlist` (code) | 加自选 |
| DELETE | `/api/watchlist/{code}` | 移除自选 |
| POST | `/api/admin/fetch` | 立即抓取（异步；已有任务在跑返回 409） |
| GET | `/api/admin/fetch/latest` | 最近一次抓取任务 |
| GET | `/api/admin/fetch/list` | 最近 10 次 |

---

## 六、下一阶段

- [x] W2：4 个选股策略 + `/api/screen` + `screen.jsp`
- [x] W3：`watchlist.jsp` + `/api/watchlist` CRUD
- [x] W3：后台 `admin.jsp`（抓取按钮 + 任务列表 + 统计）
- [x] 首页 / 登录 / K 线页 UI 重做（统一深色导航 + 卡片布局 + JS 渲染）
- [ ] W3：演示视频 + 设计文档
- [x] 补抓 37 只（`FetchMissingRunner` ok=37 fail=0，300/300，150,000 行；已重导 02_seed.sql）
