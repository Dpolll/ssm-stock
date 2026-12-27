package com.campus.stock.service;

import com.campus.stock.entity.FetchTask;
import com.campus.stock.entity.Stock;
import com.campus.stock.entity.StockDaily;
import com.campus.stock.mapper.FetchTaskMapper;
import com.campus.stock.mapper.StockDailyMapper;
import com.campus.stock.mapper.StockMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 行情抓取 + 落库。
 *  - 定时：每天 17:30 全量重抓（cron 在 spring-mybatis.xml 的 task:annotation-driven 下生效）
 *  - 手动：管理员后台「立即抓取」按钮走 tryStartAsync()，与定时共用 doFetch()
 *  - 全量重抓而非增量：前复权价会随除权变化
 */
@Service
public class MarketDataService {

    private static final Logger log = LoggerFactory.getLogger(MarketDataService.class);

    /** 每只股票取最近多少根日线（500 ≈ 2 年）。 */
    public static final int LIMIT = 500;

    /** 同一时刻只允许一个抓取任务。 */
    private final AtomicBoolean running = new AtomicBoolean(false);

    @Autowired
    private StockMapper stockMapper;
    @Autowired
    private StockDailyMapper stockDailyMapper;
    @Autowired
    private FetchTaskMapper fetchTaskMapper;

    /** 每天 17:30 全量重抓。 */
    @Scheduled(cron = "0 30 17 * * ?")
    public void scheduledFetch() {
        if (!running.compareAndSet(false, true)) {
            log.warn("定时抓取跳过：已有抓取任务在跑");
            return;
        }
        try {
            doFetch();
        } catch (Throwable e) {
            log.error("定时抓取异常", e);
        } finally {
            running.set(false);
        }
    }

    /** 后台按钮：异步启动，立即返回是否成功抢到锁。 */
    public boolean tryStartAsync() {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        Thread t = new Thread(() -> {
            try {
                doFetch();
            } catch (Throwable e) {
                log.error("抓取线程异常", e);
            } finally {
                running.set(false);
            }
        }, "fetch-worker");
        t.setDaemon(true);
        t.start();
        return true;
    }

    /** 同步跑一次（命令行 runner 用）。 */
    public FetchTask fetchAllSync() {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("已有抓取任务在运行");
        }
        try {
            return doFetch();
        } finally {
            running.set(false);
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    /** 从东财名单接口刷新沪深300 成分股（clist 会限流 502，失败就抛 IOException）。 */
    public int refreshUniverse() throws IOException {
        List<StockKlineFetcher.StockBrief> briefs = StockKlineFetcher.fetchHs300();
        int n = 0;
        for (StockKlineFetcher.StockBrief b : briefs) {
            Stock s = new Stock();
            s.setCode(b.code);
            s.setName(b.name);
            s.setMarket(StockKlineFetcher.marketOf(b.code));
            s.setHs300(1);
            stockMapper.upsert(s);
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------

    private FetchTask doFetch() {
        List<Stock> stocks = stockMapper.listAll();

        FetchTask task = new FetchTask();
        task.setStartedAt(new Date());
        fetchTaskMapper.insert(task);
        fetchTaskMapper.start(task.getId(), stocks.size());

        long t0 = System.currentTimeMillis();
        int ok = 0;
        int failed = 0;
        StringBuilder msg = new StringBuilder();

        for (Stock s : stocks) {
            try {
                List<StockKlineFetcher.Kline> bars =
                        StockKlineFetcher.fetchDaily(s.getMarket(), s.getCode(), LIMIT);
                if (bars.isEmpty()) {
                    throw new IOException("返回空数据（可能停牌或代码失效）");
                }
                List<StockDaily> rows = new ArrayList<>(bars.size());
                for (StockKlineFetcher.Kline k : bars) {
                    rows.add(toRow(s.getCode(), k));
                }
                stockDailyMapper.batchUpsert(rows);
                ok++;
            } catch (Exception e) {
                failed++;
                if (msg.length() < 600) {
                    msg.append(s.getCode()).append(':').append(e.getMessage()).append("; ");
                }
                log.warn("抓取失败 {} {}: {}", s.getCode(), s.getName(), e.getMessage());
            }
            sleep(200);   // 限速：300 只 × 200ms ≈ 1 分钟
        }

        String status = (ok == 0 && failed > 0) ? "FAILED" : "DONE";
        fetchTaskMapper.finish(task.getId(), ok, failed, status,
                msg.length() > 1000 ? msg.substring(0, 1000) : msg.toString());

        task.setFinishedAt(new Date());
        task.setTotal(stocks.size());
        task.setOk(ok);
        task.setFailed(failed);
        task.setStatus(status);
        task.setMessage(msg.toString());

        log.info("抓取完成：total={} ok={} failed={} 耗时={}ms", stocks.size(), ok, failed,
                System.currentTimeMillis() - t0);
        return task;
    }

    private StockDaily toRow(String code, StockKlineFetcher.Kline k) {
        StockDaily d = new StockDaily();
        d.setCode(code);
        d.setTradeDate(LocalDate.parse(k.tradeDate));
        d.setOpen(BigDecimal.valueOf(k.open));
        d.setHigh(BigDecimal.valueOf(k.high));
        d.setLow(BigDecimal.valueOf(k.low));
        d.setClose(BigDecimal.valueOf(k.close));
        d.setVolume(k.volume);
        d.setAmount(BigDecimal.valueOf(k.amount));
        d.setPctChg(BigDecimal.valueOf(k.pctChg));
        return d;
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
