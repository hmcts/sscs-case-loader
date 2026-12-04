package uk.gov.hmcts.reform.sscs.services;

import static com.google.common.collect.Lists.newArrayList;
import static java.util.Collections.singletonList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.sscs.ccd.domain.EventType.SENT_TO_DWP;
import static uk.gov.hmcts.reform.sscs.ccd.domain.EventType.VALID_APPEAL_CREATED;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.ccd.domain.Appeal;
import uk.gov.hmcts.reform.sscs.ccd.domain.BenefitType;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.domain.EventDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.CcdService;
import uk.gov.hmcts.reform.sscs.ccd.service.SearchCcdCaseService;
import uk.gov.hmcts.reform.sscs.ccd.service.UpdateCcdCaseService;
import uk.gov.hmcts.reform.sscs.idam.IdamService;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.refdata.RefDataFactory;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpSshService;
import uk.gov.hmcts.reform.sscs.services.xml.XmlValidator;

@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(MockitoExtension.class)
class CaseLoaderServiceTest {

    @MockitoBean
    private SftpSshService sftpSshService;
    @MockitoBean
    private SftpChannelAdapter channelAdapter;
    @MockitoBean
    private XmlValidator xmlValidator;
    @MockitoBean
    private TransformationService transformService;
    @MockitoBean
    private CcdService ccdService;
    @MockitoBean
    private RefDataFactory refDataFactory;
    @MockitoBean
    private SearchCcdCaseService searchCcdCaseService;
    @MockitoBean
    private UpdateCcdCaseService updateCcdCaseService;
    @MockitoBean
    private IdamService idamService;

    @Mock
    private Gaps2File file;
    @Mock
    private InputStream inputStream;

    private final CaseLoaderService caseLoaderService;

    private SscsCaseData caseData;

    @Autowired
    CaseLoaderServiceTest(final CaseLoaderService caseLoaderService) {
        this.caseLoaderService = caseLoaderService;
    }

    @BeforeEach
    void setUp() {
        when(sftpSshService.getFiles()).thenReturn(newArrayList(file, file));
        when(sftpSshService.readExtractFile(file)).thenReturn(inputStream);
        when(file.isDelta()).thenReturn(false).thenReturn(true);

        final Appeal appeal = Appeal.builder()
            .benefitType(BenefitType.builder()
                .code("PIP")
                .build())
            .build();
        caseData = SscsCaseData.builder()
            .caseReference("caseRef")
            .appeal(appeal)
            .build();
    }

    @Test
    void givenTwoDeltas_shouldRenewIdamTokenForEachDelta() {
        when(sftpSshService.getFiles()).thenReturn(newArrayList(file, file, file));
        when(sftpSshService.readExtractFile(file)).thenReturn(inputStream);
        when(file.isDelta()).thenReturn(false).thenReturn(true).thenReturn(true);

        given(transformService.transform(inputStream)).willReturn(newArrayList(caseData));

        given(ccdService.createCase(eq(caseData), eq(VALID_APPEAL_CREATED.getCcdType()), any(), any(),
            any(IdamTokens.class)))
            .willReturn(SscsCaseDetails.builder().id(1234L).build());

        final IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token("oAuth2Token")
            .serviceAuthorization("s2sToken")
            .userId("16")
            .build();

        final IdamTokens idamTokensRenewed = IdamTokens.builder()
            .idamOauth2Token("oAuth2Token2")
            .serviceAuthorization("s2sToken")
            .userId("16")
            .build();

        given(idamService.getIdamTokens())
            .willReturn(idamTokens)
            .willReturn(idamTokensRenewed);

        caseLoaderService.process();

        then(idamService).should(times(2)).getIdamTokens();

        final ArgumentCaptor<IdamTokens> idamTokensArgumentCaptor = ArgumentCaptor.forClass(IdamTokens.class);
        then(searchCcdCaseService).should(times(2))
            .findListOfCasesByCaseRefOrCaseId(eq(caseData), idamTokensArgumentCaptor.capture());

        assertThat(idamTokensArgumentCaptor.getAllValues())
            .extracting(IdamTokens::getIdamOauth2Token)
            .containsExactly("oAuth2Token", "oAuth2Token2");
    }

    @Test
    void givenNumberFormatExceptionIsThrown_shouldCarryOnProcessingNextCasesAndSendCaseToDwp() {
        final Appeal appeal = Appeal.builder()
            .benefitType(BenefitType.builder()
                .code("PIP")
                .build())
            .build();
        final SscsCaseData caseDataWithInvalidScNumber = SscsCaseData.builder()
            .jointParty(caseData.getJointParty())
            .caseReference("invalidCaseRef")
            .appeal(appeal)
            .build();

        final List<Event> events = new ArrayList<>();
        events.add(Event.builder().value(EventDetails.builder().type(SENT_TO_DWP.getCcdType()).build()).build());

        final SscsCaseData updatedCaseData = SscsCaseData.builder()
            .jointParty(caseData.getJointParty())
            .events(events)
            .caseReference("caseRef")
            .appeal(appeal)
            .build();

        final List<SscsCaseData> cases = Arrays.asList(caseDataWithInvalidScNumber, updatedCaseData);
        given(transformService.transform(inputStream)).willReturn(cases);

        given(idamService.getIdamTokens()).willReturn(IdamTokens.builder().build());

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(caseDataWithInvalidScNumber),
            any(IdamTokens.class))).willThrow(NumberFormatException.class);

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(updatedCaseData), any(IdamTokens.class)))
            .willReturn(singletonList(SscsCaseDetails.builder().data(caseData).id(123L).build()));

        caseLoaderService.process();

        verify(updateCcdCaseService).updateCase(eq(updatedCaseData), any(), eq(SENT_TO_DWP.getCcdType()), any(), any(),
            any(IdamTokens.class));
        verifyNoMoreInteractions(ccdService);
    }

    @Test
    void givenCaseReferenceIfFoundMoreThanOne_shouldCarryOnProcessingNextCases() {
        final SscsCaseDetails caseDetails1 = SscsCaseDetails.builder().data(caseData).id(123L).build();
        final SscsCaseDetails caseDetails2 = SscsCaseDetails.builder().data(caseData).id(234L).build();
        final Appeal appeal = Appeal.builder()
            .benefitType(BenefitType.builder()
                .code("PIP")
                .build())
            .build();
        final SscsCaseData caseDataScNumber = SscsCaseData.builder()
            .jointParty(caseData.getJointParty())
            .caseReference("SC001/19/00365123")
            .appeal(appeal)
            .build();

        final List<Event> events = new ArrayList<>();
        events.add(Event.builder().value(EventDetails.builder().type(SENT_TO_DWP.getCcdType()).build()).build());

        final SscsCaseData updatedCaseData = SscsCaseData.builder()
            .jointParty(caseData.getJointParty())
            .events(events)
            .caseReference("caseRef")
            .appeal(appeal)
            .build();

        final List<SscsCaseData> cases = Arrays.asList(caseDataScNumber, updatedCaseData);
        given(transformService.transform(inputStream)).willReturn(cases);

        given(idamService.getIdamTokens()).willReturn(IdamTokens.builder().build());

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(updatedCaseData), any(IdamTokens.class)))
            .willReturn(List.of(caseDetails1, caseDetails2));

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(updatedCaseData), any(IdamTokens.class)))
            .willReturn(singletonList(SscsCaseDetails.builder().data(caseData).id(123L).build()));

        caseLoaderService.process();

        verify(updateCcdCaseService).updateCase(eq(updatedCaseData), any(), eq(SENT_TO_DWP.getCcdType()), any(), any(),
            any(IdamTokens.class));
        verifyNoMoreInteractions(ccdService);
    }

    @Test
    void givenCaseReferenceFoundVoidState_shouldNotProcess() {
        final SscsCaseDetails caseDetails1 = SscsCaseDetails.builder().data(caseData).id(123L).build();
        final Appeal appeal = Appeal.builder()
            .benefitType(BenefitType.builder()
                .code("PIP")
                .build())
            .build();
        final SscsCaseData caseDataScNumber = SscsCaseData.builder()
            .caseReference("SC001/19/00365123")
            .appeal(appeal)
            .build();

        final List<Event> events = new ArrayList<>();
        events.add(Event.builder().value(EventDetails.builder().type(SENT_TO_DWP.getCcdType()).build()).build());

        final SscsCaseData updatedCaseData = SscsCaseData.builder()
            .events(events)
            .caseReference("caseRef")
            .appeal(appeal)
            .build();

        final List<SscsCaseData> cases = Arrays.asList(caseDataScNumber, updatedCaseData);
        given(transformService.transform(inputStream)).willReturn(cases);

        given(idamService.getIdamTokens()).willReturn(IdamTokens.builder().build());

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(updatedCaseData), any(IdamTokens.class)))
            .willReturn(List.of(caseDetails1));

        given(searchCcdCaseService.findListOfCasesByCaseRefOrCaseId(eq(updatedCaseData), any(IdamTokens.class)))
            .willReturn(singletonList(SscsCaseDetails.builder().data(caseData).id(123L).state("voidState").build()));

        caseLoaderService.process();

        verifyNoMoreInteractions(updateCcdCaseService);
    }
}
