import {useRetrieveTaskBoardQuery} from "@/store/api/taskBoardRetrieveApi";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import React from "react";
import styles from "./index.module.css";
import TaskBoard from "@/components/taskLists/taskBoardList/taskBoard/TaskBoard";
import TaskBoardListToolbar from "@/components/taskLists/taskBoardList/taskBoardListToolbar/TaskBoardListToolbar";
import {useTaskBoardDisplayState} from "@/components/taskLists/taskBoardList/useTaskBoardDisplayState";
import {useParams} from "react-router-dom";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

interface TaskBoardDetailScreenProps {
}

const TaskBoardDetailScreen: React.FC<TaskBoardDetailScreenProps> = ({}) => {
    const params = useParams();
    const taskBoardId: string = params?.taskBoardId as string;
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        currentData: projectsResponse
    } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);
    const {filter, isWaitingForFieldsOfFilters, viewType, changeViewType, pageOf, changePageOf} = useTaskBoardDisplayState(project?.projectId);

    const {
        currentData: taskBoardResponse,
        isFetching
    } = useRetrieveTaskBoardQuery({taskBoardId}, {skip: taskBoardId == null});

    return (
        <div className={styles.container}>
            {isFetching && taskBoardResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={14}/>
                </div>
            )}
            {project && workspace && taskBoardResponse && (
                <>
                    <TaskBoardListToolbar
                        project={project}
                        workspace={workspace}
                        viewType={viewType}
                        onViewTypeChange={changeViewType}
                    />
                    <TaskBoard
                        taskBoard={taskBoardResponse.data}
                        project={project}
                        workspace={workspace}
                        viewType={viewType}
                        filter={filter}
                        isWaitingForFieldsOfFilters={isWaitingForFieldsOfFilters}
                        page={pageOf(taskBoardId)}
                        onPageChange={(nextPage) => changePageOf(taskBoardId, nextPage)}
                    />
                </>
            )}
        </div>
    );
};

export default TaskBoardDetailScreen;
