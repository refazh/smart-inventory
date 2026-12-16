package com.extend.smart_inventory_cold_chain.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import java.util.Collections;
import java.util.List;

import static com.extend.smart_inventory_cold_chain.util.Ui.*;

/**
 * Custom View rendering the 1-hour temperature trend chart and warning threshold line.
 */
public class Trend extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<SensorReading> readings = Collections.emptyList();
    private int warningTemp = -15;

    public Trend(Context context) {
        super(context);
        init();
    }

    public Trend(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setContentDescription("Tren suhu selama satu jam terakhir");
    }

    public void setData(List<SensorReading> readings, int warningTemp) {
        this.readings = readings == null ? Collections.emptyList() : readings;
        this.warningTemp = warningTemp;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = System.currentTimeMillis();
        float left = dp(this, 40);
        float right = getWidth() - dp(this, 15);
        float bottom = getHeight() - dp(this, 23);
        if (right <= left || bottom <= dp(this, 12)) return;

        paint.setTextSize(dp(this, 10));
        int top = Math.max(-12, warningTemp + 1);
        int low = Math.min(-21, warningTemp - 1);
        for (SensorReading s : readings) {
            if (s.isValid() && s.getTime() >= now - 3_600_000L) {
                top = Math.max(top, s.getTemp());
                low = Math.min(low, s.getTemp());
            }
        }

        for (int i = 0; i < 4; i++) {
            float y = dp(this, 12) + (bottom - dp(this, 12)) * i / 3f;
            paint.setColor(MUTED);
            canvas.drawText(Math.round(top - (top - (float) low) * i / 3f) + "°", 0, y, paint);
            canvas.drawText(time(now - (3 - i) * 1_200_000L).substring(0, 5),
                    left + (right - left) * i / 3f - dp(this, 14), getHeight() - 4, paint);
            paint.setColor(SOFT);
            paint.setStrokeWidth(dp(this, 1));
            canvas.drawLine(left, y, right, y, paint);
        }

        float scale = (bottom - dp(this, 12)) / (top - (float) low);
        float thresholdY = bottom - (warningTemp - (float) low) * scale;
        paint.setColor(0xffd58aa4);
        paint.setStrokeWidth(dp(this, 1));
        for (float x = left; x < right; x += dp(this, 7)) {
            canvas.drawLine(x, thresholdY, Math.min(x + dp(this, 4), right), thresholdY, paint);
        }

        float px = 0, py = 0;
        long prev = 0;
        for (SensorReading s : readings) {
            if (s.getTime() < now - 3_600_000L) break;
            if (!s.isValid()) {
                prev = 0;
                continue;
            }
            float x = right - (right - left) * (now - s.getTime()) / 3_600_000f;
            float y = bottom - (s.getTemp() - (float) low) * scale;
            if (prev > 0 && prev - s.getTime() <= 60_000L) {
                Path path = new Path();
                path.moveTo(px, bottom);
                path.lineTo(px, py);
                path.lineTo(x, y);
                path.lineTo(x, bottom);
                path.close();
                paint.setColor(SOFT);
                canvas.drawPath(path, paint);
                paint.setColor(RED);
                paint.setStrokeWidth(dp(this, 2));
                canvas.drawLine(px, py, x, y, paint);
            } else {
                paint.setColor(RED);
                canvas.drawCircle(x, y, dp(this, 3), paint);
            }
            px = x;
            py = y;
            prev = s.getTime();
        }
    }
}
