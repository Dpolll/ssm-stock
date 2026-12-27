package com.campus.stock.service;

import com.campus.stock.entity.Stock;
import com.campus.stock.entity.StockDaily;
import com.campus.stock.mapper.StockDailyMapper;
import com.campus.stock.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 选股筛选：对每个候选股票，用最近 90 天的日线现算指标，判断是否命中策略。
 * 4 个策略：均线金叉 / RSI 超卖 / 放量突破 / MACD 金叉。
 */
@Service
public class ScreenService {

    @Autowired
    private StockDailyMapper dailyMapper;
    @Autowired
    private StockMapper stockMapper;

    /** 一个选股策略。 */
    public static final class Strategy {
        public final String key;
        public final String name;
        public final String desc;

        Strategy(String key, String name, String desc) {
            this.key = key;
            this.name = name;
            this.desc = desc;
        }
    }

    public static final List<Strategy> STRATEGIES = Arrays.asList(
            new Strategy("golden_cross", "均线金叉", "MA5 上穿 MA20，短期走势转强"),
            new Strategy("rsi_oversold", "RSI 超卖", "RSI(14) < 30，可能跌过头"),
            new Strategy("volume_breakout", "放量突破", "成交量 > 20 日均量 × 2，且创 20 日新高"),
            new Strategy("macd_golden", "MACD 金叉", "DIF 上穿 DEA，动能转多")
    );

    public static Strategy find(String key) {
        for (Strategy s : STRATEGIES) {
            if (s.key.equals(key)) {
                return s;
            }
        }
        return null;
    }

    /** 跑一个策略，返回 {strategy,name,desc,date,count,total,list[]}。 */
    public Map<String, Object> screen(String key) {
        Strategy st = find(key == null ? "" : key.trim().toLowerCase());
        if (st == null) {
            throw new IllegalArgumentException("未知策略：" + key);
        }

        // 最近 90 天全部日线，按 code 分组
        Map<String, List<StockDaily>> grouped = new LinkedHashMap<>();
        for (StockDaily d : dailyMapper.selectForScreen(90)) {
            List<StockDaily> bars = grouped.get(d.getCode());
            if (bars == null) {
                bars = new ArrayList<>();
                grouped.put(d.getCode(), bars);
            }
            bars.add(d);
        }

        // code -> name
        Map<String, String> names = new HashMap<>();
        for (Stock s : stockMapper.listAll()) {
            names.put(s.getCode(), s.getName());
        }

        List<Map<String, Object>> hits = new ArrayList<>();
        LocalDate lastDate = null;

        for (Map.Entry<String, List<StockDaily>> e : grouped.entrySet()) {
            List<StockDaily> bars = e.getValue();
            int n = bars.size();
            if (n < 30) {
                continue;              // 数据不足 30 根，指标不可信
            }
            double[] close = new double[n];
            double[] vol = new double[n];
            for (int i = 0; i < n; i++) {
                close[i] = bars.get(i).getClose().doubleValue();
                vol[i] = bars.get(i).getVolume() == null ? 0 : bars.get(i).getVolume();
            }

            String detail = match(st.key, close, vol);
            if (detail == null) {
                continue;
            }

            StockDaily last = bars.get(n - 1);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("code", e.getKey());
            row.put("name", names.getOrDefault(e.getKey(), ""));
            row.put("close", last.getClose());
            row.put("pctChg", last.getPctChg());
            row.put("detail", detail);
            hits.add(row);

            if (lastDate == null || last.getTradeDate().isAfter(lastDate)) {
                lastDate = last.getTradeDate();
            }
        }

        hits.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                BigDecimal x = (BigDecimal) a.get("pctChg");
                BigDecimal y = (BigDecimal) b.get("pctChg");
                if (x == null && y == null) {
                    return 0;
                }
                if (x == null) {
                    return 1;
                }
                if (y == null) {
                    return -1;
                }
                return y.compareTo(x);   // 涨幅大的在前
            }
        });

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("strategy", st.key);
        out.put("name", st.name);
        out.put("desc", st.desc);
        out.put("date", lastDate == null ? null : lastDate.toString());
        out.put("count", hits.size());
        out.put("total", grouped.size());
        out.put("list", hits);
        return out;
    }

    /** 命中返回一段详情文字，不命中返回 null。 */
    private String match(String key, double[] close, double[] vol) {
        int n = close.length;

        if ("golden_cross".equals(key)) {
            Double[] ma5 = IndicatorService.ma(close, 5);
            Double[] ma20 = IndicatorService.ma(close, 20);
            if (ma5[n - 2] == null || ma20[n - 2] == null
                    || ma5[n - 1] == null || ma20[n - 1] == null) {
                return null;
            }
            if (ma5[n - 2] <= ma20[n - 2] && ma5[n - 1] > ma20[n - 1]) {
                return String.format("MA5 %.2f 上穿 MA20 %.2f", ma5[n - 1], ma20[n - 1]);
            }
            return null;
        }

        if ("rsi_oversold".equals(key)) {
            Double[] rsi = IndicatorService.rsi(close, 14);
            if (rsi[n - 1] == null) {
                return null;
            }
            if (rsi[n - 1] < 30) {
                return String.format("RSI(14) = %.1f", rsi[n - 1]);
            }
            return null;
        }

        if ("volume_breakout".equals(key)) {
            if (n < 21) {
                return null;
            }
            double sum = 0;
            for (int i = n - 21; i <= n - 2; i++) {
                sum += vol[i];
            }
            double avg = sum / 20.0;
            if (avg <= 0) {
                return null;
            }
            double mx = 0;
            for (int i = n - 20; i <= n - 1; i++) {
                if (close[i] > mx) {
                    mx = close[i];
                }
            }
            if (vol[n - 1] > 2 * avg && close[n - 1] >= mx) {
                return String.format("量 %.1f 倍 20 日均量 · 创 20 日新高", vol[n - 1] / avg);
            }
            return null;
        }

        if ("macd_golden".equals(key)) {
            IndicatorService.Macd m = IndicatorService.macd(close);
            if (m.dif[n - 2] == null || m.dea[n - 2] == null
                    || m.dif[n - 1] == null || m.dea[n - 1] == null) {
                return null;
            }
            if (m.dif[n - 2] <= m.dea[n - 2] && m.dif[n - 1] > m.dea[n - 1]) {
                return String.format("DIF %.3f 上穿 DEA %.3f", m.dif[n - 1], m.dea[n - 1]);
            }
            return null;
        }

        return null;
    }
}
