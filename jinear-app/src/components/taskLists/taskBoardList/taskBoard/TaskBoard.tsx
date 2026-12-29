import type {TaskBoardDto, ProjectDto, WorkspaceDto} from "@/be/jinear-core";
import {useFilterFromTaskBoardQuery} from "@/api/taskBoardEntryApi";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {
    isTaskBoardFilterEmpty,
    type TaskBoardFilter,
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
    project: ProjectDto;
    workspace: WorkspaceDto;
    viewType: TaskBoardViewType;
    filter: TaskBoardFilter;
    isWaitingForFieldsOfFilters: boolean;
    page: number;
    onPageChange: (nextPage?: number) => void;
}

const TaskBoard: React.FC<TaskBoardProps> = ({
                                                 taskBoard,
                                                 project,
                                                 workspace,
                                                 viewType,
                                                 filter,
                                                 isWaitingForFieldsOfFilters,
                                                 page,
                                                 onPageChange
                                             }) => {
    const dispatch = useAppDispatch();
    const boardIsOpen = taskBoard.state == "OPEN";

    const {
        currentData: currentEntriesResponse,
        data: retainedEntriesResponse,
        isFetching,
        isLoading
    } = useFilterFromTaskBoardQuery({taskBoardId: taskBoard.taskBoardId, page, body: filter}, {skip: isWaitingForFieldsOfFilters});
    const entriesResponse = currentEntriesResponse ?? retainedEntriesResponse;
    const boardHasNoMatchingTasks = entriesResponse != null && entriesResponse.data.totalElements == 0;
    const boardHasMatchingTasks = entriesResponse != null && !boardHasNoMatchingTasks;

    const openNewTaskModal = () => {
        dispatch(popNewTaskModal({visible: true, workspace, project, initialBoard: taskBoard}));
    };

    return (
        <section className={styles.container}>
            <TaskBoardHeader
                taskBoard={taskBoard}
                project={project}
                workspace={workspace}
                hoverActionClassName={styles.hoverAction}
                onCreateTaskClick={openNewTaskModal}
            />
            {entriesResponse == null && (isFetching || isWaitingForFieldsOfFilters) &&
                <div className={styles.loading}>
                    <CircularLoading size={12}/>
                </div>}
            {boardHasNoMatchingTasks &&
                <TaskBoardEmptyState
                    filterIsEmpty={isTaskBoardFilterEmpty(filter)}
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
                    projectId={project.projectId}
                    entriesResponse={entriesResponse}
                    isFetching={isFetching}
                    page={page}
                    onPageChange={onPageChange}
                />}
        </section>
    );
};

export default TaskBoard;
