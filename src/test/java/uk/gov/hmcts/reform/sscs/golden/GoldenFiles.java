package uk.gov.hmcts.reform.sscs.golden;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GoldenFiles {

    static final Path GOLDEN_DIR = Path.of("src", "test", "resources", "golden");

    private static final ObjectMapper CANONICAL = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT)
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    private static final ObjectMapper FORMATTER = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);

    private GoldenFiles() {
    }

    public static boolean updateRequested() {
        return "true".equalsIgnoreCase(System.getenv("GOLDEN_UPDATE"));
    }

    public static String canonical(Object value) {
        try {
            Object sortable = CANONICAL.convertValue(value, Object.class);
            return CANONICAL.writeValueAsString(sortable).replace("\r\n", "\n") + "\n";
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialise golden value", e);
        }
    }

    public static JsonNode readTree(String json) {
        try {
            return CANONICAL.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Not valid JSON: " + json, e);
        }
    }

    public static ObjectMapper mapper() {
        return CANONICAL;
    }

    public static void assertMatchesGolden(String relativePath, String actual) {
        Path file = GOLDEN_DIR.resolve(relativePath);
        try {
            if (updateRequested()) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, actual, StandardCharsets.UTF_8);
                return;
            }
            if (!Files.exists(file)) {
                fail("Golden file %s is missing. Generate it on the pre-upgrade code with "
                         + "GOLDEN_UPDATE=true ./gradlew test --tests <TestClass> --rerun, review and commit it.",
                     file);
            }
            String expected = Files.readString(file, StandardCharsets.UTF_8);
            assertThat(reformat(actual))
                .as("Behaviour differs from golden file %s. If the change is intended, regenerate with "
                        + "GOLDEN_UPDATE=true and explain the diff in the PR.", file)
                .isEqualTo(reformat(expected));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String reformat(final String json) {
        try {
            return FORMATTER.writeValueAsString(readTree(json));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot reformat JSON", e);
        }
    }
}
