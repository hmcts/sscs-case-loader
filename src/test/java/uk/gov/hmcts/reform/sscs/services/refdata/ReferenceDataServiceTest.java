package uk.gov.hmcts.reform.sscs.services.refdata;

import static com.google.common.collect.Maps.newHashMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.refdata.RefDataRepository;
import uk.gov.hmcts.reform.sscs.refdata.domain.RefKey;
import uk.gov.hmcts.reform.sscs.refdata.domain.RefKeyField;
import uk.gov.hmcts.reform.sscs.service.VenueDataLoader;

@ExtendWith(MockitoExtension.class)
class ReferenceDataServiceTest {

    @Mock
    private VenueDataLoader venueDataLoader;

    @Mock
    private RefDataRepository refDataRepo;

    private ReferenceDataService referenceDataService;

    private VenueDetails venueDetails;

    @BeforeEach
    void setUp() {
        Map<String, VenueDetails> venueMap = newHashMap();
        venueDetails = VenueDetails.builder().build();
        venueMap.put("123", venueDetails);
        when(venueDataLoader.getVenueDetailsMap()).thenReturn(venueMap);

        referenceDataService = new ReferenceDataService(venueDataLoader);
    }

    @Test
    void givenBenefitTypeIsNotFound_ReturnErr() {
        when(refDataRepo.find(RefKey.CASE_CODE, "1", RefKeyField.BEN_ASSESS_TYPE_ID)).thenReturn("123");
        when(refDataRepo.find(RefKey.BEN_ASSESS_TYPE, "123", RefKeyField.BAT_CODE)).thenReturn("007");
        when(refDataRepo.find(eq(RefKey.BAT_CODE_MAP), anyString(), eq(RefKeyField.BENEFIT_DESC)))
            .thenThrow(new RuntimeException());
        referenceDataService.setRefDataRepo(refDataRepo);
        assertThat(referenceDataService.getBenefitType("1")).isEqualTo("ERR");
    }

    @Test
    void shouldReturnVenueGivenId() {
        assertThat(referenceDataService.getVenueDetails("123")).isEqualTo(venueDetails);
    }

    @Test
    void shouldReturnBenefitTypeGivenCaseCodeId() {
        when(refDataRepo.find(RefKey.CASE_CODE, "1", RefKeyField.BEN_ASSESS_TYPE_ID)).thenReturn("123");
        when(refDataRepo.find(RefKey.BEN_ASSESS_TYPE, "123", RefKeyField.BAT_CODE)).thenReturn("007");
        when(refDataRepo.find(RefKey.BAT_CODE_MAP, "007", RefKeyField.BENEFIT_DESC)).thenReturn("POP");

        referenceDataService.setRefDataRepo(refDataRepo);

        assertThat(referenceDataService.getBenefitType("1")).isEqualTo("POP");
    }

    @Test
    void shouldReturnEvidenceTypeGivenTypeOfEvidenceId() {
        when(refDataRepo.find(RefKey.FUR_EVID_TYPE, "1", RefKeyField.FET_DESC)).thenReturn("Medical Evidence");

        referenceDataService.setRefDataRepo(refDataRepo);

        assertThat(referenceDataService.getEvidenceType("1")).isEqualTo("Medical Evidence");
    }

    @Test
    void shouldReturnRoleTypeGivenRoleId() {
        when(refDataRepo.find(RefKey.PTTP_ROLE, "1", RefKeyField.PTR_DESC)).thenReturn("Appellant");

        referenceDataService.setRefDataRepo(refDataRepo);

        assertThat(referenceDataService.getRoleType("1")).isEqualTo("Appellant");
    }

    @Test
    void shouldReturnTbtCodeForGivenTribunalTypeId() {
        when(refDataRepo.find(RefKey.TRIBUNAL_TYPE, "1", RefKeyField.TBT_CODE)).thenReturn("P");

        referenceDataService.setRefDataRepo(refDataRepo);

        assertThat(referenceDataService.getTbtCode("1")).isEqualTo("P");
    }
}
