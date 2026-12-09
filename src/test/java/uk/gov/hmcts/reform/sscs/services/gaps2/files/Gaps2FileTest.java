package uk.gov.hmcts.reform.sscs.services.gaps2.files;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Gaps2FileTest {

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss");

    private final LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

    private Gaps2File deltaFile;
    private Gaps2File refFile;

    @BeforeEach
    void setUp() {
        deltaFile = getDeltaFile(now);
        refFile = getReferenceFile(now);
    }

    private Gaps2File getDeltaFile(LocalDateTime timestamp) {
        return getFile("SSCS_Extract_Delta_%s.xml", timestamp);
    }

    private Gaps2File getReferenceFile(LocalDateTime timestamp) {
        return getFile("SSCS_Extract_Reference_%s.xml", timestamp);
    }

    private Gaps2File getFile(String name, LocalDateTime timestamp) {
        String fileName = String.format(name, formatter.format(timestamp));
        return new Gaps2File(fileName, 10L);
    }

    @Test
    void shouldOrderFilesByDateGivenRefAndDeltaFiles() {
        Gaps2File ref1 = getReferenceFile(now.minusDays(1));
        Gaps2File ref2 = getReferenceFile(now);
        Gaps2File ref3 = getReferenceFile(now.plusDays(1));
        Gaps2File delta1 = getReferenceFile(now.minusDays(1));
        Gaps2File delta2 = getReferenceFile(now);
        Gaps2File delta3 = getReferenceFile(now.plusDays(1));

        List<Gaps2File> files = newArrayList(delta3, delta2, delta1, ref3, ref2, ref1);
        Collections.sort(files);

        assertThat(files.get(0)).isEqualTo(ref1);
        assertThat(files.get(1)).isEqualTo(delta1);
        assertThat(files.get(2)).isEqualTo(ref2);
        assertThat(files.get(3)).isEqualTo(delta2);
        assertThat(files.get(4)).isEqualTo(ref3);
        assertThat(files.get(5)).isEqualTo(delta3);

        assertThat(delta1).isEqualTo(delta1);
        assertThat(delta1).isNotNull();

        assertThat(delta2.hashCode()).isEqualTo(delta2.getName().hashCode());
    }

    @Test
    void shouldReturnBooleanGivenExtractFileOfDifferentTypes() {

        assertThat(deltaFile.isDelta()).isTrue();
        assertThat(refFile.isDelta()).isFalse();
    }

    @Test
    void shouldReturnDateGivenExtractFileName() {
        assertThat(deltaFile.getDate()).isEqualTo(now);
    }
}
