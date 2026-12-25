import { useFilterWorkspaceActivitiesQuery } from "@/store/api/workspaceActivityApi";
import React, { useState } from "react";
import PaginatedActivityList from "../paginatedActivityList/PaginatedActivityList";
import styles from "./LastProjectActivitiesList.module.css";

interface LastProjectActivitiesListProps {
  workspaceId: string;
  projectId: string;
  size?: number;
  contentContainerClassName?: string;
}

const LastProjectActivitiesList: React.FC<LastProjectActivitiesListProps> = ({
  workspaceId,
  projectId,
  size = 25,
  contentContainerClassName,
}) => {
  const [page, setPage] = useState<number>(0);
  const {
    data: response,
    isLoading,
    isFetching,
  } = useFilterWorkspaceActivitiesQuery({ workspaceId, projectIdList: [projectId], page, size });

  return (
    <div className={styles.container}>
      <PaginatedActivityList
        id={"last-workspace-project-activities-list"}
        name={""}
        response={response}
        isFetching={isFetching}
        isLoading={isLoading}
        page={page}
        setPage={setPage}
        contentContainerClassName={contentContainerClassName}
      />
    </div>
  );
};

export default LastProjectActivitiesList;
