package com.hamza.gymapp.ui.chart;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.color.MaterialColors;
import com.hamza.gymapp.R;
import com.hamza.gymapp.logic.chart.AxisScale;

/**
 * Tek serili çizgi grafik (Canvas ile çizilir, harici kütüphane yok). Değer dizisindeki boş (null)
 * noktalar çizilmez; kayıtlı iki komşu nokta düz çizgiyle, arada boş nokta varsa ince soluk bir
 * çizgiyle bağlanır. Son değer noktanın üstüne yazılır. Grafiğe dokunup parmak kaydırılınca en
 * yakın noktanın etiketi ve değeri gösterilir.
 */
public class LineChartView extends View {

    /** Değeri metne çevirir (eksende birimsiz, ipucunda birimli kullanılır) */
    public interface Formatter {
        String format(double value);
    }

    private static final int TARGET_TICKS = 5;
    /** X ekseninde her kaçıncı etiket yazılır (sondan sayılır, son nokta hep yazılır) */
    private static final int LABEL_EVERY = 3;

    private Double[] values = new Double[0];
    private String[] labels = new String[0];
    private String[] tooltipLabels = new String[0];
    private Formatter axisFormatter = String::valueOf;
    private Formatter valueFormatter = String::valueOf;
    private AxisScale scale;
    private int selected = -1;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint();
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private final float markerRadius;
    private final float ringWidth;
    private final float gap;
    private final int touchSlop;

    private float plotLeft;
    private float plotTop;
    private float plotRight;
    private float plotBottom;
    private float downX;
    private float downY;
    private boolean dragging;

    public LineChartView(Context context) {
        this(context, null);
    }

    public LineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        markerRadius = dp(4);
        ringWidth = dp(2);
        gap = dp(8);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        int lineColor = ContextCompat.getColor(context, R.color.chart_line);
        int gridColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant);
        int mutedText = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant);
        int text = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        int surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface);
        int tooltip = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHighest);

        linePaint.setColor(lineColor);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        gapPaint.set(linePaint);
        gapPaint.setStrokeWidth(dp(1));
        gapPaint.setAlpha(110);

        gridPaint.setColor(gridColor);
        gridPaint.setStrokeWidth(1); // ekran pikseli: ince ve geri planda

        axisTextPaint.setColor(mutedText);
        axisTextPaint.setTextSize(sp(12));

        valueTextPaint.setColor(text);
        valueTextPaint.setTextSize(sp(13));
        valueTextPaint.setFakeBoldText(true);

        markerPaint.setColor(lineColor);
        ringPaint.setColor(surface);
        tooltipPaint.setColor(tooltip);
    }

    /**
     * @param values    nokta değerleri, kayıt olmayan yer null
     * @param labels    her noktanın kısa etiketi (x ekseni)
     * @param tooltipLabels her noktanın ipucundaki etiketi
     * @param axis      eksen değerinin metni
     * @param value     nokta değerinin metni (birimli)
     * @param minStep   eksen adımının alt sınırı (tam sayı değerlerde 1)
     */
    public void setData(@NonNull Double[] values, @NonNull String[] labels, @NonNull String[] tooltipLabels,
                        @NonNull Formatter axis, @NonNull Formatter value, double minStep) {
        this.values = values;
        this.labels = labels;
        this.tooltipLabels = tooltipLabels;
        this.axisFormatter = axis;
        this.valueFormatter = value;
        this.selected = -1;
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (Double v : values) {
            if (v == null) continue;
            low = Math.min(low, v);
            high = Math.max(high, v);
        }
        scale = low <= high ? AxisScale.of(low, high, TARGET_TICKS, minStep) : null;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (scale == null || values.length < 2) return;
        layoutPlot();
        drawGrid(canvas);
        drawXLabels(canvas);
        drawLine(canvas);
        drawMarkers(canvas);
        if (selected >= 0) drawSelection(canvas);
        else drawLastValue(canvas);
    }

    /** Çizim alanı: solda eksen yazıları, üstte ipucu/son değer, altta tarih için yer */
    private void layoutPlot() {
        float widest = 0;
        for (int i = 0; i < scale.tickCount(); i++) {
            widest = Math.max(widest, axisTextPaint.measureText(axisFormatter.format(scale.tick(i))));
        }
        float lineHeight = axisTextPaint.getFontSpacing();
        plotLeft = getPaddingLeft() + widest + gap;
        plotRight = getWidth() - getPaddingRight() - gap;
        plotTop = getPaddingTop() + valueTextPaint.getFontSpacing() + gap * 1.5f;
        plotBottom = getHeight() - getPaddingBottom() - lineHeight - gap / 2;
    }

    private void drawGrid(Canvas canvas) {
        Paint.FontMetrics fm = axisTextPaint.getFontMetrics();
        float centerOffset = -(fm.ascent + fm.descent) / 2;
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i < scale.tickCount(); i++) {
            float y = yOf(scale.tick(i));
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint);
            canvas.drawText(axisFormatter.format(scale.tick(i)), plotLeft - gap, y + centerOffset, axisTextPaint);
        }
    }

    private void drawXLabels(Canvas canvas) {
        float baseline = getHeight() - getPaddingBottom() - axisTextPaint.getFontMetrics().descent;
        axisTextPaint.setTextAlign(Paint.Align.LEFT);
        int last = values.length - 1;
        for (int i = last; i >= 0; i -= LABEL_EVERY) {
            String label = labels[i];
            float width = axisTextPaint.measureText(label);
            float x = clamp(xOf(i) - width / 2, getPaddingLeft(), getWidth() - getPaddingRight() - width);
            canvas.drawText(label, x, baseline, axisTextPaint);
        }
    }

    private void drawLine(Canvas canvas) {
        path.reset();
        int previous = -1;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == null) continue;
            if (previous == i - 1 && previous >= 0) {
                path.lineTo(xOf(i), yOf(values[i]));
            } else {
                if (previous >= 0) {
                    // Arada kayıtsız hafta var: soluk ince bağlantı (ara değer çizilmez)
                    canvas.drawLine(xOf(previous), yOf(values[previous]), xOf(i), yOf(values[i]), gapPaint);
                }
                path.moveTo(xOf(i), yOf(values[i]));
            }
            previous = i;
        }
        canvas.drawPath(path, linePaint);
    }

    /** Her kayıtlı nokta; zemin renkli halka noktayı çizgiden ayırır */
    private void drawMarkers(Canvas canvas) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == null) continue;
            float r = i == selected ? markerRadius * 1.5f : markerRadius;
            canvas.drawCircle(xOf(i), yOf(values[i]), r + ringWidth, ringPaint);
            canvas.drawCircle(xOf(i), yOf(values[i]), r, markerPaint);
        }
    }

    /** Son kayıtlı değer noktanın üstünde */
    private void drawLastValue(Canvas canvas) {
        int last = lastIndex();
        if (last < 0) return;
        String text = valueFormatter.format(values[last]);
        float width = valueTextPaint.measureText(text);
        float x = clamp(xOf(last) - width / 2, getPaddingLeft(), getWidth() - getPaddingRight() - width);
        float y = yOf(values[last]) - markerRadius - ringWidth - gap / 2;
        canvas.drawText(text, x, y, valueTextPaint);
    }

    /** Seçilen nokta: dikey çizgi + üstte "etiket: değer" kutusu */
    private void drawSelection(Canvas canvas) {
        float x = xOf(selected);
        canvas.drawLine(x, plotTop, x, plotBottom, gridPaint);
        String text = tooltipLabels[selected] + ": " + valueFormatter.format(values[selected]);
        float padding = gap * 0.75f;
        float width = valueTextPaint.measureText(text) + padding * 2;
        float height = valueTextPaint.getFontSpacing() + padding;
        float left = clamp(x - width / 2, getPaddingLeft(), getWidth() - getPaddingRight() - width);
        rect.set(left, getPaddingTop(), left + width, getPaddingTop() + height);
        canvas.drawRoundRect(rect, dp(8), dp(8), tooltipPaint);
        Paint.FontMetrics fm = valueTextPaint.getFontMetrics();
        canvas.drawText(text, left + padding, rect.centerY() - (fm.ascent + fm.descent) / 2, valueTextPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (scale == null || values.length < 2) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                // Yatay kaydırma grafiğe: nokta seçilir, sayfa kaymaz. Dikey kaydırma sayfaya
                // bırakılır (kaydırırken ipucu açılmaz).
                float dx = Math.abs(event.getX() - downX);
                float dy = Math.abs(event.getY() - downY);
                if (!dragging && dx > touchSlop && dx > dy) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) select(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging) {
                    select(event.getX());
                    performClick();
                }
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Dokunulan yere en yakın kayıtlı nokta */
    private void select(float touchX) {
        int best = -1;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == null) continue;
            float distance = Math.abs(xOf(i) - touchX);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        if (best != selected) {
            selected = best;
            invalidate();
        }
    }

    private int lastIndex() {
        for (int i = values.length - 1; i >= 0; i--) {
            if (values[i] != null) return i;
        }
        return -1;
    }

    private float xOf(int index) {
        return plotLeft + index * (plotRight - plotLeft) / (values.length - 1);
    }

    private float yOf(double value) {
        return (float) (plotBottom - scale.fraction(value) * (plotBottom - plotTop));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private float dp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
