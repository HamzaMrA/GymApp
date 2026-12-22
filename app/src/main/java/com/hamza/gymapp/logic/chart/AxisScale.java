package com.hamza.gymapp.logic.chart;

/**
 * Grafiğin dikey ekseni: veri aralığını kapsayan "yuvarlak" çizgi değerleri (95, 100, 105 gibi).
 * Adım 1, 2, 2,5 veya 5'in 10'un kuvvetiyle çarpımıdır; en küçük adım verilebilir (tekrar için 1).
 */
public final class AxisScale {

    public final double min;
    public final double max;
    public final double step;

    private AxisScale(double min, double max, double step) {
        this.min = min;
        this.max = max;
        this.step = step;
    }

    /**
     * @param low        verideki en küçük değer
     * @param high       verideki en büyük değer
     * @param targetTicks istenen çizgi sayısı (yaklaşık)
     * @param minStep    en küçük adım (0: sınır yok)
     */
    public static AxisScale of(double low, double high, int targetTicks, double minStep) {
        double range = high - low;
        if (range <= 1e-9) {
            // Tek değer: çizgi ortada kalsın diye değerin çevresinde bir aralık açılır
            double half = Math.max(Math.abs(high) * 0.05, Math.max(minStep, 1));
            low -= half;
            high += half;
            range = high - low;
        }
        double step = Math.max(niceStep(range / Math.max(1, targetTicks - 1)), minStep);
        double min = Math.floor(low / step) * step;
        double max = Math.ceil(high / step) * step;
        return new AxisScale(min, max, step);
    }

    /** Eksendeki çizgi sayısı (min ve max dahil) */
    public int tickCount() {
        return (int) Math.round((max - min) / step) + 1;
    }

    public double tick(int index) {
        return min + index * step;
    }

    /** Değerin eksendeki yeri: min → 0, max → 1 */
    public double fraction(double value) {
        return (value - min) / (max - min);
    }

    /** Ham adımdan büyük veya eşit ilk yuvarlak adım */
    static double niceStep(double raw) {
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double[] multiples = {1, 2, 2.5, 5, 10};
        for (double m : multiples) {
            if (m * magnitude >= raw - 1e-9) return m * magnitude;
        }
        return 10 * magnitude;
    }
}
