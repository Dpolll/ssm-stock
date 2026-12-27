package com.campus.stock.runner;

import com.campus.stock.entity.FetchTask;
import com.campus.stock.service.MarketDataService;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * 命令行全量抓取（不用起 Tomcat）：
 *   mvn -q compile exec:java -Dexec.mainClass=com.campus.stock.runner.FetchAllRunner
 * ① 刷新沪深300 名单（clist 限流 502 时忽略，用 stock 表里已有名单）
 * ② 全量抓 500 根日线入库（300 只 × 500 ≈ 15 万行，约 2~4 分钟）
 */
public class FetchAllRunner {

    public static void main(String[] args) {
        ClassPathXmlApplicationContext ctx =
                new ClassPathXmlApplicationContext("spring-mybatis.xml");
        try {
            MarketDataService svc = ctx.getBean(MarketDataService.class);

            try {
                int n = svc.refreshUniverse();
                System.out.println("[universe] 沪深300 刷新成功：" + n + " 只");
            } catch (Exception e) {
                System.out.println("[universe] 刷新失败（可忽略，用库里已有名单）：" + e.getMessage());
            }

            long t0 = System.currentTimeMillis();
            FetchTask t = svc.fetchAllSync();
            System.out.println("[fetch] total=" + t.getTotal()
                    + " ok=" + t.getOk()
                    + " failed=" + t.getFailed()
                    + " status=" + t.getStatus()
                    + " 耗时=" + (System.currentTimeMillis() - t0) + "ms");
        } finally {
            ctx.close();
        }
    }
}
