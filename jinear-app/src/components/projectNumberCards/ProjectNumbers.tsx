import type { ProjectDto, WorkspaceDto } from "@/model/be/jinear-core";
import { useRetrieveTaskNumbersQuery } from "@/store/api/taskAnalyticsApi";
import { useRetrieveAllFromProjectQuery } from "@/store/api/projectWorkflowStatusApi";
import cn from "classnames";
import { addDays } from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import CircularLoading from "../circularLoading/CircularLoading";
import styles from "./ProjectNumbers.module.css";
import OverviewTaskNumbers from "./overviewTaskNumbers/OverviewTaskNumbers";
import SingleNumberCard from "./singleNumberCard/SingleNumberCard";
import WorkflowStateGroupStats from "./workflowStateGroupStats/WorkflowStateGroupStats";

interface ProjectNumbersProps {
  workspace: WorkspaceDto;
  project: ProjectDto;
  className?: string;
}

const SIGHT = 3;

const ProjectNumbers: React.FC<ProjectNumbersProps> = ({ workspace, project, className }) => {
  const { t } = useTranslation();
  const { currentData: retrieveTaskNumbersResponse, isFetching } = useRetrieveTaskNumbersQuery({
    workspaceId: workspace.workspaceId,
    projectId: project.projectId,
  });
  const { currentData: projectWorkflowStatusListResponse } = useRetrieveAllFromProjectQuery(
    { projectId: project?.projectId || "" },
    { skip: project == null }
  );

  const notStartedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.NOT_STARTED || [];
  const startedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.STARTED || [];
  const completedStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.COMPLETED || [];
  const cancelledStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.CANCELLED || [];
  const backlogStatuses = projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses.BACKLOG || [];
  const activeStatuses = [...notStartedStatuses, ...startedStatuses];
  const undoneStatuses = [...backlogStatuses, ...notStartedStatuses, ...startedStatuses];
  const archivedStatuses = [...completedStatuses, ...cancelledStatuses];

  const tasksPath = `/${workspace.username}/tasks/${project.username}/tasks`;
  const tasksFilteredWithUndoneStatus = `${tasksPath}?workflowStatusIdList=${undoneStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}`;
  const tasksFilteredWithClosedStatus = `${tasksPath}?workflowStatusIdList=${archivedStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}`;
  const tasksFilteredWithUndoneStatusAndTimespanEndBeforeToday = `${tasksPath}?workflowStatusIdList=${undoneStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}&timespanEnd=${new Date().toISOString()}`;
  const tasksFilteredWithUndoneStatusAndTimespanEndNear = `${tasksPath}?workflowStatusIdList=${undoneStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}&timespanEnd=${addDays(new Date(), SIGHT).toISOString()}`;

  const tasksWithBacklogStatus = `${tasksPath}?workflowStatusIdList=${backlogStatuses.map((tws) => tws.projectWorkflowStatusId)}`;
  const tasksWithNotStartedStatus = `${tasksPath}?workflowStatusIdList=${notStartedStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}`;
  const tasksWithStartedStatus = `${tasksPath}?workflowStatusIdList=${startedStatuses.map((tws) => tws.projectWorkflowStatusId)}`;
  const tasksWithCompletedStatus = `${tasksPath}?workflowStatusIdList=${completedStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}`;
  const tasksWithCancelledStatus = `${tasksPath}?workflowStatusIdList=${cancelledStatuses.map(
    (tws) => tws.projectWorkflowStatusId
  )}`;

  return (
    <div className={cn(styles.container, className)}>
      {isFetching && retrieveTaskNumbersResponse == null && <CircularLoading />}
      {retrieveTaskNumbersResponse && (
        <div className={styles.numbersContainer}>
          <OverviewTaskNumbers
            className={styles.overviewCard}
            {...retrieveTaskNumbersResponse.data}
            tasksPath={tasksPath}
            tasksFilteredWithUndoneStatus={tasksFilteredWithUndoneStatus}
            tasksFilteredWithClosedStatus={tasksFilteredWithClosedStatus}
          />
          <div className={styles.deadlineCounts}>
            <SingleNumberCard
              className={styles.numberCard}
              title={t("taskNumbersDeadlineComingUpCount")}
              number={retrieveTaskNumbersResponse.data.deadlineComingUpCount}
              href={tasksFilteredWithUndoneStatusAndTimespanEndNear}
            />
            <SingleNumberCard
              className={styles.numberCard}
              title={t("taskNumbersMissedDeadlineCount")}
              number={retrieveTaskNumbersResponse.data.missedDeadlineCount}
              href={tasksFilteredWithUndoneStatusAndTimespanEndBeforeToday}
            />
          </div>
          <WorkflowStateGroupStats
            totalTaskCount={retrieveTaskNumbersResponse.data.totalTaskCount}
            statusCounts={retrieveTaskNumbersResponse.data.statusCounts}
            tasksWithBacklogStatus={tasksWithBacklogStatus}
            tasksWithNotStartedStatus={tasksWithNotStartedStatus}
            tasksWithStartedStatus={tasksWithStartedStatus}
            tasksWithCompletedStatus={tasksWithCompletedStatus}
            tasksWithCancelledStatus={tasksWithCancelledStatus}
          />
        </div>
      )}
    </div>
  );
};

export default ProjectNumbers;
