import CircularLoading from "@/components/circularLoading/CircularLoading";
import MultiViewTaskList from "@/components/taskLists/multiViewTaskList/MultiViewTaskList";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface TasksScreenProps {
}


const TasksScreen: React.FC<TasksScreenProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        currentData: projectsResponse,
        isFetching: isProjectsFetching
    } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);

    return (
        <div className={styles.container}>
            {isProjectsFetching && projectsResponse == null && <CircularLoading/>}
            {workspace && project && (
                <MultiViewTaskList
                    key={project.projectId}
                    workspace={workspace}
                    project={project}
                    workflowStatusBoardClassName={styles.workflowStatusBoard}
                />
            )}
        </div>
    );
};

export default TasksScreen;
