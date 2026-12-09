package uk.gov.hmcts.reform.sscs.models;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CaseLoaderMetricsTest {

    static final String filename1 = "example1.file";
    static final String filename2 = "example2.file";
    static final long fileSize = 2048;
    static final long recordCount = 256;
    final LocalDateTime earliestDate = LocalDateTime.of(2018, 1, 1, 1, 0, 0);
    final LocalDateTime lessEarlyDate = LocalDateTime.of(2018, 1, 1, 2, 0, 0);
    final LocalDateTime lessLateDate = LocalDateTime.of(2018, 1, 1, 3, 0, 0);
    final LocalDateTime latestDate = LocalDateTime.of(2018, 1, 1, 4, 0, 0);

    @Test
    void caseLoaderMetricsCanMerge() {
        CaseLoaderMetrics metrics = new CaseLoaderMetrics();

        assertThat(metrics.getFileName()).isNull();
        assertThat(metrics.getFileSize()).isEqualTo(0);
        assertThat(metrics.getRecordCount()).isEqualTo(0);
        assertThat(metrics.getStartTime()).isNull();
        assertThat(metrics.getEndTime()).isNull();
        assertThat(metrics.getRunTime()).isEqualTo("");

        // Merge first full metrics
        CaseLoaderMetrics fullFileMetrics1 = new CaseLoaderMetrics();
        fullFileMetrics1.setFileName(filename1);
        fullFileMetrics1.setFileSize(fileSize);
        fullFileMetrics1.setRecordCount(recordCount);
        fullFileMetrics1.setStartTime(lessEarlyDate);
        fullFileMetrics1.setEndTime(lessLateDate);

        metrics.merge(fullFileMetrics1);

        assertThat(metrics.getFileName()).isEqualTo(filename1);
        assertThat(metrics.getFileSize()).isEqualTo(fileSize);
        assertThat(metrics.getRecordCount()).isEqualTo(recordCount);
        assertThat(metrics.getStartTime()).isEqualTo(lessEarlyDate);
        assertThat(metrics.getEndTime()).isEqualTo(lessLateDate);
        assertThat(metrics.getRunTime()).isEqualTo("1h 0m 0s");

        // Merge second full metrics
        CaseLoaderMetrics fullFileMetrics2 = new CaseLoaderMetrics();
        fullFileMetrics2.setFileName(filename2);
        fullFileMetrics2.setFileSize(fileSize);
        fullFileMetrics2.setRecordCount(recordCount);
        fullFileMetrics2.setStartTime(earliestDate);
        fullFileMetrics2.setEndTime(latestDate);

        metrics.merge(fullFileMetrics2);

        assertThat(metrics.getFileName()).contains(filename1);
        assertThat(metrics.getFileName()).contains(filename2);
        assertThat(metrics.getFileSize()).isEqualTo(fileSize * 2);
        assertThat(metrics.getRecordCount()).isEqualTo(recordCount * 2);
        assertThat(metrics.getStartTime()).isEqualTo(earliestDate);
        assertThat(metrics.getEndTime()).isEqualTo(latestDate);
        assertThat(metrics.getRunTime()).isEqualTo("3h 0m 0s");
    }
}
