import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import PaginatedList from "@/components/paginatedList/PaginatedList";
import TaskBoard from "@/components/taskLists/taskBoardList/taskBoard/TaskBoard";
import type {TaskBoardDto, TeamDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {popNewTaskBoardModal} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {useRetrieveAllTaskBoardsQuery} from "@/store/api/taskBoardListingApi";
import React, {useState} from "react";
import TaskBoardListToolbar from "./taskBoardListToolbar/TaskBoardListToolbar";
import styles from "./TaskBoardList.module.css";
import {useTaskBoardDisplayState} from "./useTaskBoardDisplayState";

interface TaskBoardListProps {
    team: TeamDto;
    workspace: WorkspaceDto;
}

const TaskBoardList: React.FC<TaskBoardListProps> = ({team, workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [page, setPage] = useState<number>(0);
    const {filter, viewType, changeFilter, changeViewType, pageOf, changePageOf} = useTaskBoardDisplayState(team.teamId);

    const {
        currentData: currentBoardsResponse,
        data: retainedBoardsResponse,
        isFetching,
        isLoading
    } = useRetrieveAllTaskBoardsQuery({teamId: team.teamId, workspaceId: workspace.workspaceId, page});
    const boardsResponse = currentBoardsResponse ?? retainedBoardsResponse;
    const teamHasNoBoards = boardsResponse != null && boardsResponse.data.totalElements == 0;

    const popNewTaskBoard = () => {
        dispatch(popNewTaskBoardModal({visible: true, team, workspace}));
    };

    const renderTaskBoard = (taskBoard: TaskBoardDto) => (
        <TaskBoard
            key={taskBoard.taskBoardId}
            taskBoard={taskBoard}
            team={team}
            workspace={workspace}
            viewType={viewType}
            filter={filter}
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
            {!teamHasNoBoards &&
                <TaskBoardListToolbar
                    team={team}
                    viewType={viewType}
                    onViewTypeChange={changeViewType}
                    filter={filter}
                    onFilterChange={changeFilter}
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
