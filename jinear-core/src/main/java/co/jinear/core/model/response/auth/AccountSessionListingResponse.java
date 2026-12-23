package co.jinear.core.model.response.auth;

import co.jinear.core.model.dto.session.AccountSessionDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AccountSessionListingResponse extends BaseResponse {

    @JsonProperty("data")
    private List<AccountSessionDto> accountSessionDtoList;
}
