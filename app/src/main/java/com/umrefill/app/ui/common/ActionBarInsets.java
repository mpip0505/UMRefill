package com.umrefill.app.ui.common;

import android.app.Activity;
import android.view.View;

import androidx.annotation.NonNull;

/**
 * targetSdk 35+ forces edge-to-edge, and with AppCompat 1.7 the window content then starts at
 * y = 0, underneath the status bar and the action bar, so the top of every screen is hidden.
 * This pads the content view by exactly how much the action bar overlaps it. If the overlap
 * goes away (e.g. a future AppCompat fixes it), the padding becomes 0 by itself.
 */
public final class ActionBarInsets {
    private ActionBarInsets() {}

    /** Call after setContentView(). */
    public static void keepContentBelowActionBar(@NonNull Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        View bar = activity.findViewById(androidx.appcompat.R.id.action_bar_container);
        if (content == null || bar == null) return;
        View.OnLayoutChangeListener update = (v, l, t, r, b, ol, ot, or, ob) -> apply(content, bar);
        bar.addOnLayoutChangeListener(update);
        content.addOnLayoutChangeListener(update);
    }

    private static void apply(@NonNull View content, @NonNull View bar) {
        int[] barPos = new int[2];
        int[] contentPos = new int[2];
        bar.getLocationInWindow(barPos);
        content.getLocationInWindow(contentPos);
        int overlap = bar.getVisibility() == View.VISIBLE
                ? Math.max(0, barPos[1] + bar.getHeight() - contentPos[1]) : 0;
        if (content.getPaddingTop() != overlap) {
            content.setPadding(content.getPaddingLeft(), overlap,
                    content.getPaddingRight(), content.getPaddingBottom());
        }
    }
}
