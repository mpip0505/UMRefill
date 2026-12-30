package com.umrefill.app.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umrefill.app.ai.UrgencyModel.Level;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/** FR6.4: runs the real bundled model. Unit tests run with the app module as working directory. */
public class UrgencyModelTest {
    private static UrgencyModel model;

    @BeforeClass
    public static void loadModel() throws Exception {
        try (Reader r = Files.newBufferedReader(
                Paths.get("src/main/assets/urgency_model.json"), StandardCharsets.UTF_8)) {
            model = UrgencyModel.read(r);
        }
    }

    private static Level levelOf(String note) {
        UrgencyModel.Result result = model.rate(note);
        assertNotNull(note, result);
        return result.level;
    }

    @Test
    public void ratesClearNotesInBothLanguages() {
        assertEquals(Level.URGENT, levelOf("Smoke and sparks coming from the plug!"));
        assertEquals(Level.URGENT, levelOf("Ada percikan api dan asap"));
        assertEquals(Level.HIGH, levelOf("No water, machine is broken"));
        assertEquals(Level.HIGH, levelOf("Mesin rosak, tiada air"));
        assertEquals(Level.MEDIUM, levelOf("Water flow is slow"));
        assertEquals(Level.LOW, levelOf("Working well, thank you"));
    }

    @Test
    public void negationChangesTheLevel() {
        assertEquals(Level.HIGH, levelOf("leaking"));
        assertEquals(Level.LOW, levelOf("not leaking"));
    }

    @Test
    public void explainsWithWordsFromTheNote() {
        UrgencyModel.Result result = model.rate("There is SMOKE near the tap");
        assertNotNull(result);
        assertTrue(result.keyWords.toString(), result.keyWords.contains("smoke"));
        assertFalse(result.keyWords.toString(), result.keyWords.contains("the"));
        assertTrue(result.keyWords.size() <= 3);
        assertTrue(result.confidence > 0.25f && result.confidence <= 1f);
    }

    @Test
    public void noRatingWithoutUsableText() {
        assertNull(model.rate(null));
        assertNull(model.rate("  "));
        assertNull(model.rate("123 !!!"));
        assertNull(model.rate("zzzqqq"));
    }

    /**
     * The app must score the held-out notes as the Python script does (61 of 72, all 18 urgent
     * notes found). Update the numbers after retraining.
     */
    @Test
    public void matchesTrainingScriptOnHeldOutNotes() throws Exception {
        List<String> lines = Files.readAllLines(Paths.get("../ml/urgency/test.csv"), StandardCharsets.UTF_8);
        int correct = 0;
        int urgentFound = 0;
        for (String line : lines.subList(1, lines.size())) {
            int comma = line.indexOf(',');
            Level truth = Level.valueOf(line.substring(0, comma));
            if (levelOf(line.substring(comma + 1)) == truth) {
                correct++;
                if (truth == Level.URGENT) urgentFound++;
            }
        }
        assertEquals(72, lines.size() - 1);
        assertEquals(61, correct);
        assertEquals(18, urgentFound);
    }
}
