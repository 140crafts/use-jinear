import Button, {ButtonHeight} from "@/components/button";
import type {GroupedProjectWorkflowStatusListDto, ProjectDto, ProjectWorkflowStatusDto} from "@/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/api/projectWorkflowStatusApi";
import useTranslation, {type StringKeys} from "@/locals/useTranslation";
import {
    isTaskBoardQuickFilterEmpty,
    type TaskBoardQuickFilter
} from "@/components/taskLists/taskBoardList/useTaskBoardDisplayState";
import cn from "classnames";
import {endOfMonth, endOfWeek, isSameDay, startOfMonth, startOfToday, startOfWeek} from "date-fns";
import React from "react";
import styles from "./TaskBoardQuickFilterBar.module.css";

interface TaskBoardQuickFilterBarProps {
    project: ProjectDto;
    filter: TaskBoardQuickFilter;
    onFilterChange: (nextFilter: TaskBoardQuickFilter) => void;
}

interface DateRangeQuickFilter {
    labelKey: StringKeys;
    start: Date;
    end: Date;
}

interface WorkflowStatusQuickFilter {
    labelKey: StringKeys;
    workflowStatusIds: string[];
}

const WEEK_STARTS_ON_MONDAY = {weekStartsOn: 1} as const;

const dateRangeQuickFiltersOf = (today: Date): DateRangeQuickFilter[] => [
    {labelKey: "quickFilterBarThisWeek", start: startOfWeek(today, WEEK_STARTS_ON_MONDAY), end: endOfWeek(today, WEEK_STARTS_ON_MONDAY)},
    {labelKey: "quickFilterBarThisMonth", start: startOfMonth(today), end: endOfMonth(today)}
];

const workflowStatusIdsOf = (workflowStatuses?: ProjectWorkflowStatusDto[]) =>
    (workflowStatuses ?? []).map((workflowStatus) => workflowStatus.projectWorkflowStatusId);

const workflowStatusQuickFiltersOf = (groupedWorkflowStatuses?: GroupedProjectWorkflowStatusListDto["groupedProjectWorkflowStatuses"]): WorkflowStatusQuickFilter[] => {
    const backlog = workflowStatusIdsOf(groupedWorkflowStatuses?.BACKLOG);
    const notStarted = workflowStatusIdsOf(groupedWorkflowStatuses?.NOT_STARTED);
    const started = workflowStatusIdsOf(groupedWorkflowStatuses?.STARTED);
    const completed = workflowStatusIdsOf(groupedWorkflowStatuses?.COMPLETED);
    const cancelled = workflowStatusIdsOf(groupedWorkflowStatuses?.CANCELLED);
    return [
        {labelKey: "quickFilterBarActive", workflowStatusIds: [...notStarted, ...started]},
        {labelKey: "quickFilterBarUndone", workflowStatusIds: [...backlog, ...notStarted, ...started]},
        {labelKey: "quickFilterBarBacklog", workflowStatusIds: backlog},
        {labelKey: "quickFilterBarArchived", workflowStatusIds: [...completed, ...cancelled]}
    ];
};

const isDateRangeSelected = (filter: TaskBoardQuickFilter, dateRange: DateRangeQuickFilter) =>
    filter.timespanStart != null && filter.timespanEnd != null &&
    isSameDay(new Date(filter.timespanStart), dateRange.start) && isSameDay(new Date(filter.timespanEnd), dateRange.end);

const isWorkflowStatusGroupSelected = (filter: TaskBoardQuickFilter, statusQuickFilter: WorkflowStatusQuickFilter) => {
    const selectedWorkflowStatusIds = filter.workflowStatusIdList ?? [];
    return statusQuickFilter.workflowStatusIds.length > 0 &&
        statusQuickFilter.workflowStatusIds.length == selectedWorkflowStatusIds.length &&
        statusQuickFilter.workflowStatusIds.every((workflowStatusId) => selectedWorkflowStatusIds.includes(workflowStatusId));
};

const TaskBoardQuickFilterBar: React.FC<TaskBoardQuickFilterBarProps> = ({project, filter, onFilterChange}) => {
    const {t} = useTranslation();
    const {currentData: workflowStatusesResponse} = useRetrieveAllFromProjectQuery({projectId: project.projectId});

    const dateRangeQuickFilters = dateRangeQuickFiltersOf(startOfToday());
    const workflowStatusQuickFilters = workflowStatusQuickFiltersOf(workflowStatusesResponse?.data.groupedProjectWorkflowStatuses);

    const toggleDateRange = (dateRange: DateRangeQuickFilter) => {
        const nextDateRange = isDateRangeSelected(filter, dateRange) ?
            {timespanStart: undefined, timespanEnd: undefined} :
            {timespanStart: dateRange.start, timespanEnd: dateRange.end};
        onFilterChange({...filter, ...nextDateRange});
    };

    const toggleWorkflowStatusGroup = (statusQuickFilter: WorkflowStatusQuickFilter) => {
        const nextWorkflowStatusIds = isWorkflowStatusGroupSelected(filter, statusQuickFilter) ? undefined : statusQuickFilter.workflowStatusIds;
        onFilterChange({...filter, workflowStatusIdList: nextWorkflowStatusIds});
    };

    const renderQuickFilterButton = (labelKey: StringKeys, selected: boolean, onClick: () => void) => (
        <Button
            key={labelKey}
            heightVariant={ButtonHeight.short}
            className={cn(styles.quickFilter, selected && styles.selectedQuickFilter)}
            aria-pressed={selected}
            onClick={onClick}
        >
            {t(labelKey)}
        </Button>
    );

    return (
        <div className={styles.container}>
            {renderQuickFilterButton("quickFilterBarAll", isTaskBoardQuickFilterEmpty(filter), () => onFilterChange({}))}
            {dateRangeQuickFilters.map((dateRange) =>
                renderQuickFilterButton(dateRange.labelKey, isDateRangeSelected(filter, dateRange), () => toggleDateRange(dateRange)))}
            {workflowStatusQuickFilters.map((statusQuickFilter) =>
                renderQuickFilterButton(statusQuickFilter.labelKey, isWorkflowStatusGroupSelected(filter, statusQuickFilter), () => toggleWorkflowStatusGroup(statusQuickFilter)))}
        </div>
    );
};

export default TaskBoardQuickFilterBar;
