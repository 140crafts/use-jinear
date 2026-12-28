import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {
    queryStateAnyToStringConverter, queryStateArrayParser,
    queryStateDateToIsoDateConverter, queryStateIsoDateParser, useQueryState,
    useSetQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import {useHasMoreToScrollHorizontally} from "@/hooks/useHasMoreToScrollHorizontally";
import type {ProjectWorkflowStateGroup} from "@/model/be/jinear-core";
import {useRetrieveAllFromProjectQuery} from "@/store/api/projectWorkflowStatusApi";
import {endOfMonth, endOfWeek, isSameDay, startOfMonth, startOfToday, startOfWeek} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React, {useRef} from "react";
import {useListsTasksOfMultipleProjects, useProject} from "../context/TaskListFilterBarContext";
import styles from "./QuickFilterBar.module.css";
import Logger from "@/util/logger";
import cn from "classnames";
import {LuChevronLeft, LuChevronRight} from "react-icons/lu";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {isOnlyAssigneeTheAccount} from "@/util/allTasksHelper";

interface QuickFilterBarProps {
}

const logger = Logger("QuickFilterBar");

const SCROLLED_PART_OF_VISIBLE_WIDTH = 0.6;

const QuickFilterBar: React.FC<QuickFilterBarProps> = ({}) => {
    const {t} = useTranslation();
    const filterListRef = useRef<HTMLDivElement>(null);
    const {hasMoreOnLeft, hasMoreOnRight} = useHasMoreToScrollHorizontally(filterListRef);
    const project = useProject();
    const listsTasksOfMultipleProjects = useListsTasksOfMultipleProjects();
    const setQueryState = useSetQueryState();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const {data: projectWorkflowStatusListResponse, isFetching} = useRetrieveAllFromProjectQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null || listsTasksOfMultipleProjects}
    );

    const statusFilterQueryStateKey = listsTasksOfMultipleProjects ? "workflowStateGroups" : "workflowStatusIdList";
    const statusIdsOrGroupsToFilter = (groups: ProjectWorkflowStateGroup[]): string[] => listsTasksOfMultipleProjects ?
        groups :
        groups.flatMap((group) => (projectWorkflowStatusListResponse?.data.groupedProjectWorkflowStatuses[group] || []).map((tws) => tws.projectWorkflowStatusId));

    const activeStatusIdsOrGroups = statusIdsOrGroupsToFilter(["NOT_STARTED", "STARTED"]);
    const undoneStatusIdsOrGroups = statusIdsOrGroupsToFilter(["BACKLOG", "NOT_STARTED", "STARTED"]);
    const backlogStatusIdsOrGroups = statusIdsOrGroupsToFilter(["BACKLOG"]);
    const archivedStatusIdsOrGroups = statusIdsOrGroupsToFilter(["COMPLETED", "CANCELLED"]);

    const workflowStatusIdList = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const workflowStateGroups = useQueryState<ProjectWorkflowStateGroup[]>("workflowStateGroups", queryStateArrayParser);
    const selectedStatusIdsOrGroups = listsTasksOfMultipleProjects ? workflowStateGroups : workflowStatusIdList;
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser);
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const timespanStart = useQueryState<Date>("timespanStart", queryStateIsoDateParser);
    const timespanEnd = useQueryState<Date>("timespanEnd", queryStateIsoDateParser);

    const today = startOfToday();
    const isThisMonthSelected = timespanStart != null && timespanEnd != null && isSameDay(timespanStart, startOfMonth(today)) && isSameDay(timespanEnd, endOfMonth(today));
    const isThisWeekSelected = timespanStart != null && timespanEnd != null && isSameDay(timespanStart, startOfWeek(today, {weekStartsOn: 1})) && isSameDay(timespanEnd, endOfWeek(today, {weekStartsOn: 1}));
    const isActiveSelected = activeStatusIdsOrGroups && selectedStatusIdsOrGroups && JSON.stringify(activeStatusIdsOrGroups.sort()) == JSON.stringify([...selectedStatusIdsOrGroups].sort());
    const isUndoneSelected = undoneStatusIdsOrGroups && selectedStatusIdsOrGroups && JSON.stringify(undoneStatusIdsOrGroups.sort()) == JSON.stringify([...selectedStatusIdsOrGroups].sort());
    const isBacklogSelected = backlogStatusIdsOrGroups && selectedStatusIdsOrGroups && JSON.stringify(backlogStatusIdsOrGroups.sort()) == JSON.stringify([...selectedStatusIdsOrGroups].sort());
    const isAssignedToMeSelected = isOnlyAssigneeTheAccount(assigneeIds, currentAccountId);
    const isArchivedSelected = archivedStatusIdsOrGroups && selectedStatusIdsOrGroups && JSON.stringify(archivedStatusIdsOrGroups.sort()) == JSON.stringify([...selectedStatusIdsOrGroups].sort());

    logger.log({
        isThisMonthSelected,
        isThisWeekSelected,
        workflowStatusIdList,
        workflowStateGroups,
        activeStatusIdsOrGroupsSorted: activeStatusIdsOrGroups && JSON.stringify(activeStatusIdsOrGroups.sort()),
        workflowStatusIdListSorted: workflowStatusIdList && JSON.stringify(workflowStatusIdList.sort()),
        timespanStart,
        timespanEnd
    });

    const resetDateStates = () => {
        setQueryStateMultiple(
            new Map([
                ["timespanStart", undefined],
                ["hasPreciseFromDate", undefined],
                ["timespanEnd", undefined],
                ["hasPreciseToDate", undefined]
            ])
        );
    };

    const resetStatusFilter = () => {
        setQueryState(statusFilterQueryStateKey, undefined);
    };

    const setStatusFilter = (statusIdsOrGroups: string[]) => {
        setQueryState(statusFilterQueryStateKey, queryStateAnyToStringConverter(statusIdsOrGroups));
    };

    const setFilterThisMonth = () => {
        if (isThisMonthSelected) {
            resetDateStates();
            return;
        }
        const from = startOfMonth(startOfToday());
        const to = endOfMonth(startOfToday());
        setQueryStateMultiple(
            new Map([
                ["timespanStart", queryStateDateToIsoDateConverter(from)],
                ["timespanEnd", queryStateDateToIsoDateConverter(to)]
            ])
        );
    };

    const setFilterThisWeek = () => {
        if (isThisWeekSelected) {
            resetDateStates();
            return;
        }
        const from = startOfWeek(startOfToday(), {weekStartsOn: 1});
        const to = endOfWeek(startOfToday(), {weekStartsOn: 1});
        setQueryStateMultiple(
            new Map([
                ["timespanStart", queryStateDateToIsoDateConverter(from)],
                ["timespanEnd", queryStateDateToIsoDateConverter(to)]
            ])
        );
    };

    const setActiveStatusesAsFiltered = () => {
        isActiveSelected ? resetStatusFilter() : setStatusFilter?.(activeStatusIdsOrGroups);
    };

    const setUndoneStatusesAsFiltered = () => {
        isUndoneSelected ? resetStatusFilter() : setStatusFilter?.(undoneStatusIdsOrGroups);
    };

    const setBacklogStatusesAsFiltered = () => {
        isBacklogSelected ? resetStatusFilter() : setStatusFilter?.(backlogStatusIdsOrGroups);
    };

    const setArchivedStatusesAsFiltered = () => {
        isArchivedSelected ? resetStatusFilter() : setStatusFilter?.(archivedStatusIdsOrGroups);
    };

    const setAssignedToMeAsFiltered = () => {
        setQueryState("assigneeIds", isAssignedToMeSelected ? undefined : queryStateAnyToStringConverter([currentAccountId]));
    };

    const scrollFilterList = (direction: 1 | -1) => {
        const visibleWidth = filterListRef.current?.clientWidth ?? 0;
        filterListRef.current?.scrollBy({left: direction * visibleWidth * SCROLLED_PART_OF_VISIBLE_WIDTH, behavior: "smooth"});
    };

    const scrollToLeft = () => scrollFilterList(-1);

    const scrollToRight = () => scrollFilterList(1);

    return (
        <div className={styles.container}>
            <div
                ref={filterListRef}
                className={cn(styles.filterList, hasMoreOnLeft && styles.fadedOnLeft, hasMoreOnRight && styles.fadedOnRight)}
            >
                <Button
                    className={cn(styles.button, isThisWeekSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setFilterThisWeek}
                >
                    {t("quickFilterBarThisWeek")}
                </Button>
                <Button
                    className={cn(styles.button, isThisMonthSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setFilterThisMonth}
                >
                    {t("quickFilterBarThisMonth")}
                </Button>
                <Button
                    className={cn(styles.button, isActiveSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setActiveStatusesAsFiltered}
                >
                    {t("quickFilterBarActive")}
                </Button>
                <Button
                    className={cn(styles.button, isUndoneSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setUndoneStatusesAsFiltered}
                >
                    {t("quickFilterBarUndone")}
                </Button>
                <Button
                    className={cn(styles.button, isBacklogSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setBacklogStatusesAsFiltered}
                >
                    {t("quickFilterBarBacklog")}
                </Button>
                <Button
                    className={cn(styles.button, isArchivedSelected && styles.selected)}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.default}
                    onClick={setArchivedStatusesAsFiltered}
                >
                    {t("quickFilterBarArchived")}
                </Button>
                {listsTasksOfMultipleProjects && currentAccountId && (
                    <Button
                        className={cn(styles.button, isAssignedToMeSelected && styles.selected)}
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.default}
                        onClick={setAssignedToMeAsFiltered}
                    >
                        {t("quickFilterBarAssignedToMe")}
                    </Button>
                )}
            </div>
            {hasMoreOnLeft && (
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.filled}
                    className={cn(styles.scrollButton, styles.scrollLeftButton)}
                    onClick={scrollToLeft}
                    aria-label={t("quickFilterBarScrollLeft")}
                >
                    <LuChevronLeft className={"icon"}/>
                </Button>
            )}
            {hasMoreOnRight && (
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.filled}
                    className={cn(styles.scrollButton, styles.scrollRightButton)}
                    onClick={scrollToRight}
                    aria-label={t("quickFilterBarScrollRight")}
                >
                    <LuChevronRight className={"icon"}/>
                </Button>
            )}
        </div>
    );
};

export default QuickFilterBar;
