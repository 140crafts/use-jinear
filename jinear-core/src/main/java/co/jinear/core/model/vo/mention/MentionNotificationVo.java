package co.jinear.core.model.vo.mention;

import co.jinear.core.model.enumtype.localestring.LocaleType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class MentionNotificationVo {

    private MentionReachOutVo mentionReachOutVo;
    private String mentionedAccountId;
    private String mentionedAccountEmail;
    private LocaleType mentionedAccountLocaleType;
    private Boolean hasPushNotificationPermission;
    private String mentionedByUsername;
}
