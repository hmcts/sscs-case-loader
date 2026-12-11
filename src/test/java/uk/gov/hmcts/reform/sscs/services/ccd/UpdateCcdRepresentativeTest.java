package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.Address;
import uk.gov.hmcts.reform.sscs.ccd.domain.Appeal;
import uk.gov.hmcts.reform.sscs.ccd.domain.Contact;
import uk.gov.hmcts.reform.sscs.ccd.domain.Name;
import uk.gov.hmcts.reform.sscs.ccd.domain.Representative;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.ccd.domain.Subscription;
import uk.gov.hmcts.reform.sscs.ccd.domain.Subscriptions;

class UpdateCcdRepresentativeTest {
    private static final String YES = "Yes";
    private static final String NO = "No";
    private static final String ABCDEFGH_1 = "abcdefgh1";
    private static final String ABCDEFGH_2 = "ABCDEFGH2";

    @Test
    void givenARepChangeFromNullRep_willChangeDataAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .name(Name.builder()
                        .lastName("Potter")
                        .build())
                    .hasRepresentative(YES)
                    .build()
                ).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder().build()).build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);
        assertThat(hasDataChanged).as("data has changed from a null rep").isTrue();
        assertThat(existingCaseData.getAppeal().getRep().getName()).isNull();
        assertThat(existingCaseData.getAppeal().getRep()).isNotEqualTo(gapsCaseData.getAppeal().getRep());
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription()).isNotNull();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isEmailSubscribed()).isFalse();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isSmsSubscribed()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "Potter,Superman",
        "Potter,''",
        "'',Superman"
    })
    void givenARepNameChange_willNotChangeDataAndReturnTrue(String gapsSurname, String existingSurname) {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName(gapsSurname).build())
                        .hasRepresentative(YES).build()
                ).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName(existingSurname).build())
                    .hasRepresentative(YES).build()
            ).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).as("rep name has not changed").isTrue();
        assertThat(existingCaseData.getAppeal().getRep().getHasRepresentative()).isEqualTo(YES);
        assertThat(existingCaseData.getAppeal().getRep().getName().getLastName()).isEqualTo(existingSurname);
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription()).isNotNull();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isEmailSubscribed()).isFalse();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isSmsSubscribed()).isFalse();
    }

    @Test
    void givenARepNameChangeWhenExistingNameIsNull_willChangeDataAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .hasRepresentative(YES).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                    Subscription.builder().tya(ABCDEFGH_1).email("harry@potter.com").subscribeEmail(NO)
                            .subscribeSms(NO).build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(null).build()
            ).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).as("rep name has not changed").isTrue();
        assertThat(existingCaseData.getAppeal().getRep().getHasRepresentative()).isEqualTo("No");
        assertThat(existingCaseData.getAppeal().getRep().getName()).isNull();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription()).isNotNull();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isEmailSubscribed()).isFalse();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().isSmsSubscribed()).isFalse();
    }

    @Test
    void givenARepContactChange_willChangeDataButKeepExistingTyaAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .hasRepresentative(YES)
                        .contact(Contact.builder().email("harry@potter.com").build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                Subscription.builder().tya(ABCDEFGH_1).email("harry@potter.com").subscribeEmail(NO)
                        .subscribeSms(NO).build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .hasRepresentative(YES)
                        .contact(Contact.builder().email("harry.potter@wizards.com").build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                Subscription.builder().tya(ABCDEFGH_2).email("harry.potter@wizards.com").subscribeEmail(NO)
                        .subscribeSms(NO).build()).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);
        assertThat(hasDataChanged).as("rep contact has changed").isTrue();
        assertThat(existingCaseData.getAppeal().getRep())
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(gapsCaseData.getAppeal().getRep());
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getTya()).isEqualTo(ABCDEFGH_2);
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getEmail())
            .isEqualTo("harry.potter@wizards.com");
    }

    @Test
    void givenARepContactChangeWhenExistingContactIsNull_willChangeDataButKeepExistingTyaAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .contact(Contact.builder().email("harry@potter.com").build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                Subscription.builder().tya(ABCDEFGH_1).email("harry@potter.com").subscribeEmail(NO)
                    .subscribeSms(NO).build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Potter").build())
                    .contact(null).build()
            ).build())
                .subscriptions(Subscriptions.builder().representativeSubscription(
                        Subscription.builder().tya(ABCDEFGH_2).email("harry.potter@wizards.com").subscribeEmail(NO)
                                .subscribeSms(NO).build()).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);
        assertThat(hasDataChanged).as("rep contact has changed").isTrue();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getTya()).isEqualTo(ABCDEFGH_2);
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getEmail())
            .isEqualTo("harry.potter@wizards.com");

    }

    @Test
    void givenARepInvalidUkMobile_willNotChangeExistingMobileAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .hasRepresentative(YES)
                        .contact(Contact.builder().email("harry@potter.com").mobile("INVALID")
                            .build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                Subscription.builder().email("harry@potter.com").subscribeEmail(NO).wantSmsNotifications(NO)
                    .subscribeSms(NO).build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Potter").build())
                    .hasRepresentative(YES)
                    .contact(Contact.builder().mobile("07123456789").build()).build()
            ).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);
        assertThat(hasDataChanged).as("rep contact has changed").isTrue();

        SscsCaseData expectedExistingRepsData = gapsCaseData.toBuilder().build();
        expectedExistingRepsData.getAppeal().getRep().getContact().setMobile("07123456789");
        assertThat(existingCaseData.getAppeal().getRep())
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(gapsCaseData.getAppeal().getRep());

        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription())
            .isEqualTo(gapsCaseData.getSubscriptions().getRepresentativeSubscription());
    }

    @Test
    void givenARepValidUkMobile_willChangeExistingMobileAndReturnTrue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .hasRepresentative(YES)
                        .contact(Contact.builder().email("harry@potter.com").mobile("07111111111")
                            .build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(
                Subscription.builder().email("harry@potter.com").subscribeEmail(NO)
                    .wantSmsNotifications(NO)
                    .subscribeSms(NO).build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Potter").build())
                    .hasRepresentative(YES)
                    .contact(Contact.builder().mobile("07123456789").build()).build()
            ).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);
        assertThat(hasDataChanged).as("rep contact has changed").isTrue();
        assertThat(existingCaseData.getAppeal().getRep())
            .usingRecursiveComparison()
            .ignoringFields("id")
            .isEqualTo(gapsCaseData.getAppeal().getRep());

        assertThat(existingCaseData.getAppeal().getRep().getContact().getMobile())
            .isEqualTo(gapsCaseData.getAppeal().getRep().getContact().getMobile());

        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription())
            .isEqualTo(gapsCaseData.getSubscriptions().getRepresentativeSubscription());
    }

    @Test
    void givenNoRepChange_willReturnFalseAndNotModifyData() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build())
                        .contact(Contact.builder().email("harry@potter.com").build()).build()
                ).build())
            .build();

        SscsCaseData existingCaseData = gapsCaseData.toBuilder().build();
        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).isFalse();
        assertThat(existingCaseData)
            .usingRecursiveComparison()
            .ignoringFields("jointParty")
            .isEqualTo(gapsCaseData);
    }

    @Test
    void givenNullRepChangeWithoutSubscription_willReturnFalseAndNotModifyData() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder().build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Potter").build()).hasRepresentative(YES).build()
            ).build())
            .build();
        SscsCaseData originalExistingCaseData = existingCaseData.toBuilder().build();
        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).isFalse();
        assertThat(existingCaseData)
            .usingRecursiveComparison()
            .ignoringFields("jointParty")
            .isEqualTo(originalExistingCaseData);
    }

    @Test
    void givenNullRepChangeWhenHadRepSubscription_willReturnFalseAndNotModifyData() {
        SscsCaseData newCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder().build())
            .build();

        SscsCaseData ccdCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .name(Name.builder()
                        .lastName("Potter")
                        .build())
                    .build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .wantSmsNotifications(YES)
                    .subscribeEmail(YES)
                    .email("test@test.com")
                    .subscribeSms(YES)
                    .mobile("07811111111")
                    .build())
                .build())
            .build();
        SscsCaseData expectedCaseData = ccdCaseData.toBuilder()
            .subscriptions(
                Subscriptions.builder()
                    .representativeSubscription(
                        Subscription.builder()
                            .wantSmsNotifications(NO)
                            .subscribeEmail(NO)
                            .email("")
                            .subscribeSms(NO)
                            .mobile("")
                            .build()
                    )
                    .build()
            )
            .build();
        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(newCaseData, ccdCaseData);

        assertThat(hasDataChanged).isTrue();
        assertThat(ccdCaseData)
            .usingRecursiveComparison()
            .ignoringFields("jointParty")
            .isEqualTo(expectedCaseData);
    }

    @Test
    void givenNullAppeal_willReturnFalseAndNotModifyData() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Potter").build()).build()
            ).build())
            .build();
        SscsCaseData originalExistingCaseData = existingCaseData.toBuilder().build();
        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).isFalse();
        assertThat(existingCaseData)
            .usingRecursiveComparison()
            .ignoringFields("jointParty")
            .isEqualTo(originalExistingCaseData);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Yes", "No"})
    void givenARepChange_willKeepExistingEmailAndSmsSubscriptions(String subscribed) {
        String oppositeOfSubscribed = YES.equals(subscribed) ? NO : YES;
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(
                    Representative.builder().name(Name.builder().lastName("Potter").build()).build()
                ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(Subscription.builder()
                .subscribeSms(oppositeOfSubscribed)
                .subscribeEmail(oppositeOfSubscribed)
                .wantSmsNotifications(oppositeOfSubscribed)
                .mobile("07123456700")
                .email("update@email.com")
                .build()).build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder().appeal(Appeal.builder()
            .rep(
                Representative.builder().name(Name.builder().lastName("Superman").build()).build()
            ).build())
            .subscriptions(Subscriptions.builder().representativeSubscription(Subscription.builder()
                .subscribeSms(subscribed)
                .subscribeEmail(subscribed)
                .wantSmsNotifications(subscribed)
                .mobile("07123456711")
                .email("rep@mail.com")
                .build()).build())
            .build();

        boolean hasDataChanged = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(hasDataChanged).as("representative has changed").isTrue();
        Subscription updatedRepSubscription = existingCaseData.getSubscriptions().getRepresentativeSubscription();
        assertThat(updatedRepSubscription.getSubscribeEmail()).isEqualTo(subscribed);
        assertThat(updatedRepSubscription.getSubscribeSms()).isEqualTo(subscribed);
        assertThat(updatedRepSubscription.getEmail()).isEqualTo("rep@mail.com");
        assertThat(updatedRepSubscription.getMobile()).isEqualTo("07123456700");
    }

    @ParameterizedTest
    @MethodSource("generateEdgeScenariosForGapsRepsData")
    void givenSomeDataInTheGapsRepsIsNullOrEmpty_shouldNotOverwriteExistingRepsDetails(
        SscsCaseData gapsCaseData) {

        SscsCaseData existingCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .contact(Contact.builder()
                        .mobile("0770")
                        .build())
                    .name(Name.builder()
                        .firstName("Potter")
                        .build())
                    .address(Address.builder()
                        .town("London")
                        .build())
                    .build())
                .build())
            .build();

        boolean actualUpdateRep = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(actualUpdateRep).isTrue();
        assertThat(existingCaseData.getAppeal().getRep().getContact().getMobile()).isEqualTo("0770");
        assertThat(existingCaseData.getAppeal().getRep().getName().getFirstName()).isEqualTo("Potter");
        assertThat(existingCaseData.getAppeal().getRep().getAddress().getTown()).isEqualTo("London");
    }

    private static Stream<Arguments> generateEdgeScenariosForGapsRepsData() {
        SscsCaseData gapsCaseDataWithNullData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder().build())
                .build())
            .build();

        SscsCaseData gapsCaseDataWithNullMobile = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .contact(Contact.builder()
                        .build())
                    .build())
                .build())
            .build();

        return Stream.of(
            Arguments.of(gapsCaseDataWithNullData),
            Arguments.of(gapsCaseDataWithNullMobile)
        );
    }

    @Test
    void givenInvalidMobileNumberInGapsRepsSubscription_shouldNotOverwriteMobileInExistingRepsSubscription() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .name(Name.builder()
                        .lastName("Potter")
                        .build())
                    .contact(Contact.builder()
                        .email("harry@potter.com")
                        .mobile("INVALID")
                        .build())
                    .build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .mobile("INVALID")
                    .subscribeSms(YES)
                    .build())
                .build())
            .build();

        SscsCaseData existingCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .rep(Representative.builder()
                    .name(Name.builder()
                        .lastName("Potter")
                        .build())
                    .contact(Contact.builder()
                        .mobile("07123456789")
                        .build())
                    .build())
                .build())
            .subscriptions(Subscriptions.builder()
                .representativeSubscription(Subscription.builder()
                    .mobile("07123456789")
                    .subscribeSms(NO)
                    .build())
                .build())
            .build();

        boolean actualUpdateRep = UpdateCcdRepresentative.updateCcdRepresentative(gapsCaseData, existingCaseData);

        assertThat(actualUpdateRep).isTrue();
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getMobile())
            .isEqualTo("07123456789");
        assertThat(existingCaseData.getSubscriptions().getRepresentativeSubscription().getSubscribeSms()).isEqualTo(NO);
    }
}
