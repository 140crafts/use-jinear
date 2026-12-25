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
import type {TaskFilterRequest, TeamDto, TeamWorkflowStateGroup, WorkspaceDto} from "@/model/be/jinear-core";
import {useFilterTasksQuery} from "@/store/api/taskListingApi";
import Logger from "@/util/logger";
import React, {useEffect, useRef} from "react";
import BaseTaskList from "../baseTaskList/BaseTaskList";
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
    team?: TeamDto;
    activeTeamsOfAccount?: TeamDto[];
    workflowStatusBoardClassName?: string;
}

export interface ExtendedTaskFilterRequest extends TaskFilterRequest {
    hasPreciseFromDate?: boolean | null;
    hasPreciseToDate?: boolean | null;
}

const getTeamDefaultDisplayFormat = (teamUsername: string): TaskDisplayFormat => {
    const defaultViewFormat = "WFS_COLUMN";
    if (typeof window === "object") {
        const viewFormat = localStorage.getItem(`df-${teamUsername}`) || defaultViewFormat;
        return ["LIST", "WFS_COLUMN"].indexOf(viewFormat) != -1 ? viewFormat as TaskDisplayFormat : defaultViewFormat;
    }
    return defaultViewFormat;
};

const logger = Logger("MultiViewTaskList");

const MultiViewTaskList: React.FC<MultiViewTaskListProps> = ({
                                                                 workspace,
                                                                 team,
                                                                 activeTeamsOfAccount,
                                                                 workflowStatusBoardClassName
                                                             }) => {
    const listsTasksOfMultipleTeams = team == null;
    const [, setSearchParams] = useSearchParams();
    const setQueryState = useSetQueryState();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const page = useQueryState<number>("page", queryStateIntParser) || 0;
    const workspaceId = useQueryState<string>("workspaceId") || workspace.workspaceId;
    const teamIdList = useQueryState<string[]>("teamIdList", queryStateArrayParser) || (team ? [team.teamId] : undefined);
    const topicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const ownerIds = useQueryState<string[]>("ownerIds", queryStateArrayParser);
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser);
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser);
    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const workflowStateGroups = useQueryState<TeamWorkflowStateGroup[]>("workflowStateGroups", queryStateArrayParser);
    const timespanStart = useQueryState<Date>("timespanStart", queryStateIsoDateParser);
    const timespanEnd = useQueryState<Date>("timespanEnd", queryStateIsoDateParser);
    const hasPreciseFromDate = useQueryState<boolean>("hasPreciseFromDate", queryStateBooleanParser);
    const hasPreciseToDate = useQueryState<boolean>("hasPreciseToDate", queryStateBooleanParser);
    const displayFormatInUrl = useQueryState<TaskDisplayFormat>("displayFormat");
    const displayFormat: TaskDisplayFormat = team ? displayFormatInUrl || getTeamDefaultDisplayFormat(team.username) : "LIST";
    const singleSelectedTeamOfMultipleTeams = listsTasksOfMultipleTeams && teamIdList?.length == 1 ?
        activeTeamsOfAccount?.find((activeTeam) => activeTeam.teamId == teamIdList[0]) :
        undefined;

    const filter = {
        page,
        workspaceId,
        teamIdList,
        topicIds,
        ownerIds,
        assigneeIds,
        collaboratorIds,
        workflowStatusIdList,
        workflowStateGroups,
        timespanStart,
        timespanEnd,
        hasPreciseFromDate,
        hasPreciseToDate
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
        if (team && workspace) {
            setQueryStateMultiple(
                new Map([
                    ["workspaceId", queryStateAnyToStringConverter(workspace.workspaceId)],
                    ["teamIdList", queryStateAnyToStringConverter([team.teamId])]
                ])
            );
        }
    }, [team, workspace]);

    const setPage = (nextPage?: number) => {
        setQueryState("page", queryStateAnyToStringConverter(nextPage));
    };

    const {
        currentData: currentFilterResponse,
        data: retainedFilterResponse,
        isFetching,
        isLoading
    } = useFilterTasksQuery(filter, {
        skip: filter.workspaceId == null || (!listsTasksOfMultipleTeams && (filter.teamIdList == null || filter.teamIdList.length == 0))
    });

    const filterResponse = currentFilterResponse ?? retainedFilterResponse;

    return (
        <div className={styles.container}>
            <TaskListFilterBar
                workspace={workspace}
                team={team ?? singleSelectedTeamOfMultipleTeams}
                displayFormat={displayFormat}
                listsTasksOfMultipleTeams={listsTasksOfMultipleTeams}
                activeTeamsOfAccount={activeTeamsOfAccount}
            />
            <Line/>
            {displayFormat == "LIST" && (
                <BaseTaskList
                    id={`filtered-tasks-${workspace?.workspaceId}-${team?.teamId ?? "multiple-teams"}`}
                    name={""}
                    response={filterResponse}
                    isFetching={isFetching}
                    isLoading={isLoading}
                    page={page}
                    setPage={setPage}
                    paginationPosition="TOP"
                />
            )}
            {displayFormat == "WFS_COLUMN" && team && (
                <TaskWorkflowStatusBoardView
                    id={`filtered-tasks-wfs-column-view-${workspace?.workspaceId}-${team?.teamId}`}
                    teamId={team.teamId}
                    taskList={filterResponse?.data?.content || []}
                    workflowStatusBoardClassName={workflowStatusBoardClassName}
                    isFetching={isFetching}
                    isLoading={isLoading}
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
