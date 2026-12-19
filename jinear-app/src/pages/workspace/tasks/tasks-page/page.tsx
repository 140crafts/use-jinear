import CircularLoading from "@/components/circularLoading/CircularLoading";
import {useRetrieveWorkspaceTeamsQuery} from "@/store/api/teamApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {selectLastSelectedTeamIdOfWorkspace} from "@/store/slice/displayPreferenceSlice";
import {useTypedSelector} from "@/store";
import {findActiveTeamWithIdOrFirstTeam} from "@/util/teamHelper";
import React, {useEffect} from "react";
import styles from "./page.module.css";
import {useNavigate, useParams} from "react-router-dom";

interface WorkspaceTasksPageProps {
}

const WorkspaceTasksPage: React.FC<WorkspaceTasksPageProps> = ({}) => {
    const navigate = useNavigate();
    const {workspaceName} = useParams();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));

    const {currentData: teamsResponse} = useRetrieveWorkspaceTeamsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const lastSelectedTeamId = useTypedSelector(selectLastSelectedTeamIdOfWorkspace(workspace?.workspaceId));
    const team = findActiveTeamWithIdOrFirstTeam(teamsResponse?.data, lastSelectedTeamId);

    useEffect(() => {
        if (team && workspace) {
            navigate(`/${workspace.username}/tasks/${team.username}`, {replace: true});
        }
    }, [team, workspace]);

    return (
        <div className={styles.container}>
            <CircularLoading/>
        </div>
    );
};

export default WorkspaceTasksPage;
