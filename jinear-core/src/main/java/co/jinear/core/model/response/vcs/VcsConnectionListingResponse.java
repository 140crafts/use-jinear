package co.jinear.core.model.response.vcs;

import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class VcsConnectionListingResponse extends BaseResponse {

    @JsonProperty("data")
    private List<VcsConnectionDto> vcsConnectionDtoList;
}
