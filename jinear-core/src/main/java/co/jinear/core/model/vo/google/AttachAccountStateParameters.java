package co.jinear.core.model.vo.google;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class AttachAccountStateParameters {

    private String workspaceId;
    private String stateToken;
}
