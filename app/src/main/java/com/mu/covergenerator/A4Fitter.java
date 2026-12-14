package com.mu.covergenerator;

import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;


final class A4Fitter {


    private static final float MIN_TEXT = 0.50f;
    private static final float MIN_SPACE = 0.15f;
    private static final float MIN_LOGO = 0.55f;
    private static final int SEARCH_STEPS = 12;


    private static final int B_TEXT = 0, B_PAD_TOP = 1, B_PAD_BOTTOM = 2,
            B_MARGIN_TOP = 3, B_MARGIN_BOTTOM = 4, B_HEIGHT = 5, B_SIZE = 6;

    private A4Fitter() {}


    static boolean fit(View page, ViewGroup root) {
        if (page == null || root == null) return false;
        int pageW = page.getWidth();
        int pageH = page.getHeight();
        if (pageW <= 0 || pageH <= 0) return false;

        int availW = pageW;
        int availH = pageH;
        if (root != page) {
            availW -= page.getPaddingLeft() + page.getPaddingRight();
            availH -= page.getPaddingTop() + page.getPaddingBottom();
        }
        if (availW <= 0 || availH <= 0) return false;

        boolean fits;
        apply(root, 0f);
        if (naturalHeight(root, availW) <= availH) {
            fits = true;
        } else {
            apply(root, 1f);
            if (naturalHeight(root, availW) > availH) {
                fits = false;
            } else {
                float lo = 0f;
                float hi = 1f;
                for (int i = 0; i < SEARCH_STEPS; i++) {
                    float mid = (lo + hi) / 2f;
                    apply(root, mid);
                    if (naturalHeight(root, availW) <= availH) hi = mid; else lo = mid;
                }
                apply(root, hi);
                fits = true;
            }
        }


        page.measure(View.MeasureSpec.makeMeasureSpec(pageW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(pageH, View.MeasureSpec.EXACTLY));
        page.layout(page.getLeft(), page.getTop(), page.getRight(), page.getBottom());
        page.invalidate();
        return fits;
    }

    private static int naturalHeight(ViewGroup root, int width) {
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        return root.getMeasuredHeight();
    }


    private static void apply(ViewGroup root, float t) {
        float text = 1f - (1f - MIN_TEXT) * t;
        float space = 1f - (1f - MIN_SPACE) * t;
        float logo = 1f - (1f - MIN_LOGO) * t;

        for (int i = 0; i < root.getChildCount(); i++) {
            applyRecursive(root.getChildAt(i), text, space, logo);
        }
    }

    private static void applyRecursive(View v, float text, float space, float logo) {
        float[] b = base(v);

        if (v instanceof TextView && b[B_TEXT] > 0f) {
            ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_PX, b[B_TEXT] * text);
        }
        if (b[B_PAD_TOP] != 0f || b[B_PAD_BOTTOM] != 0f) {
            v.setPadding(v.getPaddingLeft(),
                    Math.round(b[B_PAD_TOP] * space),
                    v.getPaddingRight(),
                    Math.round(b[B_PAD_BOTTOM] * space));
        }

        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp != null) {
            boolean changed = false;
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                int top = Math.round(b[B_MARGIN_TOP] * space);
                int bottom = Math.round(b[B_MARGIN_BOTTOM] * space);
                if (mlp.topMargin != top || mlp.bottomMargin != bottom) {
                    mlp.topMargin = top;
                    mlp.bottomMargin = bottom;
                    changed = true;
                }
            }
            if (b[B_HEIGHT] > 0f) {
                int h = Math.round(b[B_HEIGHT] * (v instanceof ImageView ? logo : space));
                if (lp.height != h) {
                    lp.height = h;
                    changed = true;
                }
            }
            if (changed) v.setLayoutParams(lp);
        }

        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                applyRecursive(g.getChildAt(i), text, space, logo);
            }
        }
    }


    private static float[] base(View v) {
        Object tag = v.getTag(R.id.a4fit_base);
        if (tag instanceof float[]) return (float[]) tag;

        float[] b = new float[B_SIZE];
        if (v instanceof TextView) b[B_TEXT] = ((TextView) v).getTextSize(); // px
        b[B_PAD_TOP] = v.getPaddingTop();
        b[B_PAD_BOTTOM] = v.getPaddingBottom();
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            b[B_MARGIN_TOP] = ((ViewGroup.MarginLayoutParams) lp).topMargin;
            b[B_MARGIN_BOTTOM] = ((ViewGroup.MarginLayoutParams) lp).bottomMargin;
        }
        b[B_HEIGHT] = (lp != null && lp.height > 0) ? lp.height : -1f;
        v.setTag(R.id.a4fit_base, b);
        return b;
    }
}
