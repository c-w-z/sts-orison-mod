package orison.core;

import static org.junit.Assert.*;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The code reads the strings by key and index. A missing one crashes the game, but only in that language. */
public class LocalizationTest {

    private static final Path ROOT = Paths.get("src/main/resources/orisonResources/localization");

    @Test
    public void everyLanguageHasTheStringsOfEnglish() throws IOException {
        Path english = ROOT.resolve("eng");
        Set<String> files = names(english);
        assertFalse(files.isEmpty());
        for (String language : names(ROOT)) {
            assertEquals(language, files, names(ROOT.resolve(language)));
            for (String file : files)
                assertSameShape(language + "/" + file, read(english.resolve(file)),
                        read(ROOT.resolve(language).resolve(file)));
        }
    }

    private static void assertSameShape(String path, JsonElement expected, JsonElement actual) {
        assertEquals(path, expected.getClass(), actual.getClass());
        if (expected.isJsonObject()) {
            JsonObject actualObject = actual.getAsJsonObject();
            assertEquals(path, keys(expected.getAsJsonObject()), keys(actualObject));
            for (Map.Entry<String, JsonElement> entry : expected.getAsJsonObject().entrySet()) {
                // The names that the game finds a keyword by. Their number depends on the language.
                if (!entry.getKey().equals("NAMES"))
                    assertSameShape(path + "/" + entry.getKey(), entry.getValue(), actualObject.get(entry.getKey()));
            }
        } else if (expected.isJsonArray()) {
            JsonArray actualArray = actual.getAsJsonArray();
            assertEquals(path + " length", expected.getAsJsonArray().size(), actualArray.size());
            for (int i = 0; i < actualArray.size(); i++)
                assertSameShape(path + "[" + i + "]", expected.getAsJsonArray().get(i), actualArray.get(i));
        }
    }

    private static Set<String> keys(JsonObject object) {
        Set<String> keys = new TreeSet<>();
        object.entrySet().forEach(entry -> keys.add(entry.getKey()));
        return keys;
    }

    private static Set<String> names(Path folder) throws IOException {
        Set<String> names = new TreeSet<>();
        try (DirectoryStream<Path> children = Files.newDirectoryStream(folder)) {
            children.forEach(child -> names.add(child.getFileName().toString()));
        }
        return names;
    }

    private static JsonElement read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return new JsonParser().parse(reader);
        }
    }
}
