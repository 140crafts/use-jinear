package co.jinear.core.service.google;

import co.jinear.core.converter.google.GenerateUserConsentUrlVoToUrlConverter;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.vo.google.AttachAccountStateParameters;
import co.jinear.core.model.vo.google.GenerateUserConsentUrlVo;
import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleRedirectInfoService {

    private final GenerateUserConsentUrlVoToUrlConverter generateUserConsentUrlVoToUrlConverter;
    private final Gson gson;

    public String retrieveLoginUrl(String stateToken) {
        AttachAccountStateParameters attachAccountStateParameters = new AttachAccountStateParameters();
        attachAccountStateParameters.setStateToken(stateToken);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = new GenerateUserConsentUrlVo();
        generateUserConsentUrlVo.setUserConsentPurposeType(UserConsentPurposeType.LOGIN);
        generateUserConsentUrlVo.setIncludeEmailScopes(Boolean.FALSE);
        generateUserConsentUrlVo.setIncludeCalendarScopes(Boolean.FALSE);
        generateUserConsentUrlVo.setState(gson.toJson(attachAccountStateParameters));
        return generateUserConsentUrlVoToUrlConverter.convert(generateUserConsentUrlVo);
    }

    public String retrieveMobileLoginUrl(String csrf) {
        AttachAccountStateParameters attachAccountStateParameters = new AttachAccountStateParameters();
        attachAccountStateParameters.setAppLogin(Boolean.TRUE);
        attachAccountStateParameters.setCsrf(csrf);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = new GenerateUserConsentUrlVo();
        generateUserConsentUrlVo.setUserConsentPurposeType(UserConsentPurposeType.LOGIN);
        generateUserConsentUrlVo.setIncludeEmailScopes(Boolean.FALSE);
        generateUserConsentUrlVo.setIncludeCalendarScopes(Boolean.FALSE);
        generateUserConsentUrlVo.setState(gson.toJson(attachAccountStateParameters));
        return generateUserConsentUrlVoToUrlConverter.convert(generateUserConsentUrlVo);
    }

    public String retrieveAttachMailUrl(String workspaceId, String stateToken) {
        AttachAccountStateParameters attachAccountStateParameters = new AttachAccountStateParameters();
        attachAccountStateParameters.setWorkspaceId(workspaceId);
        attachAccountStateParameters.setStateToken(stateToken);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = new GenerateUserConsentUrlVo();
        generateUserConsentUrlVo.setUserConsentPurposeType(UserConsentPurposeType.ATTACH_MAIL);
        generateUserConsentUrlVo.setIncludeEmailScopes(Boolean.TRUE);
        generateUserConsentUrlVo.setIncludeCalendarScopes(Boolean.TRUE);
        generateUserConsentUrlVo.setState(gson.toJson(attachAccountStateParameters));
        return generateUserConsentUrlVoToUrlConverter.convert(generateUserConsentUrlVo);
    }

    public String retrieveAttachCalendarUrl(String workspaceId, String stateToken) {
        AttachAccountStateParameters attachAccountStateParameters = new AttachAccountStateParameters();
        attachAccountStateParameters.setWorkspaceId(workspaceId);
        attachAccountStateParameters.setStateToken(stateToken);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = new GenerateUserConsentUrlVo();
        generateUserConsentUrlVo.setUserConsentPurposeType(UserConsentPurposeType.ATTACH_CALENDAR);
        generateUserConsentUrlVo.setIncludeCalendarScopes(Boolean.TRUE);
        generateUserConsentUrlVo.setIncludeEmailScopes(Boolean.TRUE);
        generateUserConsentUrlVo.setState(gson.toJson(attachAccountStateParameters));
        return generateUserConsentUrlVoToUrlConverter.convert(generateUserConsentUrlVo);
    }
}
