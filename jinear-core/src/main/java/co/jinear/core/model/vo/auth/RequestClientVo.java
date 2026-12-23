package co.jinear.core.model.vo.auth;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class RequestClientVo {

    private String remoteAddr;
    private String userAgent;
}
