package com.umrefill.app.ui.common;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.PointStatus;

/**
 * Design brief hard rule 3: a status is always shown as icon + word + colour together.
 * Screens get all three from here (via {@link #of(String)} or {@link #applyBadge}) so no screen
 * can show colour alone. Colours follow DESIGN_BRIEF.md section 5 (badge text on tint).
 */
public final class StatusStyle {
    @StringRes public final int label;
    @DrawableRes public final int icon;
    /** Text and icon colour on {@link #background}. */
    @ColorRes public final int foreground;
    /** Tint background of the badge or status card. */
    @ColorRes public final int background;

    private StatusStyle(int label, int icon, int foreground, int background) {
        this.label = label;
        this.icon = icon;
        this.foreground = foreground;
        this.background = background;
    }

    @NonNull
    public static StatusStyle of(@Nullable String status) {
        if (PointStatus.WORKING.equals(status)) {
            return new StatusStyle(R.string.status_working, R.drawable.ic_status_working,
                    R.color.umr_status_available_text, R.color.umr_status_available_bg);
        }
        if (PointStatus.EMPTY.equals(status)) {
            return new StatusStyle(R.string.status_empty, R.drawable.ic_status_empty,
                    R.color.umr_status_empty_text, R.color.umr_status_empty_bg);
        }
        if (PointStatus.BROKEN.equals(status)) {
            return new StatusStyle(R.string.status_broken, R.drawable.ic_status_faulty,
                    R.color.umr_status_faulty_text, R.color.umr_status_faulty_bg);
        }
        if (PointStatus.OUT_OF_SERVICE.equals(status)) {
            return new StatusStyle(R.string.status_out_of_service, R.drawable.ic_status_faulty,
                    R.color.umr_status_faulty_text, R.color.umr_status_faulty_bg);
        }
        if (PointStatus.DIRTY.equals(status)) {
            return new StatusStyle(R.string.status_dirty, R.drawable.ic_status_dirty,
                    R.color.umr_status_low_text, R.color.umr_status_low_bg);
        }
        return new StatusStyle(R.string.status_unknown, R.drawable.ic_status_unknown,
                R.color.umr_status_unknown_text, R.color.umr_surface_white);
    }

    /** Sets the word, the leading icon and both colours on a badge TextView. */
    public static void applyBadge(@NonNull TextView badge, @Nullable String status) {
        StatusStyle s = of(status);
        int fg = ContextCompat.getColor(badge.getContext(), s.foreground);
        badge.setText(s.label);
        badge.setTextColor(fg);
        badge.setCompoundDrawablesRelativeWithIntrinsicBounds(s.icon, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(badge, ColorStateList.valueOf(fg));
        badge.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(badge.getContext(), s.background)));
    }
}
