package com.umrefill.app.ai;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * FR6.1: checks whether a report photo looks like a water fountain, dispenser or tap.
 *
 * Runs ML Kit Image Labeling (bundled base model) on the device, so it works offline and the
 * photo never leaves the phone. It only warns: the user can always submit anyway.
 *
 * How it decides: the base model's 446 labels have no "water dispenser", "tap", "faucet" or
 * "water" label. Run on the four FSKTM dispenser photos in docs/evidence/fsktm/, its top labels
 * were Room, Tile, Metal, Shelf (and Chair/Desk for one photo), while app screenshots came out
 * as Screenshot / Web page / Computer. So a photo counts as plausible when any indoor-fixture
 * label in {@link #WATER_POINT_LABELS} scores at least {@link #MIN_CONFIDENCE}; selfies,
 * screenshots, food, outdoor scenes and similar get the warning. It catches spam photos; it
 * cannot prove a photo shows a dispenser. Both values are tuned with the FR6.1 accuracy test
 * (30-50 labelled UM photos); change them here only.
 */
public class PhotoChecker {

    /** Base-model labels (exact names from its label list) seen around UM water points. */
    static final Set<String> WATER_POINT_LABELS = new HashSet<>(Arrays.asList(
            "sink", "bathroom", "kitchen", "countertop", "cabinetry", "cup", "tableware",
            "metal", "tile", "room", "shelf"));

    /** A water-point label must score at least this to count (ML Kit's default cut-off). */
    static final float MIN_CONFIDENCE = 0.5f;

    /** Labels below this are ignored entirely (ML Kit's own cut-off). */
    private static final float LABELER_THRESHOLD = 0.3f;

    private static final long TIMEOUT_SECONDS = 10;

    /** One label from the model, kept free of ML Kit types so the decision can be unit-tested. */
    public static class Label {
        @NonNull public final String text;
        public final float confidence;

        public Label(@NonNull String text, float confidence) {
            this.text = text;
            this.confidence = confidence;
        }
    }

    public static class Result {
        public final boolean looksLikeFountain;
        /** The best water-point label if one matched, otherwise the model's top label ("" if none). */
        @NonNull public final String topLabel;
        public final float confidence;

        public Result(boolean looksLikeFountain, @NonNull String topLabel, float confidence) {
            this.looksLikeFountain = looksLikeFountain;
            this.topLabel = topLabel;
            this.confidence = confidence;
        }
    }

    /**
     * Labels the photo. Blocking: call it from {@link com.umrefill.app.util.AppExecutors#io()}.
     * Pass a downscaled bitmap (the report preview); the model works on small images anyway.
     *
     * @throws Exception if ML Kit fails or takes longer than 10 s
     */
    @WorkerThread
    @NonNull
    public Result check(@NonNull Bitmap photo) throws Exception {
        ImageLabelerOptions options = new ImageLabelerOptions.Builder()
                .setConfidenceThreshold(LABELER_THRESHOLD)
                .build();
        ImageLabeler labeler = ImageLabeling.getClient(options);
        try {
            List<ImageLabel> found = Tasks.await(
                    labeler.process(InputImage.fromBitmap(photo, 0)), TIMEOUT_SECONDS, TimeUnit.SECONDS);
            List<Label> labels = new ArrayList<>();
            for (ImageLabel l : found) labels.add(new Label(l.getText(), l.getConfidence()));
            return decide(labels);
        } finally {
            labeler.close();
        }
    }

    /** The decision rule, separate from ML Kit so PhotoCheckerTest can run it on the JVM. */
    @NonNull
    static Result decide(@NonNull List<Label> labels) {
        List<Label> sorted = new ArrayList<>(labels);
        Collections.sort(sorted, (a, b) -> Float.compare(b.confidence, a.confidence));
        for (Label l : sorted) {
            if (l.confidence >= MIN_CONFIDENCE
                    && WATER_POINT_LABELS.contains(l.text.trim().toLowerCase(Locale.ROOT))) {
                return new Result(true, l.text, l.confidence);
            }
        }
        if (sorted.isEmpty()) return new Result(false, "", 0f);
        Label top = sorted.get(0);
        return new Result(false, top.text, top.confidence);
    }
}
