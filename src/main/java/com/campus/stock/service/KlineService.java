package com.campus.stock.service;

import com.campus.stock.entity.Stock;
import com.campus.stock.entity.StockDaily;
import com.campus.stock.mapper.StockDailyMapper;
import com.campus.stock.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 给 /api/kline 组装数据：日期 + K 线 + 当前指标。
 * 指标不落表（基线已定），每次读库后 Java 现算。
 */
@Service
public class KlineService {

    private static final int LIMIT = 500;

    @Autowired
    private StockDailyMapper dailyMapper;
    @Autowired
    private StockMapper stockMapper;

    public Map<String, Object> build(String code, String indicator) {
        List<StockDaily> bars = dailyMapper.selectByCode(code, LIMIT);
        int n = bars.size();

        List<String> dates = new ArrayList<>(n);
        List<Map<String, Object>> kline = new ArrayList<>(n);
        double[] close = new double[n];

        for (int i = 0; i < n; i++) {
            StockDaily b = bars.get(i);
            dates.add(b.getTradeDate().toString());          // yyyy-MM-dd，lightweight-charts 认
            Map<String, Object> k = new LinkedHashMap<>(8);
            k.put("open", b.getOpen());
            k.put("high", b.getHigh());
            k.put("low", b.getLow());
            k.put("close", b.getClose());
            k.put("volume", b.getVolume());
            kline.add(k);
            close[i] = b.getClose().doubleValue();
        }

        String ind = indicator == null ? "ma" : indicator.trim().toLowerCase();
        Map<String, Object> series = new LinkedHashMap<>();
        if ("macd".equals(ind)) {
            IndicatorService.Macd m = IndicatorService.macd(close);
            series.put("dif", Arrays.asList(m.dif));
            series.put("dea", Arrays.asList(m.dea));
            series.put("hist", Arrays.asList(m.hist));
        } else if ("rsi".equals(ind)) {
            series.put("rsi", Arrays.asList(IndicatorService.rsi(close, 14)));
        } else if ("boll".equals(ind)) {
            IndicatorService.Boll b = IndicatorService.boll(close, 20, 2);
            series.put("mid", Arrays.asList(b.mid));
            series.put("upper", Arrays.asList(b.upper));
            series.put("lower", Arrays.asList(b.lower));
        } else {
            ind = "ma";
            series.put("ma5", Arrays.asList(IndicatorService.ma(close, 5)));
            series.put("ma10", Arrays.asList(IndicatorService.ma(close, 10)));
            series.put("ma20", Arrays.asList(IndicatorService.ma(close, 20)));
            series.put("ma60", Arrays.asList(IndicatorService.ma(close, 60)));
        }

        Stock st = stockMapper.findByCode(code);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", code);
        out.put("name", st == null ? "" : st.getName());
        out.put("indicator", ind);
        out.put("dates", dates);
        out.put("kline", kline);
        out.put("series", series);
        return out;
    }
}
