package com.campus.stock;

import com.campus.stock.service.StockKlineFetcher;
import java.util.List;

/**
 * 抓取器冒烟测试：连真实接口跑一遍（需要外网）。
 * 输出：沪深300 名单条数 + 600519 / 000001 最近几根日线。
 *
 *   java -cp out com.campus.stock.FetchSmokeTest
 */
public final class FetchSmokeTest {

    public static void main(String[] args) throws Exception {
        long t0 = System.currentTimeMillis();
        try {
            List<StockKlineFetcher.StockBrief> hs = StockKlineFetcher.fetchHs300();
            System.out.println("沪深300 名单: " + hs.size() + " 只（期望 300）");
            for (int i = 0; i < Math.min(3, hs.size()); i++) {
                System.out.println("  " + hs.get(i).code + "  " + hs.get(i).name);
            }
        } catch (Exception e) {
            // clist 接口会限流（实测会回 502），名单只需要拉一次，拿到就写进 seed sql，别每次启动都拉
            System.out.println("沪深300 名单拉取失败（可为限流 502，稍后再试）: " + e.getMessage());
        }

        Thread.sleep(300);

        List<StockKlineFetcher.Kline> a = StockKlineFetcher.fetchDaily(StockKlineFetcher.marketOf("600519"), "600519", 5);
        System.out.println("600519 抓取条数: " + a.size());
        for (StockKlineFetcher.Kline k : a) {
            System.out.println("  " + k.tradeDate + " O=" + k.open + " H=" + k.high
                    + " L=" + k.low + " C=" + k.close + " V=" + k.volume
                    + " AMT=" + k.amount + " PCT=" + k.pctChg);
        }

        Thread.sleep(300);

        List<StockKlineFetcher.Kline> b = StockKlineFetcher.fetchDaily(StockKlineFetcher.marketOf("000001"), "000001", 3);
        System.out.println("000001 抓取条数: " + b.size());
        for (StockKlineFetcher.Kline k : b) {
            System.out.println("  " + k.tradeDate + " C=" + k.close + " PCT=" + k.pctChg);
        }

        System.out.println("耗时 " + (System.currentTimeMillis() - t0) + " ms");
    }
}
