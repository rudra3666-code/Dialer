package com.rudra.dialer;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.PathParser;

class CallUi {
    static final int GLASS = 0x22FFFFFF;
    static final int GREY = 0xFF94A3B8;
    static final int RED = 0xFFF43F3F;
    static final int GREEN = 0xFF10B981;

    static final String PHONE = "M6.6,10.8c1.4,2.8 3.8,5.1 6.6,6.6l2.2,-2.2c0.3,-0.3 0.7,-0.4 1,-0.2 1.1,0.4 2.3,0.6 3.6,0.6 0.6,0 1,0.4 1,1V20c0,0.6 -0.4,1 -1,1C10.6,21 3,13.4 3,4c0,-0.6 0.4,-1 1,-1h3.5c0.6,0 1,0.4 1,1 0,1.3 0.2,2.5 0.6,3.6 0.1,0.3 0,0.7 -0.2,1z";
    static final String END = "M12,9c-1.6,0 -3.1,0.25 -4.6,0.7v3.1c0,0.4 -0.2,0.7 -0.6,0.9 -1,0.5 -1.9,1.1 -2.7,1.9 -0.4,0.4 -1,0.4 -1.4,0L0.3,13.1c-0.4,-0.4 -0.4,-1 0,-1.4C3.3,8.8 7.5,7 12,7s8.7,1.8 11.7,4.7c0.4,0.4 0.4,1 0,1.4l-2.5,2.5c-0.4,0.4 -1,0.4 -1.4,0 -0.8,-0.7 -1.7,-1.4 -2.7,-1.9 -0.3,-0.2 -0.6,-0.5 -0.6,-0.9V9.7C15.1,9.25 13.6,9 12,9z";
    static final String MIC = "M12,15a3,3 0,0 0,3 -3V6a3,3 0,0 0,-6 0v6a3,3 0,0 0,3 3zM17.3,12c0,3 -2.5,5.1 -5.3,5.1S6.7,15 6.7,12H5c0,3.4 2.7,6.2 6,6.7V22h2v-3.3c3.3,-0.5 6,-3.3 6,-6.7z";
    static final String DOTS = "M3,4a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M10,4a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M17,4a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M3,11a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M10,11a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M17,11a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M3,18a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M10,18a2,2 0,1 0,4 0a2,2 0,1 0,-4 0M17,18a2,2 0,1 0,4 0a2,2 0,1 0,-4 0";
    static final String SPEAKER = "M3,9v6h4l5,5V4L7,9zM14,7.9v8.2c1.5,-0.7 2.5,-2.3 2.5,-4.1s-1,-3.4 -2.5,-4.1zM14,3.2v2.1c2.9,0.9 5,3.5 5,6.7s-2.1,5.8 -5,6.7v2.1c4,-0.9 7,-4.5 7,-8.8s-3,-7.9 -7,-8.8z";
    static final String PAUSE = "M6,5h4v14H6zM14,5h4v14h-4z";
    static final String BT = "M17.7,7.7L12,2h-1v7.6L6.4,5 5,6.4 10.6,12 5,17.6 6.4,19l4.6,-4.6V22h1l5.7,-5.7 -4.3,-4.3zM13,5.8l1.9,1.9L13,9.6zM14.9,16.3L13,18.2v-3.8z";
    static final String ADD = "M15,12a4,4 0,1 0,0 -8a4,4 0,1 0,0 8zM6,10V7H4v3H1v2h3v3h2v-3h3v-2zM15,14c-2.7,0 -8,1.3 -8,4v2h16v-2c0,-2.7 -5.3,-4 -8,-4z";
    static final String CLOCK = "M12,4a9,9 0,1 0,0.1 0zM11,8h2v6H8v-2h3z";
    static final String MESSAGE = "M3,4h18v13H8l-5,4zM7,8v2h10V8zM7,12v2h7v-2z";

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static Drawable icon(String data, final int color) {
        final Path path = PathParser.createPathFromPathData(data);
        path.setFillType(Path.FillType.EVEN_ODD);
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas canvas) {
                paint.setColor(color);
                canvas.save();
                canvas.translate(getBounds().left, getBounds().top);
                canvas.scale(getBounds().width() / 24f, getBounds().height() / 24f);
                canvas.drawPath(path, paint);
                canvas.restore();
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(ColorFilter filter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    static ImageView circle(Context c, String data, int bg, int pad) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(icon(data, Color.WHITE));
        v.setBackground(oval(bg));
        v.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad));
        return v;
    }

    static TextView text(Context c, String s, int size, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    static TextView avatar(Context c, String name) {
        String initials = "";
        for (String word : name.trim().split(" +")) {
            if (initials.length() < 2 && word.length() > 0 && Character.isLetter(word.charAt(0))) {
                initials += Character.toUpperCase(word.charAt(0));
            }
        }
        TextView t = text(c, initials.length() > 0 ? initials : "#", 40, Color.WHITE);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF3B8FD0, 0xFF3BA59B});
        g.setShape(GradientDrawable.OVAL);
        t.setBackground(g);
        return t;
    }

    static LinearLayout screen(Activity a) {
        a.getWindow().setStatusBarColor(0xFF0F1626);
        a.getWindow().setNavigationBarColor(0xFF0F1626);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0F1626, 0xFF1B2838, 0xFF0F1626}));
        root.setPadding(dp(a, 16), dp(a, 24), dp(a, 16), dp(a, 32));
        return root;
    }
}
