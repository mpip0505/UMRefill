package com.umrefill.app.ui.admin;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.umrefill.app.R;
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
        if (PointStatus.EMPTY.equals(status)) return R.color.umr_status_empty_bg;
        if (PointStatus.BROKEN.equals(status) || PointStatus.OUT_OF_SERVICE.equals(status)) {
            return R.color.umr_status_faulty_bg;
        }
        return R.color.umr_surface_grid;
    }

    @ColorRes
    static int getStatusTextColorRes(@Nullable String status) {
        if (PointStatus.WORKING.equals(status)) return R.color.umr_status_available_text;
        if (PointStatus.DIRTY.equals(status)) return R.color.umr_status_low_text;
        if (PointStatus.EMPTY.equals(status)) return R.color.umr_status_empty_text;
        if (PointStatus.BROKEN.equals(status) || PointStatus.OUT_OF_SERVICE.equals(status)) {
            return R.color.umr_status_faulty_text;
        }
        return R.color.umr_on_surface;
    }

    @StringRes
    static int getTypeLabelRes(@Nullable String type) {
        if (PointType.COLD.equals(type)) return R.string.filter_type_cold;
        if (PointType.FILTERED.equals(type)) return R.string.filter_type_filtered;
        return R.string.filter_type_normal;
    }
}
