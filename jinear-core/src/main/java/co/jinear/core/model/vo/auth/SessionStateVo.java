package co.jinear.core.model.vo.auth;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class SessionStateVo {

    private String sessionInfoId;
    private String accountId;
    private Long expiresAtMillis;
    private List<String> authorities;
    private boolean ended;
}
