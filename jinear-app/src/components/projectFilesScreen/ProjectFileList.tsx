import type { TaskMediaDto } from "@/model/be/jinear-core";
import { useRetrieveTaskMediaListFromProjectQuery } from "@/store/api/taskMediaApi";
import useTranslation from "@/locales/useTranslation";
import React, { useState } from "react";
import PaginatedList from "../paginatedList/PaginatedList";
import styles from "./ProjectFileList.module.css";
import FileRow from "./fileRow/FileRow";

interface ProjectFileListProps {
  projectId: string;
}

const ProjectFileList: React.FC<ProjectFileListProps> = ({ projectId }) => {
  const { t } = useTranslation();
  const [page, setPage] = useState<number>(0);

  const { data: projectFilesResponse, isFetching, isLoading } = useRetrieveTaskMediaListFromProjectQuery({ projectId, page });

  const renderItem = (data: TaskMediaDto, index: number) => {
    const relatedTaskDifferentFromOneBefore =
      index == 0 || projectFilesResponse?.data?.content?.[index - 1].task?.taskId != data.task.taskId;

    return (
      <FileRow
        key={`task-file-list-row-${index}`}
        index={index}
        relatedTaskDifferentFromOneBefore={relatedTaskDifferentFromOneBefore}
        data={data}
      />
    );
  };

  return (
    <div className={styles.container}>
      <PaginatedList
        id={"project-file-list-paginated"}
        data={projectFilesResponse?.data}
        isFetching={isFetching}
        isLoading={isLoading}
        page={page}
        setPage={setPage}
        renderItem={renderItem}
        emptyLabel={t("projectFilesListEmptyLabel")}
        hidePaginationOnSinglePages={true}
        contentContainerClassName={styles.list}
      />
    </div>
  );
};

export default ProjectFileList;
