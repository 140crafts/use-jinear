import type {TaskBoardDto, TeamDto, WorkspaceDto} from "@/be/jinear-core";
import {useFilterFromTaskBoardQuery} from "@/api/taskBoardEntryApi";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {
    isTaskBoardQuickFilterEmpty,
    type TaskBoardQuickFilter,
    type TaskBoardViewType
} from "@/components/taskLists/taskBoardList/useTaskBoardDisplayState";
import {popNewTaskModal} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import React from "react";
import styles from "./TaskBoard.module.css";
import TaskBoardColumnView from "./taskBoardColumnView/TaskBoardColumnView";
import TaskBoardElementList from "./taskBoardElementList/TaskBoardElementList";
import TaskBoardEmptyState from "./taskBoardEmptyState/TaskBoardEmptyState";
import TaskBoardHeader from "./taskBoardHeader/TaskBoardHeader";

interface TaskBoardProps {
    taskBoard: TaskBoardDto;
    team: TeamDto;
    workspace: WorkspaceDto;
    viewType: TaskBoardViewType;
    filter: TaskBoardQuickFilter;
    page: number;
    onPageChange: (nextPage?: number) => void;
}

const TaskBoard: React.FC<TaskBoardProps> = ({taskBoard, team, workspace, viewType, filter, page, onPageChange}) => {
    const dispatch = useAppDispatch();
    const boardIsOpen = taskBoard.state == "OPEN";

    const {
        currentData: currentEntriesResponse,
        data: retainedEntriesResponse,
        isFetching,
        isLoading
    } = useFilterFromTaskBoardQuery({taskBoardId: taskBoard.taskBoardId, page, body: filter});
    const entriesResponse = currentEntriesResponse ?? retainedEntriesResponse;
    const boardHasNoMatchingTasks = entriesResponse != null && entriesResponse.data.totalElements == 0;
    const boardHasMatchingTasks = entriesResponse != null && !boardHasNoMatchingTasks;

    const openNewTaskModal = () => {
        dispatch(popNewTaskModal({visible: true, workspace, team, initialBoard: taskBoard}));
    };

    return (
        <section className={styles.container}>
            <TaskBoardHeader
                taskBoard={taskBoard}
                team={team}
                workspace={workspace}
                hoverActionClassName={styles.hoverAction}
                onCreateTaskClick={openNewTaskModal}
            />
            {entriesResponse == null && isFetching &&
                <div className={styles.loading}>
                    <CircularLoading size={12}/>
                </div>}
            {boardHasNoMatchingTasks &&
                <TaskBoardEmptyState
                    filterIsEmpty={isTaskBoardQuickFilterEmpty(filter)}
                    onCreateTaskClick={boardIsOpen ? openNewTaskModal : undefined}
                />}
            {boardHasMatchingTasks && viewType == "list" &&
                <TaskBoardElementList
                    taskBoardId={taskBoard.taskBoardId}
                    boardState={taskBoard.state}
                    entriesResponse={entriesResponse}
                    isFetching={isFetching}
                    isLoading={isLoading}
                    page={page}
                    onPageChange={onPageChange}
                />}
            {boardHasMatchingTasks && viewType == "column" &&
                <TaskBoardColumnView
                    taskBoardId={taskBoard.taskBoardId}
                    teamId={team.teamId}
                    entriesResponse={entriesResponse}
                    isFetching={isFetching}
                    page={page}
                    onPageChange={onPageChange}
                />}
        </section>
    );
};

export default TaskBoard;
