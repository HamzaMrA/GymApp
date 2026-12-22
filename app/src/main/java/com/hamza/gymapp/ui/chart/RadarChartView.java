package com.hamza.gymapp.ui.chart;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.color.MaterialColors;
import com.hamza.gymapp.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Radar (örümcek ağı) grafik: her eksen bir kategori, merkezden uzaklık değer. Seçili dönem renkli
 * (dolgulu), kıyas dönemi gri çizgiyle; önerilen aralık soluk bir halka olarak çizilir. Altta
 * açıklama (lejant). Eksene veya adına dokununca dinleyiciye o eksenin sırası bildirilir.
 */
public class RadarChartView extends View {

    /** Eksene dokunulunca çağrılır */
    public interface OnAxisClickListener {
        void onAxisClick(int index);
    }

    /** Ölçeğin dış sınırı bu adımın katına yuvarlanır */
    private static final double SCALE_STEP = 5;
    /** Çizim alanının en fazla yüksekliği */
    private static final float MAX_CHART_HEIGHT_DP = 380;

    private String[] labels = new String[0];
    private double[] current = new double[0];
    @Nullable
    private double[] average;
    private double bandLow;
    private double bandHigh;
    private double scaleMax = 1;
    private final List<String> legendTexts = new ArrayList<>();
    private final List<Paint> legendPaints = new ArrayList<>();
    private int selected = -1;
    @Nullable
    private OnAxisClickListener listener;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedSpokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint averagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint currentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint currentFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private final float gap;
    private final float markerRadius;
    private final int touchSlop;

    private float centerX;
    private float centerY;
    private float radius;
    private float downX;
    private float downY;

    public RadarChartView(Context context) {
        this(context, null);
    }

    public RadarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        gap = dp(8);
        markerRadius = dp(3);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        int lineColor = ContextCompat.getColor(context, R.color.chart_line);
        int gridColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant);
        int mutedText = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);
        int text = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        int surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface);

        gridPaint.setColor(gridColor);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1); // ekran pikseli: ince ve geri planda

        selectedSpokePaint.setColor(mutedText);
        selectedSpokePaint.setStrokeWidth(dp(1.5f));

        // Önerilen aralık: renksiz (nötr) soluk dolgu, veri gibi okunmasın
        bandPaint.setColor(ColorUtils.setAlphaComponent(text, 22));
        bandPaint.setStyle(Paint.Style.FILL);

        averagePaint.setColor(mutedText);
        averagePaint.setStyle(Paint.Style.STROKE);
        averagePaint.setStrokeWidth(dp(2));
        averagePaint.setStrokeJoin(Paint.Join.ROUND);

        currentPaint.setColor(lineColor);
        currentPaint.setStyle(Paint.Style.STROKE);
        currentPaint.setStrokeWidth(dp(2));
        currentPaint.setStrokeJoin(Paint.Join.ROUND);

        currentFillPaint.setColor(ColorUtils.setAlphaComponent(lineColor, 38));
        currentFillPaint.setStyle(Paint.Style.FILL);

        markerPaint.setColor(lineColor);
        ringPaint.setColor(surface);

        labelPaint.setColor(mutedText);
        labelPaint.setTextSize(sp(12));
        selectedLabelPaint.set(labelPaint);
        selectedLabelPaint.setColor(text);
        selectedLabelPaint.setFakeBoldText(true);
        tickPaint.set(labelPaint);
        tickPaint.setTextSize(sp(10));
    }

    /**
     * @param labels    eksen adları
     * @param current   seçili dönemin değerleri
     * @param average   kıyas dönemi (yoksa null)
     * @param bandLow   önerilen aralığın alt sınırı
     * @param bandHigh  önerilen aralığın üst sınırı
     * @param legend    açıklama metinleri: seçili dönem, kıyas dönemi, önerilen aralık
     */
    public void setData(@NonNull String[] labels, @NonNull double[] current, @Nullable double[] average,
                        double bandLow, double bandHigh, @NonNull String[] legend) {
        this.labels = labels;
        this.current = current;
        this.average = average;
        this.bandLow = bandLow;
        this.bandHigh = bandHigh;
        double max = bandHigh;
        for (double v : current) max = Math.max(max, v);
        if (average != null) for (double v : average) max = Math.max(max, v);
        scaleMax = Math.ceil(max / SCALE_STEP) * SCALE_STEP;

        legendTexts.clear();
        legendPaints.clear();
        legendTexts.add(legend[0]);
        legendPaints.add(currentPaint);
        if (average != null) {
            legendTexts.add(legend[1]);
            legendPaints.add(averagePaint);
        }
        legendTexts.add(legend[2]);
        legendPaints.add(bandPaint);
        requestLayout();
        invalidate();
    }

    public void setSelected(int index) {
        if (selected == index) return;
        selected = index;
        invalidate();
    }

    public void setOnAxisClickListener(@Nullable OnAxisClickListener listener) {
        this.listener = listener;
    }

    /** Yükseklik genişlikten hesaplanır (yatay ekranda üst sınırlı) + açıklama satırı */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = (int) (Math.min(width * 0.85f, dp(MAX_CHART_HEIGHT_DP)) + legendHeight());
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        int n = labels.length;
        if (n < 3) return;
        layoutChart();

        // Önerilen aralık: iki çokgen arası (çift-tek dolgu kuralıyla halka)
        path.reset();
        path.setFillType(Path.FillType.EVEN_ODD);
        addPolygon(path, bandHigh);
        addPolygon(path, bandLow);
        canvas.drawPath(path, bandPaint);

        // Izgara: her 5 sette bir halka + eksen çizgileri
        for (double level = SCALE_STEP; level <= scaleMax + 1e-9; level += SCALE_STEP) {
            path.reset();
            path.setFillType(Path.FillType.WINDING);
            addPolygon(path, level);
            canvas.drawPath(path, gridPaint);
        }
        for (int i = 0; i < n; i++) {
            canvas.drawLine(centerX, centerY, xOf(i, scaleMax), yOf(i, scaleMax),
                    i == selected ? selectedSpokePaint : gridPaint);
        }
        drawTicks(canvas);

        if (average != null) {
            seriesPath(average);
            canvas.drawPath(path, averagePaint);
        }
        seriesPath(current);
        canvas.drawPath(path, currentFillPaint);
        canvas.drawPath(path, currentPaint);
        for (int i = 0; i < n; i++) {
            if (current[i] <= 0) continue;
            canvas.drawCircle(xOf(i, current[i]), yOf(i, current[i]), markerRadius + dp(2), ringPaint);
            canvas.drawCircle(xOf(i, current[i]), yOf(i, current[i]), markerRadius, markerPaint);
        }
        drawLabels(canvas);
        drawLegend(canvas);
    }

    /** Merkez ve yarıçap: eksen adları sığacak kadar boşluk bırakılır */
    private void layoutChart() {
        float widest = 0;
        for (String label : labels) widest = Math.max(widest, selectedLabelPaint.measureText(label));
        float lineHeight = labelPaint.getFontSpacing();
        float chartHeight = getHeight() - getPaddingTop() - getPaddingBottom() - legendHeight();
        float chartWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        radius = Math.min(chartWidth / 2 - widest - gap, chartHeight / 2 - lineHeight - gap);
        radius = Math.max(radius, dp(40));
        centerX = getPaddingLeft() + chartWidth / 2;
        centerY = getPaddingTop() + chartHeight / 2;
    }

    /**
     * Halka değerleri (önerilen alt ve üst sınır, ölçek daha büyükse en dış halka): üst eksenin
     * sağında, halkanın hemen içinde (dıştaki eksen adıyla çakışmasın).
     */
    private void drawTicks(Canvas canvas) {
        tickPaint.setTextAlign(Paint.Align.LEFT);
        double[] ticks = bandHigh < scaleMax ? new double[]{bandLow, bandHigh, scaleMax} : new double[]{bandLow, bandHigh};
        float below = -tickPaint.getFontMetrics().ascent + dp(2);
        for (double tick : ticks) {
            canvas.drawText(format(tick), centerX + dp(4), (float) (centerY - radius * tick / scaleMax) + below, tickPaint);
        }
    }

    private void drawLabels(Canvas canvas) {
        Paint.FontMetrics fm = labelPaint.getFontMetrics();
        for (int i = 0; i < labels.length; i++) {
            Paint paint = i == selected ? selectedLabelPaint : labelPaint;
            double angle = angleOf(i);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            float x = centerX + (radius + gap) * cos;
            float y = centerY + (radius + gap) * sin;
            if (cos > 0.3f) paint.setTextAlign(Paint.Align.LEFT);
            else if (cos < -0.3f) paint.setTextAlign(Paint.Align.RIGHT);
            else paint.setTextAlign(Paint.Align.CENTER);
            float baseline;
            if (sin < -0.3f) baseline = y - fm.descent;          // üstte: yazı çizginin üstünde
            else if (sin > 0.3f) baseline = y - fm.ascent;       // altta: yazı çizginin altında
            else baseline = y - (fm.ascent + fm.descent) / 2;    // yanda: dikey ortalı
            canvas.drawText(labels[i], x, baseline, paint);
        }
    }

    /** Açıklama: her seri için kısa çizgi (aralık için kare) + metin, ortalı tek satır */
    private void drawLegend(Canvas canvas) {
        float swatch = dp(16);
        float spacing = dp(16);
        float total = 0;
        for (String text : legendTexts) total += swatch + dp(6) + labelPaint.measureText(text) + spacing;
        total -= spacing;
        float x = Math.max(getPaddingLeft(), centerX - total / 2);
        float y = getHeight() - getPaddingBottom() - legendHeight() / 2;
        Paint.FontMetrics fm = labelPaint.getFontMetrics();
        labelPaint.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < legendTexts.size(); i++) {
            Paint paint = legendPaints.get(i);
            if (paint == bandPaint) {
                canvas.drawRect(x, y - dp(6), x + swatch, y + dp(6), bandPaint);
            } else {
                canvas.drawLine(x, y, x + swatch, y, paint);
            }
            x += swatch + dp(6);
            canvas.drawText(legendTexts.get(i), x, y - (fm.ascent + fm.descent) / 2, labelPaint);
            x += labelPaint.measureText(legendTexts.get(i)) + spacing;
        }
    }

    private float legendHeight() {
        return labelPaint.getFontSpacing() + gap * 2;
    }

    private void addPolygon(Path p, double value) {
        for (int i = 0; i < labels.length; i++) {
            if (i == 0) p.moveTo(xOf(i, value), yOf(i, value));
            else p.lineTo(xOf(i, value), yOf(i, value));
        }
        p.close();
    }

    private void seriesPath(double[] values) {
        path.reset();
        path.setFillType(Path.FillType.WINDING);
        for (int i = 0; i < values.length; i++) {
            if (i == 0) path.moveTo(xOf(i, values[i]), yOf(i, values[i]));
            else path.lineTo(xOf(i, values[i]), yOf(i, values[i]));
        }
        path.close();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (labels.length < 3) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                return true;
            case MotionEvent.ACTION_UP:
                // Kaydırma değil dokunma ise en yakın eksen seçilir
                if (Math.abs(event.getX() - downX) < touchSlop && Math.abs(event.getY() - downY) < touchSlop) {
                    int index = axisAt(event.getX(), event.getY());
                    if (index >= 0 && listener != null) listener.onAxisClick(index);
                    performClick();
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Dokunulan noktanın açısına en yakın eksen; grafiğin çok dışındaysa -1 */
    private int axisAt(float x, float y) {
        float dx = x - centerX;
        float dy = y - centerY;
        if (Math.hypot(dx, dy) > radius * 1.6f) return -1;
        double angle = Math.atan2(dy, dx) + Math.PI / 2; // üst eksen 0
        if (angle < 0) angle += Math.PI * 2;
        double step = Math.PI * 2 / labels.length;
        return (int) Math.round(angle / step) % labels.length;
    }

    /** İlk eksen tepede, saat yönünde */
    private double angleOf(int index) {
        return -Math.PI / 2 + index * Math.PI * 2 / labels.length;
    }

    private float xOf(int index, double value) {
        return (float) (centerX + radius * Math.min(value, scaleMax) / scaleMax * Math.cos(angleOf(index)));
    }

    private float yOf(int index, double value) {
        return (float) (centerY + radius * Math.min(value, scaleMax) / scaleMax * Math.sin(angleOf(index)));
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private float dp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
