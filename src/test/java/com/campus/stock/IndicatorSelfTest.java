package com.campus.stock;

import com.campus.stock.service.IndicatorService;

/**
 * 指标自测（不依赖 JUnit，直接 main 跑）。
 * 每个断言都是能手算核对的值 —— 答辩前把这几个数背下来，老师现场问「你怎么证明 RSI 算对了」，你就现场算给他看。
 *
 *   javac --release 8 -encoding UTF-8 -d out $(源文件)
 *   java -cp out com.campus.stock.IndicatorSelfTest
 */
public final class IndicatorSelfTest {

    private static int pass = 0;
    private static int fail = 0;

    public static void main(String[] args) {
        testMa();
        testEma();
        testMacd();
        testRsi();
        testBoll();
        System.out.println("---- " + pass + " passed, " + fail + " failed ----");
        if (fail > 0) {
            System.exit(1);
        }
    }

    // MA: x={1,2,3,4,5}, n=3 → [null, null, 2, 3, 4]
    private static void testMa() {
        Double[] r = IndicatorService.ma(new double[]{1, 2, 3, 4, 5}, 3);
        check("MA 前两位为 null", r[0] == null && r[1] == null);
        near("MA[2] = 2", r[2], 2.0);
        near("MA[3] = 3", r[3], 3.0);
        near("MA[4] = 4", r[4], 4.0);
    }

    // EMA: x={1,2,3}, n=3, a=0.5 → 1, 1.5, 2.25
    private static void testEma() {
        Double[] r = IndicatorService.ema(new double[]{1, 2, 3}, 3);
        near("EMA[0] = 1", r[0], 1.0);
        near("EMA[1] = 1.5", r[1], 1.5);
        near("EMA[2] = 2.25", r[2], 2.25);
    }

    private static void testMacd() {
        // 常数序列 → DIF/DEA/柱 全是 0
        double[] flat = new double[60];
        for (int i = 0; i < flat.length; i++) {
            flat[i] = 100.0;
        }
        IndicatorService.Macd m = IndicatorService.macd(flat);
        near("MACD 常数序列 DIF=0", m.dif[40], 0.0);
        near("MACD 常数序列 柱=0", m.hist[40], 0.0);
        check("MACD 前 25 位 DIF 为 null", m.dif[24] == null && m.dif[25] != null);
        check("MACD 前 33 位 DEA 为 null", m.dea[32] == null && m.dea[33] != null);

        // 单调上涨 → DIF > 0（快线在慢线之上）
        double[] up = new double[60];
        for (int i = 0; i < up.length; i++) {
            up[i] = 100 + i;
        }
        IndicatorService.Macd m2 = IndicatorService.macd(up);
        check("MACD 上涨序列 DIF > 0", m2.dif[40] > 0);
    }

    private static void testRsi() {
        // 交替 10,11,10,11,...（15 个点 → 14 次变化，7 涨 7 跌各 1）
        // → avgGain=1, avgLoss=1 → RS=1 → RSI=50
        double[] alt = new double[15];
        for (int i = 0; i < 15; i++) {
            alt[i] = (i % 2 == 0) ? 10 : 11;
        }
        Double[] r = IndicatorService.rsi(alt, 14);
        check("RSI 前 14 位为 null", r[13] == null);
        near("RSI 交替序列 = 50", r[14], 50.0);

        // 单边上涨 → 100（avgLoss=0）
        double[] up = new double[20];
        for (int i = 0; i < 20; i++) {
            up[i] = i + 1;
        }
        near("RSI 单边上涨 = 100", IndicatorService.rsi(up, 14)[14], 100.0);

        // 单边下跌 → 0（avgGain=0）
        double[] down = new double[20];
        for (int i = 0; i < 20; i++) {
            down[i] = 20 - i;
        }
        near("RSI 单边下跌 = 0", IndicatorService.rsi(down, 14)[14], 0.0);
    }

    // BOLL: x={1,2,3,4,5}, n=5, k=2 → 均值 3，总体标准差 sqrt(2)，上轨 3+2√2，下轨 3-2√2
    private static void testBoll() {
        IndicatorService.Boll b = IndicatorService.boll(new double[]{1, 2, 3, 4, 5}, 5, 2);
        check("BOLL 前 4 位为 null", b.mid[3] == null);
        near("BOLL 中轨 = 3", b.mid[4], 3.0);
        near("BOLL 上轨 = 3+2√2", b.upper[4], 3.0 + 2 * Math.sqrt(2));
        near("BOLL 下轨 = 3-2√2", b.lower[4], 3.0 - 2 * Math.sqrt(2));
    }

    // ----------------------------------------------------------

    private static void check(String name, boolean ok) {
        if (ok) {
            pass++;
            System.out.println("  PASS  " + name);
        } else {
            fail++;
            System.out.println("  FAIL  " + name);
        }
    }

    private static void near(String name, double actual, double expect) {
        boolean ok = Math.abs(actual - expect) < 1e-6;
        if (ok) {
            pass++;
            System.out.println("  PASS  " + name + "  (=" + actual + ")");
        } else {
            fail++;
            System.out.println("  FAIL  " + name + "  expect=" + expect + " actual=" + actual);
        }
    }
}
