import {useWorkspaceAndTeamFromName} from "@/hooks/useWorkspaceAndTeamFromName";
import {useAppDispatch} from "@/store";
import {rememberLastSelectedTeam} from "@/store/slice/displayPreferenceSlice";
import React, {useEffect} from "react";
import {useParams} from "react-router-dom";

interface LastSelectedTeamRecorderProps {
}

const LastSelectedTeamRecorder: React.FC<LastSelectedTeamRecorderProps> = ({}) => {
    const dispatch = useAppDispatch();
    const {workspaceName, teamUsername} = useParams();
    const {workspace, team} = useWorkspaceAndTeamFromName(workspaceName, teamUsername);

    const workspaceId = workspace?.workspaceId;
    const teamIsActiveTeamOfWorkspace = team?.workspaceId == workspaceId && team?.teamState == "ACTIVE";
    const activeTeamId = teamIsActiveTeamOfWorkspace ? team?.teamId : undefined;

    useEffect(() => {
        if (workspaceId && activeTeamId) {
            dispatch(rememberLastSelectedTeam({workspaceId, teamId: activeTeamId}));
        }
    }, [workspaceId, activeTeamId, dispatch]);

    return null;
};

export default LastSelectedTeamRecorder;
