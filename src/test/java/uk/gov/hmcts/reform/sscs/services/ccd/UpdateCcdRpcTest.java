package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.RegionalProcessingCenter;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;

class UpdateCcdRpcTest {
    private UpdateCcdRpc classUnderTest;

    @BeforeEach
    void init() {
        classUnderTest = new UpdateCcdRpc();
    }

    @Test
    void returnFalseWhenNullGapsData() {
        assertThat(classUnderTest.updateCcdRpc(null, null)).isFalse();
    }

    @Test
    void returnFalseWhenNullCcdData() {
        assertThat(classUnderTest.updateCcdRpc(
                SscsCaseData.builder().build(),
                null
            )).isFalse();
    }

    @Test
    void returnTrueWhenNoCcdData() {
        assertThat(classUnderTest.updateCcdRpc(
                SscsCaseData.builder()
                    .regionalProcessingCenter(RegionalProcessingCenter.builder()
                        .build())
                    .build(),
                SscsCaseData.builder().build()
            )).isTrue();
    }

    @Test
    void returnTrueWhenCcdDataHasNullRpcName() {
        assertThat(classUnderTest.updateCcdRpc(
                SscsCaseData.builder().build(),
                SscsCaseData.builder()
                    .regionalProcessingCenter(RegionalProcessingCenter.builder()
                        .build())
                    .build()
            )).isFalse();
    }

    @Test
    void returnTrueWhenCcdDataHasNullRpcAddress() {
        assertThat(classUnderTest.updateCcdRpc(
                SscsCaseData.builder()
                    .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                            .name("Some name")
                            .build())
                    .build(),
                SscsCaseData.builder()
                    .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                            .name("Some name")
                            .build())
                    .build()
            )).isTrue();
    }

    @Test
    void returnFalseWhenCcdDataHasSameRpcNameAndAddress() {
        assertThat(classUnderTest.updateCcdRpc(
                SscsCaseData.builder()
                    .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                            .name("Some name")
                            .address1("1 Some Street")
                            .build())
                    .build(),
                SscsCaseData.builder()
                    .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                            .name("Some name")
                            .address1("1 Some Street")
                            .build())
                    .build()
            )).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"Bristol,No", "Glasgow,Yes"})
    void returnTrueWhenCcdDataHasDifferentRpcName(String rpcName, String expectedIsScottish) {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
                .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                                .name(rpcName)
                                .address1("1 Some Street")
                                .build())
                .build();

        SscsCaseData existingCcdCaseData = SscsCaseData.builder()
                .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                                .name("Some name")
                                .address1("1 Some Street")
                                .build())
                .build();

        assertThat(classUnderTest.updateCcdRpc(gapsCaseData, existingCcdCaseData)).isTrue();
        assertThat(existingCcdCaseData.getRegionalProcessingCenter())
            .isEqualTo(gapsCaseData.getRegionalProcessingCenter());
        assertThat(existingCcdCaseData.getRegion())
            .isEqualTo(existingCcdCaseData.getRegionalProcessingCenter().getName());
        assertThat(expectedIsScottish).isEqualTo(existingCcdCaseData.getIsScottishCase());
    }

    @Test
    void returnTrueWhenCcdDataHasDifferentRpcAddress() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
                .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                                .name("Some name")
                                .address1("1 Another Street")
                                .build())
                .build();

        SscsCaseData existingCcdCaseData = SscsCaseData.builder()
                .regionalProcessingCenter(
                        RegionalProcessingCenter.builder()
                                .name("Some name")
                                .address1("1 Some Street")
                                .build())
                .build();
        assertThat(classUnderTest.updateCcdRpc(gapsCaseData, existingCcdCaseData)).isTrue();
        assertThat(existingCcdCaseData.getRegionalProcessingCenter())
            .isEqualTo(gapsCaseData.getRegionalProcessingCenter());
        assertThat(existingCcdCaseData.getRegion())
            .isEqualTo(existingCcdCaseData.getRegionalProcessingCenter().getName());
    }
}
