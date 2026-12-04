package com.umrefill.app.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.PointStatus;

import org.junit.Test;

/** Design brief hard rule 3: every status gets its own word, an icon and a colour pair. */
public class StatusStyleTest {

    @Test
    public void eachStatusMapsToItsWordIconAndColours() {
        assertStyle(PointStatus.WORKING, R.string.status_working, R.drawable.ic_status_working,
                R.color.umr_status_available_text, R.color.umr_status_available_bg);
        assertStyle(PointStatus.EMPTY, R.string.status_empty, R.drawable.ic_status_empty,
                R.color.umr_status_empty_text, R.color.umr_status_empty_bg);
        assertStyle(PointStatus.BROKEN, R.string.status_broken, R.drawable.ic_status_faulty,
                R.color.umr_status_faulty_text, R.color.umr_status_faulty_bg);
        assertStyle(PointStatus.OUT_OF_SERVICE, R.string.status_out_of_service, R.drawable.ic_status_faulty,
                R.color.umr_status_faulty_text, R.color.umr_status_faulty_bg);
        assertStyle(PointStatus.DIRTY, R.string.status_dirty, R.drawable.ic_status_dirty,
                R.color.umr_status_low_text, R.color.umr_status_low_bg);
    }

    @Test
    public void unknownOrMissingStatusFallsBackToUnknown() {
        assertStyle(null, R.string.status_unknown, R.drawable.ic_status_unknown,
                R.color.umr_status_unknown_text, R.color.umr_surface_white);
        assertStyle("SOMETHING_NEW", R.string.status_unknown, R.drawable.ic_status_unknown,
                R.color.umr_status_unknown_text, R.color.umr_surface_white);
    }

    @Test
    public void outOfServiceIsWordedDifferentlyFromFaulty() {
        assertNotEquals(StatusStyle.of(PointStatus.BROKEN).label,
                StatusStyle.of(PointStatus.OUT_OF_SERVICE).label);
    }

    private static void assertStyle(String status, int label, int icon, int fg, int bg) {
        StatusStyle s = StatusStyle.of(status);
        assertEquals(label, s.label);
        assertEquals(icon, s.icon);
        assertEquals(fg, s.foreground);
        assertEquals(bg, s.background);
    }
}
