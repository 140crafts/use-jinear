import type {TaskFilterRequest, TeamDto, WorkspaceDto} from "@/model/be/jinear-core";

import Logger from "@/util/logger";
import cn from "classnames";
import React from "react";
import styles from "./TaskListFilterBar.module.scss";
import AssigneeFilterButton from "./assigneeFilterButton/AssigneeFilterButton";
import CollaboratorFilterButton from "./collaboratorFilterButton/CollaboratorFilterButton";
import TaskListFilterBarContext from "./context/TaskListFilterBarContext";
import FromDatePickerButton from "./fromDatePickerButton/FromDatePickerButton";
import MultipleTeamsTopicFilterButton from "./multipleTeamsTopicFilterButton/MultipleTeamsTopicFilterButton";
import OwnerFilterButton from "./ownerFilterButton/OwnerFilterButton";
import QuickFilterBar from "./quickFilterBar/QuickFilterBar";
import ToDatePickerButton from "./toDatePickerButton/ToDatePickerButton";
import TeamFilterButton from "./teamFilterButton/TeamFilterButton";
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
    team?: TeamDto;
    displayFormat: TaskDisplayFormat;
    listsTasksOfMultipleTeams?: boolean;
    activeTeamsOfAccount?: TeamDto[];
    onFilterChange?: (filter: TaskFilterRequest) => void;
}

const logger = Logger("TaskListFilterBar");

const TaskListFilterBar: React.FC<TaskListFilterBarProps> = ({
                                                                 workspace,
                                                                 team,
                                                                 displayFormat,
                                                                 listsTasksOfMultipleTeams = false,
                                                                 activeTeamsOfAccount = []
                                                             }) => {
    const setQueryState = useSetQueryState();

    const onTaskDisplayFormatChange = (format: TaskDisplayFormat) => {
        if (format != displayFormat) {
            setQueryState("displayFormat", queryStateAnyToStringConverter(format));
        }
    };
    return (
        <TaskListFilterBarContext.Provider value={{team, workspace, listsTasksOfMultipleTeams}}>
            <div className={cn(styles.container, listsTasksOfMultipleTeams && styles.leftAlignedOnMobile)}>
                <div className={styles.containerRow}>
                    <div className={styles.filterContainer}>
                        {listsTasksOfMultipleTeams && activeTeamsOfAccount.length > 1 && (
                            <TeamFilterButton workspaceId={workspace.workspaceId} activeTeamsOfAccount={activeTeamsOfAccount}/>
                        )}
                        <FromDatePickerButton/>
                        <ToDatePickerButton/>
                        {listsTasksOfMultipleTeams ? <WorkflowStateGroupFilterButton/> : <WorkflowStatusFilterButton/>}
                        <AssigneeFilterButton/>
                        <CollaboratorFilterButton/>
                        <OwnerFilterButton/>
                        {listsTasksOfMultipleTeams ?
                            <MultipleTeamsTopicFilterButton workspaceId={workspace.workspaceId} activeTeamsOfAccount={activeTeamsOfAccount}/> :
                            team && <TopicFilterButton/>}
                    </div>
                    {!listsTasksOfMultipleTeams && team && (
                        <TaskListTitleAndViewType
                            teamUsername={team.username}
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
