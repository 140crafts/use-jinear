package co.jinear.core.model.dto.session;

import co.jinear.core.model.enumtype.auth.ProviderType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Date;

@Getter
@Setter
@ToString
public class AccountSessionDto {

    private String sessionInfoId;
    @Nullable
    private ProviderType provider;
    private Date createdDate;
    @Nullable
    private Date lastActiveAt;
    @Nullable
    private Date expiresAt;
    @Nullable
    private String remoteAddr;
    @Nullable
    private String userAgent;
    private boolean currentSession;
}
