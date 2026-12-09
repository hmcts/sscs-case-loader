package uk.gov.hmcts.reform.sscs.refdata;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.sscs.refdata.domain.RefKey.CASE_CODE;
import static uk.gov.hmcts.reform.sscs.refdata.domain.RefKeyField.CASE_CODE_ID;
import static uk.gov.hmcts.reform.sscs.refdata.domain.RefKeyField.CCD_KEY;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RefDataRepositoryTest {

    private RefDataRepository repo;

    @BeforeEach
    void setUp() {
        repo = new RefDataRepository();
    }

    @Test
    void shouldReturnValueGivenKey() {
        repo.add(CASE_CODE, "A", CASE_CODE_ID, "A");
        repo.add(CASE_CODE, "A", CCD_KEY, "1");

        assertThat(repo.find(CASE_CODE, "A", CASE_CODE_ID)).isEqualTo("A");
        assertThat(repo.find(CASE_CODE, "A", CCD_KEY)).isEqualTo("1");;
    }
}
