package com.campus.stock.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 东财行情抓取（纯 JDK8，无第三方依赖，方便你直接拷进 SSM 项目当 Service 的核心）。
 *
 * 实测结论（2026-12）：
 *   - 日线接口：https://push2his.eastmoney.com/api/qt/stock/kline/get
 *   - 必带 User-Agent + Referer: https://quote.eastmoney.com/ ，否则容易拿空数据
 *   - 字段顺序（fields2=f51..f61）：
 *       f51 日期 f52 开盘 f53 收盘 f54 最高 f55 最低 f56 成交量(手) f57 成交额(元)
 *       f58 振幅  f59 涨跌幅  f60 涨跌额 f61 换手率
 *     ⚠ 别把 f58 当涨跌幅 —— 它是振幅，涨跌幅是 f59（茅台 12-23：振幅 1.35 / 涨跌幅 0.38）
 *   - secid = 市场位 + "." + 代码，沪市 1.600519 / 深市 0.000001
 *   - fqt: 0 不复权 / 1 前复权 / 2 后复权，本系统统一用 1
 *   - klt: 101 日线 / 102 周线 / 103 月线
 *   - 沪深300 成分股名单：clist 接口 fs=b:BK0500（实测 total=300）
 */
public final class StockKlineFetcher {

    private StockKlineFetcher() {
    }

    /** 熔断：东财一旦失败，10 分钟内不再试它（否则 300 只每只都白等一次请求）。 */
    private static volatile long eastmoneyBlockedUntil = 0;

    /** 一根日线。 */
    public static final class Kline {
        public String tradeDate;
        public double open;
        public double high;
        public double low;
        public double close;
        public long volume;      // 手
        public double amount;    // 元
        public double pctChg;    // %
    }

    /** 股票基本信息（从沪深300 名单接口拿到的）。 */
    public static final class StockBrief {
        public final String code;
        public final String name;

        public StockBrief(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    private static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";
    private static final String REFERER = "https://quote.eastmoney.com/";

    private static final String KLINE_API =
            "https://push2his.eastmoney.com/api/qt/stock/kline/get";
    /** 沪深300 名单：⚠ 实测 pz 最大只吃 100，写 500 也只回 100 条，必须翻页。 */
    private static final String HS300_API =
            "https://push2.eastmoney.com/api/qt/clist/get?po=1&np=1&fltt=2&invt=2"
                    + "&fid=f3&fs=b:BK0500&fields=f12,f14";

    /**
     * 备用源：腾讯前复权日线。
     * 实测东财会在批量抓取后被限流（连 lmt=5 都直接断流），此时切这里：
     *   https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param=sh600519,day,,,500,qfq
     * 数组顺序 [date, open, close, high, low, volume(手)]；⚠ 没有成交额，pct_chg 要自己用前收算。
     */
    private static final String TENCENT_API =
            "https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param=";

    /** f51..f61，字段含义见类注释。 */
    private static final String FIELDS2 = "f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61";

    private static final Pattern KLINES_BLOCK = Pattern.compile("\"klines\":\\[(.*?)\\]");
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");

    /** 沪深300 名单接口返回的 {"f12":"601319","f14":"中国人保"} 片段。 */
    private static final Pattern HS300_ITEM =
            Pattern.compile("\"f12\":\"(\\d{6})\",\"f14\":\"([^\"]+)\"");

    /**
     * 抓一只股票的日线（前复权）。
     *
     * @param market 市场位：1=沪，0=深（用 marketOf(code) 自动判断）
     * @param code   6 位代码
     * @param limit  最多取多少根（500 约 2 年，1000 约 4 年）
     */
    public static List<Kline> fetchDaily(int market, String code, int limit) throws IOException {
        String url = KLINE_API
                + "?secid=" + market + "." + code
                + "&klt=101&fqt=1&lmt=" + limit + "&end=20500101"
                + "&fields1=f1,f2,f3,f4,f5,f6&fields2=" + FIELDS2;
        // 东财只试一次：被限流时 3 次重试（1s/3s/7s）会拖死整批，失败立刻切腾讯并熔断 10 分钟
        if (System.currentTimeMillis() >= eastmoneyBlockedUntil) {
            try {
                String body = get(url, 1);
                List<Kline> list = parseKlines(body);
                if (!list.isEmpty()) {
                    return list;
                }
            } catch (IOException em) {
                eastmoneyBlockedUntil = System.currentTimeMillis() + 10L * 60 * 1000;
            }
        }
        return fetchTencent(market, code, limit);
    }

    /** 腾讯前复权日线（备用源）：pct_chg 用前收算，amount 无数据置 0。 */
    private static List<Kline> fetchTencent(int market, String code, int limit) throws IOException {
        String prefix = market == 1 ? "sh" : "sz";
        String url = TENCENT_API + prefix + code + ",day,,," + limit + ",qfq";
        String body = get(url, 3);

        List<Kline> list = new ArrayList<>();
        int i = body.indexOf("\"qfqday\":[");
        if (i < 0) {
            i = body.indexOf("\"day\":[");
        }
        if (i < 0) {
            return list;
        }
        int start = body.indexOf('[', i);
        int depth = 0;
        int end = -1;
        for (int k = start; k < body.length(); k++) {
            char c = body.charAt(k);
            if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0) {
                    end = k;
                    break;
                }
            }
        }
        if (end < 0) {
            return list;
        }
        String block = body.substring(start, end + 1);
        Matcher arr = Pattern.compile("\\[([^\\[\\]]+)\\]").matcher(block);
        double prevClose = 0;
        while (arr.find()) {
            String[] p = arr.group(1).replace("\"", "").split(",");
            if (p.length < 6) {
                continue;
            }
            Kline k = new Kline();
            k.tradeDate = p[0].trim();
            k.open = Double.parseDouble(p[1]);
            k.close = Double.parseDouble(p[2]);
            k.high = Double.parseDouble(p[3]);
            k.low = Double.parseDouble(p[4]);
            k.volume = (long) Double.parseDouble(p[5]);
            k.amount = 0;   // 腾讯不返回成交额
            k.pctChg = prevClose > 0 ? (k.close - prevClose) / prevClose * 100.0 : 0.0;
            prevClose = k.close;
            list.add(k);
        }
        return list;
    }

    /**
     * 沪深300 成分股名单（实测 total=300）。
     * ⚠ clist 接口的 pz 上限是 100：不翻页只能拿到 100 只，你还以为池子就是 300 —— 答辩演示一搜代码就露。
     */
    public static List<StockBrief> fetchHs300() throws IOException {
        final int pageSize = 100;
        List<StockBrief> all = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int pn = 1; pn <= 10; pn++) {
            String body = get(HS300_API + "&pn=" + pn + "&pz=" + pageSize, 3);
            Matcher m = HS300_ITEM.matcher(body);
            int added = 0;
            while (m.find()) {
                if (seen.add(m.group(1))) {
                    all.add(new StockBrief(m.group(1), m.group(2)));
                    added++;
                }
            }
            if (added < pageSize) {
                break;   // 最后一页
            }
        }
        return all;
    }

    /** 沪市 6 开头 → 1；深市 000/002/300 开头 → 0。北交所不在沪深300，无需处理。 */
    public static int marketOf(String code) {
        return code != null && code.startsWith("6") ? 1 : 0;
    }

    // ------------------------------------------------------------------

    private static List<Kline> parseKlines(String body) {
        List<Kline> list = new ArrayList<>();
        Matcher block = KLINES_BLOCK.matcher(body);
        if (!block.find()) {
            // data 为 null 或该代码无数据：返回空表，由调用方计入 failed，不要静默当成功
            return list;
        }
        Matcher item = QUOTED.matcher(block.group(1));
        while (item.find()) {
            String[] p = item.group(1).split(",");
            if (p.length < 9) {
                continue;
            }
            Kline k = new Kline();
            k.tradeDate = p[0];
            k.open = Double.parseDouble(p[1]);
            k.close = Double.parseDouble(p[2]);
            k.high = Double.parseDouble(p[3]);
            k.low = Double.parseDouble(p[4]);
            k.volume = (long) Double.parseDouble(p[5]);
            k.amount = Double.parseDouble(p[6]);
            // p[7] 是振幅，跳过；p[8] 才是涨跌幅
            k.pctChg = Double.parseDouble(p[8]);
            list.add(k);
        }
        return list;
    }

    /** 带重试的 GET（等待 1s / 3s / 7s）。attempts=1 表示不重试。 */
    private static String get(String url, int attempts) throws IOException {
        long[] waits = {1000L, 3000L, 7000L};
        IOException last = null;
        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                return getOnce(url);
            } catch (IOException e) {
                last = e;
                if (attempt < attempts - 1) {
                    try {
                        Thread.sleep(waits[Math.min(attempt, waits.length - 1)]);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new IOException("interrupted", ie);
                    }
                }
            }
        }
        throw last == null ? new IOException("fetch failed") : last;
    }

    private static String getOnce(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", UA);
        conn.setRequestProperty("Referer",
                url.contains("gtimg") ? "https://gu.qq.com/" : REFERER);
        conn.setRequestProperty("Accept", "*/*");

        int status = conn.getResponseCode();
        if (status != 200) {
            throw new IOException("HTTP " + status + " for " + url);
        }

        StringBuilder sb = new StringBuilder();
        try (InputStream in = conn.getInputStream();
             BufferedReader br = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            char[] buf = new char[8192];
            int n;
            while ((n = br.read(buf)) > 0) {
                sb.append(buf, 0, n);
            }
        }
        String body = sb.toString();
        if (body.length() == 0) {
            throw new IOException("empty body");
        }
        return body;
    }
}
