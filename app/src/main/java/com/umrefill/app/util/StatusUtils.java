package com.umrefill.app.util;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.PointStatus;

/**
 * Utility for rendering status badges (Icon + Word + Colour) per Hard Rule 3.
 */
public final class StatusUtils {

    private StatusUtils() {}

    @StringRes
    public static int getStatusStringRes(@Nullable String status) {
        if (status == null) return R.string.status_unknown;
        switch (status) {
            case PointStatus.WORKING:
                return R.string.status_working;
            case PointStatus.BROKEN:
                return R.string.status_broken;
            case PointStatus.EMPTY:
                return R.string.status_empty;
            case PointStatus.DIRTY:
                return R.string.status_dirty;
            case PointStatus.OUT_OF_SERVICE:
                return R.string.status_out_of_service;
            default:
                return R.string.status_unknown;
        }
    }

    @DrawableRes
    public static int getStatusIconRes(@Nullable String status) {
        if (status == null) return R.drawable.ic_status_out_of_service;
        switch (status) {
            case PointStatus.WORKING:
                return R.drawable.ic_status_working;
            case PointStatus.BROKEN:
                return R.drawable.ic_status_broken;
            case PointStatus.EMPTY:
                return R.drawable.ic_status_empty;
            case PointStatus.DIRTY:
                return R.drawable.ic_status_dirty;
            case PointStatus.OUT_OF_SERVICE:
            default:
                return R.drawable.ic_status_out_of_service;
        }
    }

    public static int getStatusBgColorRes(@Nullable String status) {
        if (status == null) return R.color.umr_status_out_of_service_bg;
        switch (status) {
            case PointStatus.WORKING:
                return R.color.umr_status_available_bg;
            case PointStatus.BROKEN:
                return R.color.umr_status_faulty_bg;
            case PointStatus.EMPTY:
                return R.color.umr_status_empty_bg;
            case PointStatus.DIRTY:
                return R.color.umr_status_low_bg;
            case PointStatus.OUT_OF_SERVICE:
            default:
                return R.color.umr_status_out_of_service_bg;
        }
    }

    public static int getStatusTextColorRes(@Nullable String status) {
        if (status == null) return R.color.umr_status_out_of_service_text;
        switch (status) {
            case PointStatus.WORKING:
                return R.color.umr_status_available_text;
            case PointStatus.BROKEN:
                return R.color.umr_status_faulty_text;
            case PointStatus.EMPTY:
                return R.color.umr_status_empty_text;
            case PointStatus.DIRTY:
                return R.color.umr_status_low_text;
            case PointStatus.OUT_OF_SERVICE:
            default:
                return R.color.umr_status_out_of_service_text;
        }
    }

    public static int getStatusIconTintRes(@Nullable String status) {
        if (status == null) return R.color.umr_status_out_of_service_icon;
        switch (status) {
            case PointStatus.WORKING:
                return R.color.umr_status_available_fill;
            case PointStatus.BROKEN:
                return R.color.umr_status_faulty_fill;
            case PointStatus.EMPTY:
                return R.color.umr_status_empty_fill;
            case PointStatus.DIRTY:
                return R.color.umr_status_low_stroke;
            case PointStatus.OUT_OF_SERVICE:
            default:
                return R.color.umr_status_out_of_service_icon;
        }
    }

    public static void bindStatusBadge(@NonNull Context context, @NonNull View badgeView,
                                       @NonNull ImageView iconView, @NonNull TextView textView,
                                       @Nullable String status) {
        textView.setText(getStatusStringRes(status));
        int textColor = ContextCompat.getColor(context, getStatusTextColorRes(status));
        textView.setTextColor(textColor);

        int iconRes = getStatusIconRes(status);
        iconView.setImageResource(iconRes);
        int iconTint = ContextCompat.getColor(context, getStatusIconTintRes(status));
        iconView.setColorFilter(iconTint);

        int bgColor = ContextCompat.getColor(context, getStatusBgColorRes(status));
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dpToPx(context, 16));
        drawable.setColor(bgColor);
        badgeView.setBackground(drawable);
    }

    private static float dpToPx(Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
