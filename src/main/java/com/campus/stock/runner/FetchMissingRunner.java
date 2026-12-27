package com.campus.stock.runner;

import com.campus.stock.entity.Stock;
import com.campus.stock.entity.StockDaily;
import com.campus.stock.mapper.StockDailyMapper;
import com.campus.stock.mapper.StockMapper;
import com.campus.stock.service.StockKlineFetcher;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 补抓：只抓 stock 表里「stock_daily 还没有数据」的代码。
 * 用于首轮抓取被限流（腾讯 501 / 东财 502）漏掉的那几十只。
 *
 *   mvn -q compile exec:java -Dexec.mainClass=com.campus.stock.runner.FetchMissingRunner
 */
public class FetchMissingRunner {

    public static void main(String[] args) throws Exception {
        ClassPathXmlApplicationContext ctx =
                new ClassPathXmlApplicationContext("spring-mybatis.xml");
        try {
            StockMapper stockMapper = ctx.getBean(StockMapper.class);
            StockDailyMapper dailyMapper = ctx.getBean(StockDailyMapper.class);

            List<Stock> missing = new ArrayList<>();
            for (Stock s : stockMapper.listAll()) {
                if (dailyMapper.selectByCode(s.getCode(), 1).isEmpty()) {
                    missing.add(s);
                }
            }
            System.out.println("[missing] " + missing.size() + " 只待补抓");

            int ok = 0;
            int fail = 0;
            for (Stock s : missing) {
                try {
                    List<StockKlineFetcher.Kline> bars =
                            StockKlineFetcher.fetchDaily(s.getMarket(), s.getCode(), 500);
                    if (bars.isEmpty()) {
                        throw new IllegalStateException("空数据");
                    }
                    List<StockDaily> rows = new ArrayList<>(bars.size());
                    for (StockKlineFetcher.Kline k : bars) {
                        StockDaily d = new StockDaily();
                        d.setCode(s.getCode());
                        d.setTradeDate(LocalDate.parse(k.tradeDate));
                        d.setOpen(BigDecimal.valueOf(k.open));
                        d.setHigh(BigDecimal.valueOf(k.high));
                        d.setLow(BigDecimal.valueOf(k.low));
                        d.setClose(BigDecimal.valueOf(k.close));
                        d.setVolume(k.volume);
                        d.setAmount(BigDecimal.valueOf(k.amount));
                        d.setPctChg(BigDecimal.valueOf(k.pctChg));
                        rows.add(d);
                    }
                    dailyMapper.batchUpsert(rows);
                    ok++;
                    System.out.println("  OK   " + s.getCode() + " " + s.getName() + " rows=" + rows.size());
                } catch (Exception e) {
                    fail++;
                    System.out.println("  FAIL " + s.getCode() + " " + e.getMessage());
                }
                Thread.sleep(1200);   // 比首轮更慢，避免再次被限流
            }
            System.out.println("[missing] done ok=" + ok + " fail=" + fail);
        } finally {
            ctx.close();
        }
    }
}
