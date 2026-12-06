import {useRetrieveTaskBoardQuery} from "@/store/api/taskBoardRetrieveApi";
import {useRetrieveWorkspaceTeamsQuery} from "@/store/api/teamApi";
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
    const teamUsername: string = params?.teamUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        currentData: teamsResponse
    } = useRetrieveWorkspaceTeamsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });
    const team = teamsResponse?.data.find((teamDto) => teamDto.username == teamUsername);
    const {filter, viewType, changeFilter, changeViewType, pageOf, changePageOf} = useTaskBoardDisplayState(team?.teamId);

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
            {team && workspace && taskBoardResponse && (
                <>
                    <TaskBoardListToolbar
                        team={team}
                        viewType={viewType}
                        onViewTypeChange={changeViewType}
                        filter={filter}
                        onFilterChange={changeFilter}
                    />
                    <TaskBoard
                        taskBoard={taskBoardResponse.data}
                        team={team}
                        workspace={workspace}
                        viewType={viewType}
                        filter={filter}
                        page={pageOf(taskBoardId)}
                        onPageChange={(nextPage) => changePageOf(taskBoardId, nextPage)}
                    />
                </>
            )}
        </div>
    );
};

export default TaskBoardDetailScreen;
