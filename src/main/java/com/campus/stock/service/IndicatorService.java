package com.campus.stock.service;

/**
 * 指标计算（纯 JDK 实现，不依赖 Spring，不落表，调用方传入按 trade_date 升序的数组）。
 *
 * 口径（已定基线，别改）：
 *   - MA：简单移动平均，前 n-1 位为 null
 *   - EMA：通达信口径，EMA[0] = x[0]，EMA[i] = a*x[i] + (1-a)*EMA[i-1]，a = 2/(n+1)
 *   - MACD：DIF = EMA12 - EMA26；DEA = EMA(DIF, 9)；柱 = 2 * (DIF - DEA)
 *            DIF 从 i>=25 起有效（26 根 K 线），DEA/柱从 i>=33 起有效（再要 8 根）
 *   - RSI：Wilder 平滑（不是简单平均）
 *   - BOLL(20,2)：中轨 MA20，上下轨 = 中轨 ± 2 * 总体标准差（除以 n，不是 n-1）
 *   - 一律「不足 n 根返回 null」——前端遇到 null 断线，禁止用 0 顶替
 */
public final class IndicatorService {

    private IndicatorService() {
    }

    /** 简单移动平均。 */
    public static Double[] ma(double[] x, int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("n must be > 0");
        }
        Double[] out = new Double[x.length];
        double sum = 0;
        for (int i = 0; i < x.length; i++) {
            sum += x[i];
            if (i >= n) {
                sum -= x[i - n];
            }
            out[i] = (i >= n - 1) ? sum / n : null;
        }
        return out;
    }

    /** 指数移动平均（通达信口径）。 */
    public static Double[] ema(double[] x, int n) {
        Double[] out = new Double[x.length];
        if (x.length == 0) {
            return out;
        }
        double a = 2.0 / (n + 1);
        double prev = x[0];
        out[0] = prev;
        for (int i = 1; i < x.length; i++) {
            prev = a * x[i] + (1 - a) * prev;
            out[i] = prev;
        }
        return out;
    }

    public static final class Macd {
        public final Double[] dif;
        public final Double[] dea;
        public final Double[] hist;

        Macd(Double[] dif, Double[] dea, Double[] hist) {
            this.dif = dif;
            this.dea = dea;
            this.hist = hist;
        }
    }

    public static Macd macd(double[] close) {
        int n = close.length;
        Double[] e12 = ema(close, 12);
        Double[] e26 = ema(close, 26);
        double[] difRaw = new double[n];
        for (int i = 0; i < n; i++) {
            difRaw[i] = e12[i] - e26[i];
        }
        Double[] deaRaw = ema(difRaw, 9);

        Double[] dif = new Double[n];
        Double[] dea = new Double[n];
        Double[] hist = new Double[n];
        for (int i = 0; i < n; i++) {
            if (i >= 25) {
                dif[i] = difRaw[i];
            }
            if (i >= 33) {
                dea[i] = deaRaw[i];
                hist[i] = 2 * (difRaw[i] - deaRaw[i]);
            }
        }
        return new Macd(dif, dea, hist);
    }

    /** RSI（Wilder 平滑）。前 n 位为 null，第一个有效值在 index = n。 */
    public static Double[] rsi(double[] close, int n) {
        Double[] out = new Double[close.length];
        if (close.length <= n) {
            return out;
        }
        double gain = 0;
        double loss = 0;
        for (int i = 1; i <= n; i++) {
            double d = close[i] - close[i - 1];
            if (d > 0) {
                gain += d;
            } else {
                loss -= d;
            }
        }
        double avgGain = gain / n;
        double avgLoss = loss / n;
        out[n] = toRsi(avgGain, avgLoss);

        for (int i = n + 1; i < close.length; i++) {
            double d = close[i] - close[i - 1];
            double g = d > 0 ? d : 0;
            double l = d < 0 ? -d : 0;
            avgGain = (avgGain * (n - 1) + g) / n;
            avgLoss = (avgLoss * (n - 1) + l) / n;
            out[i] = toRsi(avgGain, avgLoss);
        }
        return out;
    }

    private static double toRsi(double avgGain, double avgLoss) {
        if (avgGain == 0 && avgLoss == 0) {
            return 50.0;   // 全平：没有涨也没有跌，按中性处理
        }
        if (avgLoss == 0) {
            return 100.0;  // 一路涨
        }
        if (avgGain == 0) {
            return 0.0;    // 一路跌
        }
        double rs = avgGain / avgLoss;
        return 100.0 - 100.0 / (1.0 + rs);
    }

    public static final class Boll {
        public final Double[] mid;
        public final Double[] upper;
        public final Double[] lower;

        Boll(Double[] mid, Double[] upper, Double[] lower) {
            this.mid = mid;
            this.upper = upper;
            this.lower = lower;
        }
    }

    /** BOLL(20, 2)：中轨 MA20，上下轨 ± k*总体标准差。 */
    public static Boll boll(double[] close, int n, double k) {
        Double[] mid = new Double[close.length];
        Double[] upper = new Double[close.length];
        Double[] lower = new Double[close.length];
        for (int i = n - 1; i < close.length; i++) {
            double sum = 0;
            for (int j = i - n + 1; j <= i; j++) {
                sum += close[j];
            }
            double mean = sum / n;
            double sq = 0;
            for (int j = i - n + 1; j <= i; j++) {
                double d = close[j] - mean;
                sq += d * d;
            }
            double std = Math.sqrt(sq / n);   // 总体标准差：除以 n
            mid[i] = mean;
            upper[i] = mean + k * std;
            lower[i] = mean - k * std;
        }
        return new Boll(mid, upper, lower);
    }
}
