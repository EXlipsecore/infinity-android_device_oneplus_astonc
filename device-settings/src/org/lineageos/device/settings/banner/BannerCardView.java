package org.lineageos.device.settings.banner;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.lineageos.device.settings.R;

public class BannerCardView extends FrameLayout {
    private static final float ART_ASPECT = 662f / 1080f;
    private static final float PANEL_START = 0.30f;
    private static final float PANEL_TOP = 0.15f;

    private final float mCardR;
    private final float mPlateR;
    private final float mBlurR;
    private final int mMargin;

    public BannerCardView(Context c, AttributeSet a) {
        super(c, a);
        mCardR = dp(20f);
        mPlateR = dp(12f);
        mMargin = Math.round(dp(12f));
        mBlurR = dp(16f);
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), mCardR);
            }
        });
    }

    private float dp(float v) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        View p = findViewById(R.id.banner_plate);
        if (p != null) {
            p.setClipToOutline(true);
            p.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), mPlateR);
                }
            });
        }
        ImageView b = findViewById(R.id.banner_plate_blur);
        if (b != null) {
            b.setRenderEffect(RenderEffect.createBlurEffect(mBlurR, mBlurR, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws);
        int h = Math.round(w * ART_ASPECT);
        View art = findViewById(R.id.banner_art);
        if (art != null) {
            art.measure(
                    MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }
        View p = findViewById(R.id.banner_plate);
        if (p != null) {
            int pl = Math.round(w * PANEL_START);
            int pt = Math.round(h * PANEL_TOP);
            int pw = Math.max(0, w - pl - mMargin);
            int ph = Math.max(0, h - pt - mMargin);
            View b = p.findViewById(R.id.banner_plate_blur);
            if (b != null) {
                LayoutParams lp = (LayoutParams) b.getLayoutParams();
                lp.width = w;
                lp.height = h;
                lp.leftMargin = -pl;
                lp.topMargin = -pt;
                b.setLayoutParams(lp);
            }
            p.measure(
                    MeasureSpec.makeMeasureSpec(pw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ph, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean ch, int l, int t, int r, int b) {
        int w = r - l;
        int h = b - t;
        View art = findViewById(R.id.banner_art);
        if (art != null) {
            art.layout(0, 0, w, h);
        }
        View p = findViewById(R.id.banner_plate);
        if (p != null) {
            p.layout(
                    Math.round(w * PANEL_START),
                    Math.round(h * PANEL_TOP),
                    Math.max(0, w - mMargin),
                    Math.max(0, h - mMargin));
        }
    }
}
