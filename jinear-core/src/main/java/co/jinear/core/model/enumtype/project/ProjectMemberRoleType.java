package co.jinear.core.model.enumtype.project;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectMemberRoleType {

    ADMIN(0),
    MEMBER(1),
    GUEST(2);

    private final int value;
}
