import {useRetrieveMembershipsQuery} from "@/store/api/teamMemberApi";
import {useTypedSelector} from "@/store";
import {selectLastSelectedTeamIdOfWorkspace} from "@/store/slice/displayPreferenceSlice";
import {findActiveTeamWithIdOrFirstTeam} from "@/util/teamHelper";

export const useWorkspaceLastSelectedTeamOrFirstTeam = (workspaceId?: string) => {
    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery(
        {workspaceId: workspaceId || ""},
        {skip: !workspaceId}
    );
    const lastSelectedTeamId = useTypedSelector(selectLastSelectedTeamIdOfWorkspace(workspaceId));
    const teamsOfMemberships = membershipsResponse?.data?.map((teamMemberDto) => teamMemberDto.team);

    return findActiveTeamWithIdOrFirstTeam(teamsOfMemberships, lastSelectedTeamId);
};
