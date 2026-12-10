package com.mohamed8omara.shuf;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

/** Sizes the video surface for the four aspect modes used by the player. */
public class AspectFrameLayout extends FrameLayout {
    public static final int FIT = 0;
    public static final int FILL = 1;
    public static final int STRETCH = 2;
    public static final int ORIGINAL = 3;

    private int mode = FIT;
    private int videoWidth = 0;
    private int videoHeight = 0;

    public AspectFrameLayout(Context c) { super(c); }

    public AspectFrameLayout(Context c, AttributeSet a) { super(c, a); }

    public void setMode(int m) {
        if (mode != m) {
            mode = m;
            requestLayout();
        }
    }

    public int getMode() { return mode; }

    public void setVideoSize(int w, int h) {
        if (w > 0 && h > 0 && (w != videoWidth || h != videoHeight)) {
            videoWidth = w;
            videoHeight = h;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int availW = MeasureSpec.getSize(widthSpec);
        int availH = MeasureSpec.getSize(heightSpec);
        int w = availW;
        int h = availH;
        if (mode != STRETCH && videoWidth > 0 && videoHeight > 0) {
            float videoAr = (float) videoWidth / (float) videoHeight;
            float viewAr = (float) availW / (float) availH;
            if (mode == FIT) {
                if (videoAr > viewAr) h = Math.round(availW / videoAr);
                else w = Math.round(availH * videoAr);
            } else if (mode == FILL) {
                if (videoAr > viewAr) w = Math.round(availH * videoAr);
                else h = Math.round(availW / videoAr);
            } else {
                w = videoWidth;
                h = videoHeight;
                if (w > availW || h > availH) {
                    float s = Math.min((float) availW / w, (float) availH / h);
                    w = Math.round(w * s);
                    h = Math.round(h * s);
                }
            }
        }
        super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    public void centerChild() {
        if (getChildCount() > 0) {
            View child = getChildAt(0);
            LayoutParams lp = (LayoutParams) child.getLayoutParams();
            lp.gravity = android.view.Gravity.CENTER;
            child.setLayoutParams(lp);
        }
    }
}
