package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.sscs.CaseDetailsUtils.getSscsCaseDetails;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataNoWhenThereAreGapsDataWithNewAppointeeNameHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreExistingCcdDataUpdatesWithEmptyFields;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreExistingCcdDataUpdatesWithNullFields;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataUpdatesHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataUpdatesWithEmptyFields;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataUpdatesWithNewAppointeeHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataUpdatesWithNullFields;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithNewAppointeeContactHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithNewAppointeeIdentityHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeEmailHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeFirstNameHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeLastNameHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeMobileHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeNinoHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeePhoneHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedMobileHappyPaths;
import static uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.updateCcdDataWhenThereAreGapsDataWithUpdatedPhoneHappyPaths;

import java.io.IOException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.*;
import uk.gov.hmcts.reform.sscs.services.ccd.UpdateCcdAppellantDataTestHelper.GapsAppellantData;

class UpdateCcdAppellantDataTest {

    private static final String CASE_DETAILS_WITH_SUBSCRIPTIONS_JSON = "CaseDetailsWithSubscriptions.json";

    private final UpdateCcdAppellantData updateCcdAppellantData = new UpdateCcdAppellantData();
    private SscsCaseData gapsCaseData;
    private SscsCaseDetails existingCaseDetails;
    private final Name name = Name.builder().lastName("Potter").build();
    private final Name newName = Name.builder().lastName("Superman").build();
    private final String normalisedNino = "AB554466B";

    @Test
    void givenAChangeInAppointee_shouldNotUnsubscribeAppointeeOrRep() {

        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder().name(name).build())
                .appellant(Appellant.builder().name(name)
                    .appointee(Appointee.builder().name(name).build())
                    .build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .subscribeSms("No")
                    .subscribeEmail("No")
                    .wantSmsNotifications("No")
                    .email("harry.potter@mail.com")
                    .build())
                .appointeeSubscription(Subscription.builder()
                    .email("appointee.new@email.com")
                    .subscribeEmail("No")
                    .wantSmsNotifications("No")
                    .build())
                .build())
            .build();

        SscsCaseData existingCase = gapsCaseData.toBuilder()
            .appeal(gapsCaseData.getAppeal().toBuilder()
                .appellant(Appellant.builder().name(name)
                    .appointee(Appointee.builder().name(newName).build()).build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .subscribeSms("Yes")
                    .mobile("0777")
                    .subscribeEmail("Yes")
                    .wantSmsNotifications("Yes")
                    .email("harry.potter@mail.com")
                    .build())
                .appointeeSubscription(Subscription.builder()
                    .subscribeSms("Yes")
                    .wantSmsNotifications("Yes")
                    .mobile("0777")
                    .email("appointee.old@email.com")
                    .subscribeEmail("Yes")
                    .build())
                .build()
            ).build();

        final Subscription expectedRepSubscription = Subscription.builder()
            .email("harry.potter@mail.com")
            .subscribeSms("Yes")
            .mobile("0777")
            .wantSmsNotifications("Yes")
            .subscribeEmail("Yes")
            .build();

        final Subscription expectedAppointeeSubscription = Subscription.builder()
            .email("appointee.old@email.com")
            .subscribeSms("Yes")
            .wantSmsNotifications("Yes")
            .mobile("0777")
            .subscribeEmail("Yes")
            .build();

        boolean isUpdated = updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCase);
        assertThat(isUpdated).isTrue();
        assertThat(existingCase.getAppeal().getAppellant().getAppointee().getName()).isEqualTo(newName);
        assertThat(existingCase.getSubscriptions().getRepresentativeSubscription()).isEqualTo(expectedRepSubscription);
        assertThat(existingCase.getSubscriptions().getAppointeeSubscription()).isEqualTo(expectedAppointeeSubscription);
        assertThat(existingCase.getSubscriptions().getAppellantSubscription()).isNull();
    }

    @Test
    void givenAChangeInAppellant_shouldNotUnsubscribeAppellantOrRep() {

        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder().name(name).build())
                .appellant(Appellant.builder().name(newName).build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .subscribeSms("No")
                    .subscribeEmail("No")
                    .wantSmsNotifications("No")
                    .email("harry.potter@mail.com")
                    .build())
                .appellantSubscription(Subscription.builder()
                    .email("appellant.new@email.com")
                    .wantSmsNotifications("No")
                    .subscribeEmail("No")
                    .build())
                .build())
            .build();

        SscsCaseData existingCase = gapsCaseData.toBuilder()
            .appeal(gapsCaseData.getAppeal().toBuilder()
                .appellant(Appellant.builder().name(name).build()).build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .subscribeSms("Yes")
                    .mobile("0777")
                    .subscribeEmail("Yes")
                    .wantSmsNotifications("Yes")
                    .email("harry.potter@mail.com")
                    .build())
                .appellantSubscription(Subscription.builder()
                    .email("appellant.old@email.com")
                    .subscribeEmail("Yes")
                    .wantSmsNotifications("Yes")
                    .subscribeSms("Yes")
                    .mobile("0777")
                    .build())
                .build()
            ).build();

        final Subscription expectedRepSubscription = Subscription.builder()
            .email("harry.potter@mail.com")
            .subscribeSms("Yes")
            .wantSmsNotifications("Yes")
            .mobile("0777")
            .subscribeEmail("Yes")
            .build();

        final Subscription expectedAppointeeSubscription = Subscription.builder()
            .email("appellant.old@email.com")
            .subscribeSms("Yes")
            .wantSmsNotifications("Yes")
            .mobile("0777")
            .subscribeEmail("Yes")
            .build();

        boolean isUpdated = updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCase);
        assertThat(isUpdated).isTrue();
        assertThat(existingCase.getAppeal().getAppellant().getName()).isEqualTo(name);
        assertThat(existingCase.getSubscriptions().getRepresentativeSubscription()).isEqualTo(expectedRepSubscription);
        assertThat(existingCase.getSubscriptions().getAppellantSubscription()).isEqualTo(expectedAppointeeSubscription);
        assertThat(existingCase.getSubscriptions().getAppointeeSubscription()).isNull();
    }

    @Test
    void givenAppellantUpdatesInGapsData_shouldNotOverwriteSubscriptions() throws Exception {
        gapsCaseData = CcdCasesSenderTest.buildTestCaseDataWithEventAndEvidence();
        Subscriptions subscription = Subscriptions.builder()
            .appellantSubscription(Subscription.builder()
                .tya("001")
                .build())
            .build();
        gapsCaseData.setSubscriptions(subscription);
        gapsCaseData.setAppeal(CcdCasesSenderTest.buildAppeal());

        existingCaseDetails = getSscsCaseDetails(CASE_DETAILS_WITH_SUBSCRIPTIONS_JSON);

        updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());


        Subscriptions subscriptions = existingCaseDetails.getData().getSubscriptions();

        assertThat(subscriptions).isNotNull();

        assertThat(subscriptions.getAppellantSubscription().getTya()).isEqualTo("abcde12345");
    }

    @ParameterizedTest
    @MethodSource("generateScenariosWhenExistingCcdAppellantIsNullOrEmpty")
    void givenWeHaveToUpdateTheExistingCcdAppealDataAndGivenTheExistingAppellantIsNullOrEmpty_shouldUpdate(
        SscsCaseData existingCcdCaseData) {
        GapsAppellantData gapsAppellantData = new UpdateCcdAppellantDataTestHelper.GapsAppellantData(
            "first-name", "last-name", "email@email.com", "AB46575S");

        Appellant appellant = Appellant.builder()
            .name(Name.builder()
                .firstName(gapsAppellantData.firstName)
                .lastName(gapsAppellantData.lastName)
                .title("Mr")
                .build())
            .contact(Contact.builder()
                .email(gapsAppellantData.email)
                .build())
            .identity(Identity.builder()
                .nino(gapsAppellantData.nino)
                .build())
            .build();

        gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(appellant)
                .build())
            .build();

        boolean updateData = updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCcdCaseData);

        assertThat(updateData).isTrue();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getName()).isNull();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getContact().getEmail())
            .isEqualTo(gapsAppellantData.email);
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(gapsAppellantData.nino);
    }

    private static Stream<Arguments> generateScenariosWhenExistingCcdAppellantIsNullOrEmpty() throws IOException {
        SscsCaseDetails existingCaseDetailsWithNullFields =
            getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetailsWithNullFields.getData().getAppeal().setAppellant(null);

        SscsCaseDetails existingCaseDetailsWithEmptyFields =
            getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetailsWithEmptyFields.getData().getAppeal().setAppellant(Appellant.builder().build());

        return Stream.of(
            Arguments.of(existingCaseDetailsWithEmptyFields.getData()),
            Arguments.of(existingCaseDetailsWithNullFields.getData())
        );
    }


    @ParameterizedTest
    @MethodSource("generateScenariosWhenGapsAppellantIsNullOrEmpty")
    void givenWeHaveToUpdateTheExistingCcdAppealDataAndGivenTheGapsAppellantIsNullOrEmpty_shouldNotUpdate(
        SscsCaseData gapsCaseData) throws IOException {

        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        UpdateCcdAppellantDataTestHelper.ExistingCcdAppellantData existingCcdAppellantData =
            new UpdateCcdAppellantDataTestHelper.ExistingCcdAppellantData(
                "existingFirstName", "existingLastName", "existingCaseEmail@email.com",
                "CA 36 98 74 A");
        existingCaseDetails.getData().getAppeal().getAppellant().getContact()
            .setEmail(existingCcdAppellantData.email);
        existingCaseDetails.getData().getAppeal().getAppellant().getName()
            .setFirstName(existingCcdAppellantData.firstName);
        existingCaseDetails.getData().getAppeal().getAppellant().getName()
            .setLastName(existingCcdAppellantData.lastName);
        existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().setNino(existingCcdAppellantData.nino);

        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isFalse();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getFirstName())
            .isEqualTo(existingCcdAppellantData.firstName);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getLastName())
            .isEqualTo(existingCcdAppellantData.lastName);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getContact().getEmail())
            .isEqualTo(existingCcdAppellantData.email);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(existingCcdAppellantData.nino);
    }

    private static Stream<Arguments> generateScenariosWhenGapsAppellantIsNullOrEmpty() {
        SscsCaseData gapsCaseDataWithNullAppellant = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(null)
                .build())
            .build();

        SscsCaseData gapsCaseDataWithEmptyAppellant = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(Appellant.builder().build())
                .build())
            .build();

        return Stream.of(
            Arguments.of(gapsCaseDataWithNullAppellant),
            Arguments.of(gapsCaseDataWithEmptyAppellant)
        );
    }

    @Test
    void givenWeHaveToUpdateTheExistingCcdAppealDataAndGivenTheExistingAppellantIsNull_shouldUpdate() {
        GapsAppellantData gapsAppellantData = new UpdateCcdAppellantDataTestHelper.GapsAppellantData(
            "first-name", "last-name", "email@email.com", "AB46575S");

        Appellant appellant = Appellant.builder()
            .name(Name.builder()
                .firstName(gapsAppellantData.firstName)
                .lastName(gapsAppellantData.lastName)
                .title("Mr")
                .build())
            .contact(Contact.builder()
                .email(gapsAppellantData.email)
                .build())
            .identity(Identity.builder()
                .nino(gapsAppellantData.nino)
                .build())
            .appointee(Appointee.builder()
                .name(Name.builder().firstName("Ap").lastName("pointee").build())
                .contact(Contact.builder().email("test@test.com").build())
                .build())
            .isAppointee("No")
            .isAddressSameAsAppointee("Yes")
            .confidentialityRequired(YesNo.NO)
            .role(Role.builder().build())
            .build();

        gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(appellant)
                .build())
            .build();
        SscsCaseData existingCcdCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(null)
                .build())
            .build();
        boolean updateData = updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCcdCaseData);

        assertThat(updateData).isTrue();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getName()).isNull();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getContact().getEmail())
            .isEqualTo(gapsAppellantData.email);
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(gapsAppellantData.nino);
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getAppointee()).isNotNull();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getAppointee().getContact()).isNotNull();
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getAppointee().getContact().getEmail())
            .isEqualTo("test@test.com");
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getIsAppointee()).isEqualTo("No");
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getIsAddressSameAsAppointee()).isEqualTo("Yes");
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getConfidentialityRequired()).isEqualTo(YesNo.NO);
        assertThat(existingCcdCaseData.getAppeal().getAppellant().getRole()).isNotNull();
    }

    @Test
    void shouldUpdateAppointeeWhenThereIsNoExistingAppointee() throws Exception {
        Appellant appellant = Appellant.builder()
            .name(Name.builder().build())
            .contact(Contact.builder().build())
            .identity(Identity.builder()
                .nino(normalisedNino)
                .build())
            .isAppointee("Yes")
            .appointee(Appointee.builder()
                .name(Name.builder().firstName("F").lastName("L").build())
                .contact(Contact.builder().build())
                .identity(Identity.builder().build())
                .address(Address.builder().build())
                .build())
            .build();
        gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(appellant)
                .build())
            .build();

        gapsCaseData.getAppeal().setAppellant(appellant);
        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isTrue();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIsAppointee()).isEqualTo("Yes");
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee().getContact())
            .isEqualTo(appellant.getAppointee().getContact());
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee().getIdentity())
            .isEqualTo(appellant.getAppointee().getIdentity());
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee().getAddress())
            .isEqualTo(appellant.getAppointee().getAddress());
    }

    @Test
    void shouldNotpdateAppointeeNameWhenThereIsNoExistingAppointee() throws Exception {
        Appellant appellant = Appellant.builder()
            .name(Name.builder().build())
            .contact(Contact.builder().build())
            .identity(Identity.builder()
                .nino(normalisedNino)
                .build())
            .isAppointee("Yes")
            .appointee(Appointee.builder()
                .name(Name.builder().firstName("F").lastName("L").build())
                .contact(Contact.builder().build())
                .identity(Identity.builder().build())
                .address(Address.builder().build())
                .build())
            .build();
        gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(appellant)
                .build())
            .build();

        gapsCaseData.getAppeal().setAppellant(appellant);
        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetails.getData().getAppeal().getAppellant().setAppointee(
            Appointee.builder()
                .name(Name.builder().firstName("").lastName("").build()).build());
        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isTrue();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIsAppointee()).isEqualTo("Yes");
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee().getName().getFirstName())
            .isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee().getName().getLastName())
            .isEmpty();
    }

    @Test
    void givenAppellantNinoUpdatesInGapsData_shouldCompareExistingCcdNinoAndReturnUpdateTrue() throws Exception {
        Appellant appellant = Appellant.builder()
                .name(Name.builder().build())
                .contact(Contact.builder().build())
                .identity(Identity.builder()
                        .nino(normalisedNino)
                        .build())
                .build();
        gapsCaseData = SscsCaseData.builder()
                .appeal(Appeal.builder()
                        .appellant(appellant)
                        .build())
                .build();

        gapsCaseData.getAppeal().setAppellant(appellant);

        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setFirstName("");
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setLastName("");
        existingCaseDetails.getData().getAppeal().getAppellant().getContact().setEmail("");
        String deNormalisedNino = "AB 55 44 66 B";
        existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().setNino(deNormalisedNino);

        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isTrue();

        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getFirstName()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getLastName()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getContact().getEmail()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(normalisedNino);
    }

    @Test
    void givenAppellantNinoUpdatesInGapsData_shouldCompareExistingCcdNinoAndGenratedNionThenReturnUpdateFalse()
            throws Exception {
        Appellant appellant = Appellant.builder()
                .name(Name.builder().build())
                .contact(Contact.builder().build())
                .identity(Identity.builder()
                        .nino(normalisedNino)
                        .build())
                .build();
        gapsCaseData = SscsCaseData.builder()
                .appeal(Appeal.builder()
                        .appellant(appellant)
                        .build())
                .build();

        gapsCaseData.getAppeal().setAppellant(appellant);

        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setFirstName("");
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setLastName("");
        existingCaseDetails.getData().getAppeal().getAppellant().getContact().setEmail("");
        existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().setNino(normalisedNino);

        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isFalse();

        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getFirstName()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getLastName()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getContact().getEmail()).isEmpty();
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(normalisedNino);
    }

    @ParameterizedTest
    @MethodSource("generateUpdateCaseDataScenarios")
    void givenAppellantUpdatesInGapsData_shouldUpdateExistingCcdAppellantData(
        UpdateCcdAppellantDataTestHelper.GapsAndCcdDataUpdateScenario gapsAndCcdDataUpdateScenario,
        boolean expectedUpdateData) throws Exception {

        Appellant appellant = Appellant.builder()
            .name(Name.builder()
                .firstName(gapsAndCcdDataUpdateScenario.gapsAppellantData.firstName)
                .lastName(gapsAndCcdDataUpdateScenario.gapsAppellantData.lastName)
                .title("Mr")
                .build())
            .contact(Contact.builder()
                .email(gapsAndCcdDataUpdateScenario.gapsAppellantData.email)
                .mobile(gapsAndCcdDataUpdateScenario.gapsAppellantData.mobile)
                .phone(gapsAndCcdDataUpdateScenario.gapsAppellantData.phone)
                .build())
            .identity(Identity.builder()
                .nino(gapsAndCcdDataUpdateScenario.gapsAppellantData.nino)
                .build())
            .appointee(gapsAndCcdDataUpdateScenario.gapsAppellantData.appointee)
            .isAppointee("Yes")
            .build();

        gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .appellant(appellant)
                .build())
            .build();

        gapsCaseData.getAppeal().setAppellant(appellant);

        existingCaseDetails = getSscsCaseDetails(CcdCasesSenderTest.CASE_DETAILS_JSON);
        existingCaseDetails.getData().getAppeal().getAppellant().getContact().setEmail(
            gapsAndCcdDataUpdateScenario.existingCcdAppellantData.email);
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setFirstName(
            gapsAndCcdDataUpdateScenario.existingCcdAppellantData.firstName);
        existingCaseDetails.getData().getAppeal().getAppellant().getName().setLastName(
            gapsAndCcdDataUpdateScenario.existingCcdAppellantData.lastName);
        existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().setNino(
            gapsAndCcdDataUpdateScenario.existingCcdAppellantData.nino);
        existingCaseDetails.getData().getAppeal().getAppellant().setAppointee(
            gapsAndCcdDataUpdateScenario.existingCcdAppellantData.appointee);
        existingCaseDetails.getData().getAppeal().getAppellant().setIsAppointee("Yes");

        boolean updateData =
            updateCcdAppellantData.updateCcdAppellantData(gapsCaseData, existingCaseDetails.getData());

        assertThat(updateData).isEqualTo(expectedUpdateData);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getFirstName())
            .isEqualTo(gapsAndCcdDataUpdateScenario.expectedExistingCcdAppellantName.firstName);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getName().getLastName())
            .isEqualTo(gapsAndCcdDataUpdateScenario.expectedExistingCcdAppellantName.lastName);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getContact().getEmail())
            .isEqualTo(gapsAndCcdDataUpdateScenario.expectedExistingCcdAppellantName.email);
        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIdentity().getNino())
            .isEqualTo(gapsAndCcdDataUpdateScenario.expectedExistingCcdAppellantName.nino);

        assertThat(gapsAndCcdDataUpdateScenario.expectedExistingCcdAppellantName.appointee)
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(existingCaseDetails.getData().getAppeal().getAppellant().getAppointee());

        assertThat(existingCaseDetails.getData().getAppeal().getAppellant().getIsAppointee()).isEqualTo("Yes");
    }

    private static Stream<Arguments> generateUpdateCaseDataScenarios() {
        return Stream.of(
            Arguments.of(updateCcdDataWhenThereAreGapsDataUpdatesHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataUpdatesWithEmptyFields(), false),
            Arguments.of(updateCcdDataWhenThereAreGapsDataUpdatesWithNullFields(), false),
            Arguments.of(updateCcdDataWhenThereAreExistingCcdDataUpdatesWithEmptyFields(), true),
            Arguments.of(updateCcdDataWhenThereAreExistingCcdDataUpdatesWithNullFields(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataUpdatesWithNewAppointeeHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithNewAppointeeContactHappyPaths(), true),
            Arguments.of(updateCcdDataNoWhenThereAreGapsDataWithNewAppointeeNameHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithNewAppointeeIdentityHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedMobileHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedPhoneHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeNinoHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeEmailHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeMobileHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeePhoneHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeFirstNameHappyPaths(), true),
            Arguments.of(updateCcdDataWhenThereAreGapsDataWithUpdatedAppointeeLastNameHappyPaths(), true)
        );
    }
}
