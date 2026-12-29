import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import PaginatedList from "@/components/paginatedList/PaginatedList";
import TaskBoard from "@/components/taskLists/taskBoardList/taskBoard/TaskBoard";
import type {TaskBoardDto, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {popNewTaskBoardModal} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {useRetrieveAllTaskBoardsQuery} from "@/store/api/taskBoardListingApi";
import React, {useState} from "react";
import TaskBoardListToolbar from "./taskBoardListToolbar/TaskBoardListToolbar";
import styles from "./TaskBoardList.module.css";
import {useTaskBoardDisplayState} from "./useTaskBoardDisplayState";

interface TaskBoardListProps {
    project: ProjectDto;
    workspace: WorkspaceDto;
}

const TaskBoardList: React.FC<TaskBoardListProps> = ({project, workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [page, setPage] = useState<number>(0);
    const {filter, isWaitingForFieldsOfFilters, viewType, changeViewType, pageOf, changePageOf} = useTaskBoardDisplayState(project.projectId);

    const {
        currentData: currentBoardsResponse,
        data: retainedBoardsResponse,
        isFetching,
        isLoading
    } = useRetrieveAllTaskBoardsQuery({projectId: project.projectId, workspaceId: workspace.workspaceId, page});
    const boardsResponse = currentBoardsResponse ?? retainedBoardsResponse;
    const projectHasNoBoards = boardsResponse != null && boardsResponse.data.totalElements == 0;

    const popNewTaskBoard = () => {
        dispatch(popNewTaskBoardModal({visible: true, project, workspace}));
    };

    const renderTaskBoard = (taskBoard: TaskBoardDto) => (
        <TaskBoard
            key={taskBoard.taskBoardId}
            taskBoard={taskBoard}
            project={project}
            workspace={workspace}
            viewType={viewType}
            filter={filter}
            isWaitingForFieldsOfFilters={isWaitingForFieldsOfFilters}
            page={pageOf(taskBoard.taskBoardId)}
            onPageChange={(nextPage) => changePageOf(taskBoard.taskBoardId, nextPage)}
        />
    );

    const emptyComponent = (
        <div className={styles.emptyStateContainer}>
            <span>{t("taskBoardsListEmptyLabel")}</span>
            <Button variant={ButtonVariants.filled} heightVariant={ButtonHeight.short} onClick={popNewTaskBoard}>
                {t("taskBoardsListEmptyButton")}
            </Button>
        </div>
    );

    return (
        <div className={styles.container}>
            {!projectHasNoBoards &&
                <TaskBoardListToolbar
                    project={project}
                    workspace={workspace}
                    viewType={viewType}
                    onViewTypeChange={changeViewType}
                    onNewBoardClick={popNewTaskBoard}
                />}
            <PaginatedList
                id={"task-board-list-paginated"}
                data={boardsResponse?.data}
                isFetching={isFetching}
                isLoading={isLoading}
                page={page}
                setPage={setPage}
                renderItem={renderTaskBoard}
                emptyComponent={emptyComponent}
                hidePaginationOnSinglePages={true}
                containerClassName={styles.listContainer}
                contentContainerClassName={styles.list}
            />
        </div>
    );
};

export default TaskBoardList;
