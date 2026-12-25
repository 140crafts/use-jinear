package co.jinear.core.model.dto.project.member;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ProjectMemberDto extends BaseDto {

    private String projectMemberId;
    private String accountId;
    private String workspaceId;
    private String projectId;
    private ProjectMemberRoleType role;
    private ProjectDto project;
    private AccountDto account;
}
