package co.jinear.core.model.dto.project.member;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

// The star is private to the member. Never put it on ProjectMemberDto, because other members can read that one.
@Getter
@Setter
@ToString(callSuper = true)
public class CurrentAccountProjectMembershipDto extends ProjectMemberDto {

    private Boolean isStarred;
}
