import CircularLoading from "@/components/circularLoading/CircularLoading";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {selectLastSelectedProjectIdOfWorkspace} from "@/store/slice/displayPreferenceSlice";
import {useTypedSelector} from "@/store";
import {findActiveProjectWithIdOrFirstProject} from "@/util/projectHelper";
import React, {useEffect} from "react";
import styles from "./page.module.css";
import {useNavigate, useParams} from "react-router-dom";

interface WorkspaceTasksPageProps {
}

const WorkspaceTasksPage: React.FC<WorkspaceTasksPageProps> = ({}) => {
    const navigate = useNavigate();
    const {workspaceName} = useParams();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));

    const {currentData: projectsResponse} = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const lastSelectedProjectId = useTypedSelector(selectLastSelectedProjectIdOfWorkspace(workspace?.workspaceId));
    const project = findActiveProjectWithIdOrFirstProject(projectsResponse?.data, lastSelectedProjectId);

    useEffect(() => {
        if (project && workspace) {
            navigate(`/${workspace.username}/tasks/${project.username}`, {replace: true});
        }
    }, [project, workspace]);

    return (
        <div className={styles.container}>
            <CircularLoading/>
        </div>
    );
};

export default WorkspaceTasksPage;
