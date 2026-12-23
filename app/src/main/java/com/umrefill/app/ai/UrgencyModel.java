package com.umrefill.app.ai;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FR6.4: reads the note of a report and rates how urgent it is, so admins see dangerous
 * problems first. Runs on the phone; the note is never sent anywhere.
 *
 * It is a softmax regression model trained by ml/urgency/train_urgency_model.py on labelled
 * EN/BM example notes. Every word has a learned weight per level; the level with the highest
 * total wins. To improve it, add notes to ml/urgency/train.csv and run the script again.
 *
 * The result is advice for the admin. It never changes a point's status.
 */
public final class UrgencyModel {

    /** Order matters: a later level is more urgent. Names match "levels" in the model file. */
    public enum Level { LOW, MEDIUM, HIGH, URGENT }

    /** Below this probability the app tells the admin that the model is not sure. */
    static final float SURE_FROM = 0.5f;

    private static final String ASSET = "urgency_model.json";
    private static final int MAX_KEY_WORDS = 3;
    /** Left out of the shown key words only; the model still uses them. */
    private static final Set<String> FILLER_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "and", "at", "from", "in", "is", "it", "my", "of", "on", "the", "there", "to",
            "ada", "dan", "dari", "di", "ini", "ke", "saya", "yang"));
    private static final Pattern WORD = Pattern.compile("[a-z]+");

    @Nullable
    private static UrgencyModel instance;

    /** The model file. */
    private static final class Data {
        List<Level> levels;
        float[] bias;
        Map<String, float[]> weights;
    }

    public static final class Result {
        @NonNull public final Level level;
        /** Probability of {@link #level}, 0 to 1. */
        public final float confidence;
        /** The words that pushed the note towards this level most, in note order. */
        @NonNull public final List<String> keyWords;

        public Result(@NonNull Level level, float confidence, @NonNull List<String> keyWords) {
            this.level = level;
            this.confidence = confidence;
            this.keyWords = keyWords;
        }

        public boolean isSure() {
            return confidence >= SURE_FROM;
        }
    }

    private final Data data;

    private UrgencyModel(@NonNull Data data) {
        this.data = data;
    }

    /** The bundled model, loaded once. Null if it can't be read: the queue then works without it. */
    @WorkerThread
    @Nullable
    public static synchronized UrgencyModel get(@NonNull Context context) {
        if (instance == null) {
            try (Reader r = new InputStreamReader(
                    context.getAssets().open(ASSET), StandardCharsets.UTF_8)) {
                instance = read(r);
            } catch (IOException | RuntimeException e) {
                return null;
            }
        }
        return instance;
    }

    @NonNull
    static UrgencyModel read(@NonNull Reader reader) {
        return new UrgencyModel(new Gson().fromJson(reader, Data.class));
    }

    /** Rates a note. Null when there is no note, or none of its words are known to the model. */
    @Nullable
    public Result rate(@Nullable String note) {
        if (note == null) return null;
        List<String> words = words(note);

        double[] scores = new double[data.levels.size()];
        for (int k = 0; k < scores.length; k++) scores[k] = data.bias[k];
        boolean anyKnown = false;
        for (String feature : features(words)) {
            float[] w = data.weights.get(feature);
            if (w == null) continue;
            anyKnown = true;
            for (int k = 0; k < scores.length; k++) scores[k] += w[k];
        }
        if (!anyKnown) return null;

        int best = 0;
        for (int k = 1; k < scores.length; k++) if (scores[k] > scores[best]) best = k;
        // Softmax, written relative to the best score: p(best) = 1 / sum(e^(score - best score))
        double sum = 0;
        for (double s : scores) sum += Math.exp(s - scores[best]);
        return new Result(data.levels.get(best), (float) (1 / sum), keyWords(words, best));
    }

    @NonNull
    private static List<String> words(@NonNull String note) {
        List<String> words = new ArrayList<>();
        Matcher m = WORD.matcher(note.toLowerCase(Locale.ROOT));
        while (m.find()) words.add(m.group());
        return words;
    }

    /** Must match features() in train_urgency_model.py: words, word pairs, 4-letter prefixes. */
    @NonNull
    private static Set<String> features(@NonNull List<String> words) {
        Set<String> found = new LinkedHashSet<>();
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            found.add("w:" + word);
            if (i > 0) found.add("b:" + words.get(i - 1) + " " + word);
            if (word.length() >= 4) found.add("p:" + word.substring(0, 4));
        }
        return found;
    }

    @NonNull
    private List<String> keyWords(@NonNull List<String> words, int level) {
        List<String> ranked = new ArrayList<>(new LinkedHashSet<>(words));
        ranked.removeIf(word -> FILLER_WORDS.contains(word) || weightOf(word, level) <= 0);
        Collections.sort(ranked, (a, b) -> Float.compare(weightOf(b, level), weightOf(a, level)));
        List<String> top = new ArrayList<>(ranked.subList(0, Math.min(MAX_KEY_WORDS, ranked.size())));
        Collections.sort(top, (a, b) -> Integer.compare(words.indexOf(a), words.indexOf(b)));
        return top;
    }

    /** How much one word (with its prefix) pushes towards a level. */
    private float weightOf(@NonNull String word, int level) {
        float[] whole = data.weights.get("w:" + word);
        float[] prefix = word.length() >= 4 ? data.weights.get("p:" + word.substring(0, 4)) : null;
        return (whole == null ? 0 : whole[level]) + (prefix == null ? 0 : prefix[level]);
    }
}
