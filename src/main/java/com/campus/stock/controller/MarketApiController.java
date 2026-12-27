package com.campus.stock.controller;

import com.campus.stock.common.Result;
import com.campus.stock.entity.Quote;
import com.campus.stock.mapper.StockDailyMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 首页用：最新交易日涨跌统计 + 涨跌幅榜。 */
@RestController
@RequestMapping("/api/market")
public class MarketApiController {

    @Autowired
    private StockDailyMapper dailyMapper;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        List<Quote> quotes = dailyMapper.selectLatestQuotes();

        int up = 0;
        int down = 0;
        int flat = 0;
        for (Quote q : quotes) {
            BigDecimal p = q.getPctChg();
            if (p == null || p.signum() == 0) {
                flat++;
            } else if (p.signum() > 0) {
                up++;
            } else {
                down++;
            }
        }

        List<Quote> sorted = new ArrayList<>(quotes);
        Collections.sort(sorted, new Comparator<Quote>() {
            @Override
            public int compare(Quote a, Quote b) {
                BigDecimal x = a.getPctChg();
                BigDecimal y = b.getPctChg();
                if (x == null && y == null) {
                    return 0;
                }
                if (x == null) {
                    return 1;
                }
                if (y == null) {
                    return -1;
                }
                return y.compareTo(x);
            }
        });

        List<Map<String, Object>> gainers = new ArrayList<>();
        List<Map<String, Object>> losers = new ArrayList<>();
        int top = Math.min(8, sorted.size());
        for (int i = 0; i < top; i++) {
            gainers.add(brief(sorted.get(i)));
            losers.add(brief(sorted.get(sorted.size() - 1 - i)));
        }

        String date = null;
        if (!quotes.isEmpty() && quotes.get(0).getTradeDate() != null) {
            date = quotes.get(0).getTradeDate().toString();
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("date", date);
        out.put("total", quotes.size());
        out.put("up", up);
        out.put("down", down);
        out.put("flat", flat);
        out.put("gainers", gainers);
        out.put("losers", losers);
        return Result.ok(out);
    }

    private Map<String, Object> brief(Quote q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", q.getCode());
        m.put("name", q.getName());
        m.put("close", q.getClose());
        m.put("pctChg", q.getPctChg());
        m.put("amount", q.getAmount());
        return m;
    }
}
