import type {TaskBoardEntryPaginatedResponse} from "@/be/jinear-core";
import Pagination from "@/components/pagination/Pagination";
import ProjectWorkflowStatusBoard from "@/components/projectWorkflowStatusBoard/ProjectWorkflowStatusBoard";
import React from "react";
import styles from "./TaskBoardColumnView.module.scss";

interface TaskBoardColumnViewProps {
    taskBoardId: string;
    projectId: string;
    entriesResponse: TaskBoardEntryPaginatedResponse;
    isFetching: boolean;
    page: number;
    onPageChange: (nextPage?: number) => void;
}

const TaskBoardColumnView: React.FC<TaskBoardColumnViewProps> = ({
                                                                     taskBoardId,
                                                                     projectId,
                                                                     entriesResponse,
                                                                     isFetching,
                                                                     page,
                                                                     onPageChange
                                                                 }) => {
    const entriesPage = entriesResponse.data;

    return (
        <div className={styles.statusBoardContainer}>
            {entriesPage.totalPages > 1 &&
                <Pagination
                    id={`${taskBoardId}-paginator`}
                    className={styles.pagination}
                    pageNumber={entriesPage.number}
                    pageSize={entriesPage.size}
                    totalPages={entriesPage.totalPages}
                    totalElements={entriesPage.totalElements}
                    hasPrevious={entriesPage.hasPrevious}
                    hasNext={entriesPage.hasNext}
                    isLoading={isFetching}
                    page={page}
                    setPage={onPageChange}
                />}
            <ProjectWorkflowStatusBoard
                projectId={projectId}
                taskList={entriesPage.content.map((entry) => entry.task)}
            />
        </div>
    );
};

export default TaskBoardColumnView;
