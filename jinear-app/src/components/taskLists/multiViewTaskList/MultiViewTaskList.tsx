import Line from "@/components/line/Line";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    queryStateBooleanParser,
    queryStateIntParser,
    queryStateIsoDateParser,
    useQueryState,
    useSetQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import type {TaskFilterRequest, ProjectDto, ProjectWorkflowStateGroup, WorkspaceDto} from "@/model/be/jinear-core";
import {useFilterTasksQuery} from "@/store/api/taskListingApi";
import Logger from "@/util/logger";
import React, {useEffect, useRef} from "react";
import BaseTaskList from "../baseTaskList/BaseTaskList";
import {useCustomFieldFilters} from "../taskListFilterBar/customFieldFilter/useCustomFieldFilters";
import TaskListFilterBar from "../taskListFilterBar/TaskListFilterBar";
import TaskListTitleAndViewType, {type TaskDisplayFormat} from "../taskListTitleAndViewType/TaskListTitleAndViewType";
import TaskWorkflowStatusBoardView from "../taskWorkflowStatusBoardView/TaskWorkflowStatusBoardView";
import styles from "./MultiViewTaskList.module.css";
import useTranslation from "@/locals/useTranslation.ts";
import {useParams, useSearchParams} from "react-router-dom";
import {useTypedSelector} from "@/store";
import {selectWorkspaceFromWorkspaceUsername} from "@/slice/accountSlice.ts";

interface MultiViewTaskListProps {
    workspace: WorkspaceDto;
    project?: ProjectDto;
    activeProjectsOfAccount?: ProjectDto[];
    workflowStatusBoardClassName?: string;
}

export interface ExtendedTaskFilterRequest extends TaskFilterRequest {
    hasPreciseFromDate?: boolean | null;
    hasPreciseToDate?: boolean | null;
}

const getProjectDefaultDisplayFormat = (projectUsername: string): TaskDisplayFormat => {
    const defaultViewFormat = "WFS_COLUMN";
    if (typeof window === "object") {
        const viewFormat = localStorage.getItem(`df-${projectUsername}`) || defaultViewFormat;
        return ["LIST", "WFS_COLUMN"].indexOf(viewFormat) != -1 ? viewFormat as TaskDisplayFormat : defaultViewFormat;
    }
    return defaultViewFormat;
};

const logger = Logger("MultiViewTaskList");

const MultiViewTaskList: React.FC<MultiViewTaskListProps> = ({
                                                                 workspace,
                                                                 project,
                                                                 activeProjectsOfAccount,
                                                                 workflowStatusBoardClassName
                                                             }) => {
    const listsTasksOfMultipleProjects = project == null;
    const [, setSearchParams] = useSearchParams();
    const setQueryState = useSetQueryState();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const page = useQueryState<number>("page", queryStateIntParser) || 0;
    const workspaceId = useQueryState<string>("workspaceId") || workspace.workspaceId;
    const projectIdList = useQueryState<string[]>("projectIdList", queryStateArrayParser) || (project ? [project.projectId] : undefined);
    const topicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const ownerIds = useQueryState<string[]>("ownerIds", queryStateArrayParser);
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser);
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser);
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const workflowStateGroups = useQueryState<ProjectWorkflowStateGroup[]>("workflowStateGroups", queryStateArrayParser);
    const timespanStart = useQueryState<Date>("timespanStart", queryStateIsoDateParser);
    const timespanEnd = useQueryState<Date>("timespanEnd", queryStateIsoDateParser);
    const hasPreciseFromDate = useQueryState<boolean>("hasPreciseFromDate", queryStateBooleanParser);
    const hasPreciseToDate = useQueryState<boolean>("hasPreciseToDate", queryStateBooleanParser);
    const displayFormatInUrl = useQueryState<TaskDisplayFormat>("displayFormat");
    const displayFormat: TaskDisplayFormat = project ? displayFormatInUrl || getProjectDefaultDisplayFormat(project.username) : "LIST";
    const singleSelectedProjectOfMultipleProjects = listsTasksOfMultipleProjects && projectIdList?.length == 1 ?
        activeProjectsOfAccount?.find((activeProject) => activeProject.projectId == projectIdList[0]) :
        undefined;

    const {customFieldFilters, isWaitingForFieldsOfFilters} = useCustomFieldFilters({
        workspaceId: workspace.workspaceId,
        projectIdOrUndefinedForWorkspaceFieldsOnly: projectIdList?.length == 1 ? projectIdList[0] : undefined
    });

    const filter = {
        page,
        workspaceId,
        projectIdList,
        topicIds,
        ownerIds,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        workflowStateGroups,
        timespanStart,
        timespanEnd,
        hasPreciseFromDate,
        hasPreciseToDate,
        customFieldFilters: customFieldFilters.length == 0 ? undefined : customFieldFilters
    };

    const filterWithoutPage = JSON.stringify({...filter, page: undefined});
    const previousFilterWithoutPage = useRef(filterWithoutPage);
    useEffect(() => {
        if (previousFilterWithoutPage.current != filterWithoutPage) {
            previousFilterWithoutPage.current = filterWithoutPage;
            if (page != 0) {
                setSearchParams((searchParams) => {
                    searchParams.delete("page");
                    return searchParams;
                }, {replace: true, preventScrollReset: true});
            }
        }
    }, [filterWithoutPage]);

    useEffect(() => {
        if (project && workspace) {
            setQueryStateMultiple(
                new Map([
                    ["workspaceId", queryStateAnyToStringConverter(workspace.workspaceId)],
                    ["projectIdList", queryStateAnyToStringConverter([project.projectId])]
                ]),
                {replace: true}
            );
        }
    }, [project, workspace]);

    const setPage = (nextPage?: number) => {
        setQueryState("page", queryStateAnyToStringConverter(nextPage));
    };

    const {
        currentData: currentFilterResponse,
        data: retainedFilterResponse,
        isFetching,
        isLoading
    } = useFilterTasksQuery(filter, {
        skip: isWaitingForFieldsOfFilters || filter.workspaceId == null || (!listsTasksOfMultipleProjects && (filter.projectIdList == null || filter.projectIdList.length == 0))
    });

    const filterResponse = currentFilterResponse ?? retainedFilterResponse;

    return (
        <div className={styles.container}>
            <TaskListFilterBar
                workspace={workspace}
                project={project ?? singleSelectedProjectOfMultipleProjects}
                displayFormat={displayFormat}
                listsTasksOfMultipleProjects={listsTasksOfMultipleProjects}
                activeProjectsOfAccount={activeProjectsOfAccount}
            />
            <Line/>
            {displayFormat == "LIST" && (
                <BaseTaskList
                    id={`filtered-tasks-${workspace?.workspaceId}-${project?.projectId ?? "multiple-projects"}`}
                    name={""}
                    response={filterResponse}
                    isFetching={isFetching}
                    isLoading={isLoading || isWaitingForFieldsOfFilters}
                    page={page}
                    setPage={setPage}
                    paginationPosition="TOP"
                />
            )}
            {displayFormat == "WFS_COLUMN" && project && (
                <TaskWorkflowStatusBoardView
                    id={`filtered-tasks-wfs-column-view-${workspace?.workspaceId}-${project?.projectId}`}
                    projectId={project.projectId}
                    taskList={filterResponse?.data?.content || []}
                    workflowStatusBoardClassName={workflowStatusBoardClassName}
                    isFetching={isFetching}
                    isLoading={isLoading || isWaitingForFieldsOfFilters}
                    page={page}
                    setPage={setPage}
                    response={filterResponse}
                    paginationPosition="TOP"
                />
            )}
        </div>
    );
};

export default MultiViewTaskList;
