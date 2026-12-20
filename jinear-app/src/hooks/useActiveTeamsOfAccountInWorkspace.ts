import {useRetrieveMembershipsQuery} from "@/store/api/teamMemberApi";
import {useMemo} from "react";

export const useActiveTeamsOfAccountInWorkspace = (workspaceId?: string) => {
    const {currentData: membershipsResponse} = useRetrieveMembershipsQuery(
        {workspaceId: workspaceId || ""},
        {skip: workspaceId == null || workspaceId == ""}
    );
    return useMemo(
        () => membershipsResponse?.data
            .map((membership) => membership.team)
            .filter((team) => team.teamState == "ACTIVE"),
        [membershipsResponse]
    );
};
