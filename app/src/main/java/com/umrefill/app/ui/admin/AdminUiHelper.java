package com.umrefill.app.ui.admin;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.umrefill.app.R;
import com.umrefill.app.ai.UrgencyModel;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.PointType;

/**
 * Shared UI helpers for mapping refill point statuses and types to localized labels and colors.
 */
final class AdminUiHelper {

    private AdminUiHelper() {}

    @StringRes
    static int getStatusLabelRes(@Nullable String status) {
        if (PointStatus.WORKING.equals(status)) return R.string.status_working;
        if (PointStatus.BROKEN.equals(status)) return R.string.status_broken;
        if (PointStatus.EMPTY.equals(status)) return R.string.status_empty;
        if (PointStatus.DIRTY.equals(status)) return R.string.status_dirty;
        if (PointStatus.OUT_OF_SERVICE.equals(status)) return R.string.status_out_of_service;
        return R.string.status_unknown;
    }

    @ColorRes
    static int getStatusBgColorRes(@Nullable String status) {
        if (PointStatus.WORKING.equals(status)) return R.color.umr_status_available_bg;
        if (PointStatus.DIRTY.equals(status)) return R.color.umr_status_low_bg;
        if (PointStatus.EMPTY.equals(status)) return R.color.umr_status_empty_fill;
        if (PointStatus.BROKEN.equals(status) || PointStatus.OUT_OF_SERVICE.equals(status)) {
            return R.color.umr_status_faulty_fill;
        }
        return R.color.umr_surface_grid;
    }

    @ColorRes
    static int getStatusTextColorRes(@Nullable String status) {
        if (PointStatus.WORKING.equals(status)) return R.color.umr_status_available_text;
        if (PointStatus.DIRTY.equals(status)) return R.color.umr_status_low_text;
        if (PointStatus.EMPTY.equals(status)
                || PointStatus.BROKEN.equals(status)
                || PointStatus.OUT_OF_SERVICE.equals(status)) {
            return R.color.umr_surface_white;
        }
        return R.color.umr_on_surface;
    }

    @StringRes
    static int getTypeLabelRes(@Nullable String type) {
        if (PointType.COLD.equals(type)) return R.string.filter_type_cold;
        if (PointType.FILTERED.equals(type)) return R.string.filter_type_filtered;
        return R.string.filter_type_normal;
    }

    /** FR6.4: badge, reason line and card outline. Hides the badge and reason when not rated. */
    static void bindUrgency(@Nullable UrgencyModel.Result urgency, @NonNull MaterialCardView card,
                            @NonNull TextView badge, @NonNull TextView reason) {
        Context context = card.getContext();
        boolean urgent = urgency != null && urgency.level == UrgencyModel.Level.URGENT;
        float density = context.getResources().getDisplayMetrics().density;
        card.setStrokeWidth(Math.round((urgent ? 3 : 1) * density));
        card.setStrokeColor(ContextCompat.getColor(context,
                urgent ? R.color.umr_status_empty_text : R.color.umr_outline));

        int visibility = urgency == null ? View.GONE : View.VISIBLE;
        badge.setVisibility(visibility);
        reason.setVisibility(visibility);
        if (urgency == null) return;

        int label;
        int background;
        int text;
        switch (urgency.level) {
            case URGENT:
                label = R.string.urgency_urgent;
                background = R.color.umr_status_empty_text;
                text = R.color.umr_surface_white;
                break;
            case HIGH:
                label = R.string.urgency_high;
                background = R.color.umr_status_empty_bg;
                text = R.color.umr_status_empty_text;
                break;
            case MEDIUM:
                label = R.string.urgency_medium;
                background = R.color.umr_status_low_bg;
                text = R.color.umr_status_low_text;
                break;
            default:
                label = R.string.urgency_low;
                background = R.color.umr_surface_grid;
                text = R.color.umr_status_unknown_text;
                break;
        }
        badge.setText(label);
        badge.setBackgroundColor(ContextCompat.getColor(context, background));
        badge.setTextColor(ContextCompat.getColor(context, text));

        String words = urgency.keyWords.isEmpty() ? "–" : String.join(", ", urgency.keyWords);
        reason.setText(context.getString(
                urgency.isSure() ? R.string.urgency_reason_format : R.string.urgency_reason_unsure_format,
                words, Math.round(urgency.confidence * 100)));
    }
}
