package com.umrefill.app.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** FR6.1 decision rule. The label sets below are what the base model gave for real photos. */
public class PhotoCheckerTest {

    private static PhotoChecker.Label l(String text, float confidence) {
        return new PhotoChecker.Label(text, confidence);
    }

    @Test
    public void dispenserPhotoLabelsPass() {
        // docs/evidence/fsktm/fsktm_dispenser_2.jpeg
        PhotoChecker.Result r = PhotoChecker.decide(Arrays.asList(l("Room", 0.82f), l("Tile", 0.55f)));
        assertTrue(r.looksLikeFountain);
        assertEquals("Room", r.topLabel);
    }

    @Test
    public void bestMatchingLabelIsReportedEvenIfNotTop() {
        PhotoChecker.Result r = PhotoChecker.decide(Arrays.asList(l("Chair", 0.84f), l("Shelf", 0.65f)));
        assertTrue(r.looksLikeFountain);
        assertEquals("Shelf", r.topLabel);
    }

    @Test
    public void screenshotGetsWarning() {
        // docs/evidence/01_guest_impact.jpg
        PhotoChecker.Result r = PhotoChecker.decide(Arrays.asList(l("Screenshot", 0.86f), l("Web page", 0.54f)));
        assertFalse(r.looksLikeFountain);
        assertEquals("Screenshot", r.topLabel);
    }

    @Test
    public void weakMatchBelowThresholdGetsWarning() {
        PhotoChecker.Result r = PhotoChecker.decide(Arrays.asList(l("Selfie", 0.9f), l("Room", 0.4f)));
        assertFalse(r.looksLikeFountain);
        assertEquals("Selfie", r.topLabel);
    }

    @Test
    public void noLabelsGetsWarningWithEmptyLabel() {
        PhotoChecker.Result r = PhotoChecker.decide(Collections.emptyList());
        assertFalse(r.looksLikeFountain);
        assertEquals("", r.topLabel);
    }

    @Test
    public void labelMatchIgnoresCase() {
        assertTrue(PhotoChecker.decide(Collections.singletonList(l("SINK", 0.7f))).looksLikeFountain);
    }
}
