import type {TaskFilterRequest, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";

import Logger from "@/util/logger";
import cn from "classnames";
import React from "react";
import styles from "./TaskListFilterBar.module.scss";
import AssigneeFilterButton from "./assigneeFilterButton/AssigneeFilterButton";
import CollaboratorFilterButton from "./collaboratorFilterButton/CollaboratorFilterButton";
import TaskListFilterBarContext from "./context/TaskListFilterBarContext";
import FromDatePickerButton from "./fromDatePickerButton/FromDatePickerButton";
import MultipleProjectsTopicFilterButton from "./multipleProjectsTopicFilterButton/MultipleProjectsTopicFilterButton";
import OwnerFilterButton from "./ownerFilterButton/OwnerFilterButton";
import QuickFilterBar from "./quickFilterBar/QuickFilterBar";
import ToDatePickerButton from "./toDatePickerButton/ToDatePickerButton";
import ProjectFilterButton from "./projectFilterButton/ProjectFilterButton";
import TopicFilterButton from "./topicFilterButton/TopicFilterButton";
import WorkflowStatusFilterButton from "./workflowStatusFilterButton/WorkflowStatusFilterButton";
import WorkflowStateGroupFilterButton from "./workflowStateGroupFilterButton/WorkflowStateGroupFilterButton";
import TaskListTitleAndViewType, {
    type TaskDisplayFormat
} from "@/components/taskLists/taskListTitleAndViewType/TaskListTitleAndViewType.tsx";
import {useFilterTasksQuery} from "@/api/taskListingApi.ts";
import {queryStateAnyToStringConverter, useSetQueryState} from "@/hooks/useQueryState.ts";

interface TaskListFilterBarProps {
    workspace: WorkspaceDto;
    project?: ProjectDto;
    displayFormat: TaskDisplayFormat;
    listsTasksOfMultipleProjects?: boolean;
    activeProjectsOfAccount?: ProjectDto[];
    onFilterChange?: (filter: TaskFilterRequest) => void;
}

const logger = Logger("TaskListFilterBar");

const TaskListFilterBar: React.FC<TaskListFilterBarProps> = ({
                                                                 workspace,
                                                                 project,
                                                                 displayFormat,
                                                                 listsTasksOfMultipleProjects = false,
                                                                 activeProjectsOfAccount = []
                                                             }) => {
    const setQueryState = useSetQueryState();

    const onTaskDisplayFormatChange = (format: TaskDisplayFormat) => {
        if (format != displayFormat) {
            setQueryState("displayFormat", queryStateAnyToStringConverter(format));
        }
    };
    return (
        <TaskListFilterBarContext.Provider value={{project, workspace, listsTasksOfMultipleProjects}}>
            <div className={cn(styles.container, listsTasksOfMultipleProjects && styles.leftAlignedOnMobile)}>
                <div className={styles.containerRow}>
                    <div className={styles.filterContainer}>
                        {listsTasksOfMultipleProjects && activeProjectsOfAccount.length > 1 && (
                            <ProjectFilterButton workspaceId={workspace.workspaceId} activeProjectsOfAccount={activeProjectsOfAccount}/>
                        )}
                        <FromDatePickerButton/>
                        <ToDatePickerButton/>
                        {listsTasksOfMultipleProjects ? <WorkflowStateGroupFilterButton/> : <WorkflowStatusFilterButton/>}
                        <AssigneeFilterButton/>
                        <CollaboratorFilterButton/>
                        <OwnerFilterButton/>
                        {listsTasksOfMultipleProjects ?
                            <MultipleProjectsTopicFilterButton workspaceId={workspace.workspaceId} activeProjectsOfAccount={activeProjectsOfAccount}/> :
                            project && <TopicFilterButton/>}
                    </div>
                    {!listsTasksOfMultipleProjects && project && (
                        <TaskListTitleAndViewType
                            projectUsername={project.username}
                            taskDisplayFormat={displayFormat}
                            onTaskDisplayFormatChange={onTaskDisplayFormatChange}
                        />
                    )}
                </div>

                <QuickFilterBar className={styles.quickFilters}/>

            </div>
        </TaskListFilterBarContext.Provider>
    );
};

export default React.memo(TaskListFilterBar, (prevProps, nextProps) => {
    const prev = JSON.stringify(prevProps);
    const next = JSON.stringify(nextProps);
    const areEqual = prev == next;
    logger.log({prevProps, nextProps, areEqual});
    return areEqual;
});
