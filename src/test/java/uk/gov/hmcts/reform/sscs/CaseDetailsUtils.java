package uk.gov.hmcts.reform.sscs;

import static uk.gov.hmcts.reform.sscs.TestObjectMappers.jsonMapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import lombok.experimental.UtilityClass;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.SscsCcdConvertService;

@UtilityClass
public final class CaseDetailsUtils {

    public static SscsCaseDetails getSscsCaseDetails(String caseDetails) throws IOException {
        SscsCcdConvertService sscsCcdConvertService = new SscsCcdConvertService();
        InputStream resourceAsStream = CaseDetailsUtils.class.getClassLoader().getResourceAsStream(caseDetails);
        ObjectMapper mapper = jsonMapper();
        return sscsCcdConvertService.getCaseDetails((CaseDetails) mapper.readerFor(CaseDetails.class)
            .readValue(resourceAsStream));
    }

}
