import Pagination from "@/components/pagination/Pagination";
import type { TaskListingPaginatedResponse } from "@/model/be/jinear-core";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React, { useMemo } from "react";
import TaskRow from "../../taskRow/TaskRow";
import SelectedTaskCount from "../taskSelection/selectedTaskCount/SelectedTaskCount";
import TaskSelectionContext from "../taskSelection/TaskSelectionContext";
import { useTaskSelectionOfList } from "../taskSelection/useTaskSelectionOfList";
import styles from "./BaseTaskList.module.scss";
import CircularLoading from "@/components/circularLoading/CircularLoading.tsx";

export type PaginationPosition = "TOP" | "BOTTOM";

interface BaseTaskListProps {
  id: string;
  name: string;
  response?: TaskListingPaginatedResponse;
  isFetching: boolean;
  isLoading: boolean;
  page: number;
  setPage: React.Dispatch<React.SetStateAction<number>> | ((nextPage?: number) => void);
  paginationPosition?: PaginationPosition;
  hidePaginationOnSinglePages?: boolean;
  containerClassName?: string;
  contentContainerClassName?: string;
}

const BaseTaskList: React.FC<BaseTaskListProps> = ({
  id,
  name,
  response,
  isFetching,
  isLoading,
  page,
  setPage,
  paginationPosition = "TOP",
  hidePaginationOnSinglePages = true,
  containerClassName,
  contentContainerClassName,
}) => {
  const { t } = useTranslation();
  const tasksOfPage = useMemo(() => response?.data.content ?? [], [response]);
  const taskSelection = useTaskSelectionOfList(tasksOfPage, page);

  const emptyOrSinglePage = response?.data?.totalPages == 0 || response?.data?.totalPages == 1;

  return (
    <div id={id} className={cn(styles.container, containerClassName)}>
      <div className={styles.header}>
        <h2>{name}</h2>
        {!(hidePaginationOnSinglePages && emptyOrSinglePage) && response && paginationPosition == "TOP" && (
          <Pagination
            id={`${id}-paginator`}
            className={styles.pagination}
            pageNumber={response.data.number}
            pageSize={response.data.size}
            totalPages={response.data.totalPages}
            totalElements={response.data.totalElements}
            hasPrevious={response.data.hasPrevious}
            hasNext={response.data.hasNext}
            isLoading={isLoading || isFetching}
            page={page}
            setPage={setPage}
          />
        )}
      </div>

      <div className={cn(styles.content, styles.gradientBg, contentContainerClassName)}>
        <TaskSelectionContext.Provider value={taskSelection}>
          {tasksOfPage.map((taskDto) => (
            <TaskRow key={`${id}-list-task-${taskDto.taskId}`} task={taskDto} customFieldValuesAreShown={true} />
          ))}
        </TaskSelectionContext.Provider>

        {response && !response.data.hasContent && (
          <div className={styles.emptyStateContainer}>
            <div className={styles.emptyLabel}>{t("workflowTaskListEmpty")}</div>
          </div>
        )}
      </div>

      {isFetching && !response && (
        <div className={styles.loading}>
          <CircularLoading />
        </div>
      )}
      <div className={styles.footer}>
        {!(hidePaginationOnSinglePages && emptyOrSinglePage) && response && paginationPosition == "BOTTOM" && (
          <Pagination
            id={`${id}-paginator`}
            className={styles.pagination}
            pageNumber={response.data.number}
            pageSize={response.data.size}
            totalPages={response.data.totalPages}
            totalElements={response.data.totalElements}
            hasPrevious={response.data.hasPrevious}
            hasNext={response.data.hasNext}
            isLoading={isLoading || isFetching}
            page={page}
            setPage={setPage}
          />
        )}
      </div>
      <TaskSelectionContext.Provider value={taskSelection}>
        <SelectedTaskCount />
      </TaskSelectionContext.Provider>
    </div>
  );
};

export default BaseTaskList;
