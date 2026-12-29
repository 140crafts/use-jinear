import {
    computeMonthViewPeriod,
    computeTwoDayViewPeriod,
    computeWeekViewPeriod,
    type ICalendarViewPeriod
} from "@/components/calendar/calendarUtils";
import type {ExtendedTaskFilterRequest} from "@/components/taskLists/multiViewTaskList/MultiViewTaskList";
import type {
    WorkspacePrefetchDto,
    WorkspacePrefetchMaterialFilterRequest,
    WorkspacePrefetchRequest,
    WorkspacePrefetchProjectDto
} from "@/model/be/jinear-core";
import type {AppDispatch, RootState} from "@/store";
import type {DeviceTier} from "@/util/deviceProfile";
import {api} from "@/store/api/api";
import {calendarEventApi} from "@/store/api/calendarEventApi";
import {calendarMemberApi} from "@/store/api/calendarMemberApi";
import {materialListingApi} from "@/store/api/materialListingApi";
import {noteFilterApi} from "@/store/api/noteFilterApi";
import {notebookListingApi} from "@/store/api/notebookListingApi";
import {notificationEventApi} from "@/store/api/notificationEventApi";
import {taskCustomFieldApi} from "@/store/api/taskCustomFieldApi";
import {taskListingApi} from "@/store/api/taskListingApi";
import {taskMediaApi} from "@/store/api/taskMediaApi";
import {projectApi} from "@/store/api/projectApi";
import {projectMemberApi} from "@/store/api/projectMemberApi";
import {projectWorkflowStatusApi} from "@/store/api/projectWorkflowStatusApi";
import {topicListingApi} from "@/store/api/topicListingApi";
import {workspaceActivityApi} from "@/store/api/workspaceActivityApi";
import {workspaceMediaApi} from "@/store/api/workspaceMediaApi";
import {addDays, addMonths, addWeeks, startOfDay, startOfMonth, startOfWeek} from "date-fns";

export interface PrefetchSeed {
    entry: { endpointName: string; arg: unknown; value: unknown };
    isMissingInCache: (state: RootState) => boolean;
}

interface SeedableEndpoint<TArg, TResult> {
    name: string;
    select: (arg: TArg) => (state: RootState) => { isUninitialized: boolean };
    Types: { QueryArg: TArg; ResultType: TResult };
}

const seed = <TArg, TResult>(
    endpoint: SeedableEndpoint<TArg, TResult>,
    arg: TArg,
    data: TResult | null | undefined
): PrefetchSeed[] => {
    if (!data) {
        return [];
    }
    const selectCachedQuery = endpoint.select(arg);
    return [{
        entry: {endpointName: endpoint.name, arg, value: data},
        isMissingInCache: (state) => selectCachedQuery(state).isUninitialized
    }];
};

// Upsert all entries in one action so seeding costs one store update and one render pass.
// Without a subscription, a change of the data drops an entry that no page shows instead of fetching it again.
export const seedPrefetchCache = (seeds: PrefetchSeed[]) => (dispatch: AppDispatch) => {
    dispatch(api.util.upsertQueryEntries(seeds.map(({entry}) => entry) as never));
};

export const seedMissingEntriesOfPrefetchCache = (seeds: PrefetchSeed[]) => (dispatch: AppDispatch, getState: () => RootState) => {
    const state = getState();
    dispatch(seedPrefetchCache(seeds.filter(({isMissingInCache}) => isMissingInCache(state))));
};

export const anyQueryStartedAfter = (timestamp: number) => (_dispatch: AppDispatch, getState: () => RootState): boolean =>
    Object.values(getState().api.queries).some((query) => (query?.startedTimeStamp ?? 0) > timestamp);

// Args must serialize to the exact same cache keys as the page components' queries.
// undefined fields drop out of the key, null fields do NOT (useQueryState yields null
// for absent params, so page filters carry explicit nulls).

// Calendar.tsx views default viewingDate to startOfDay(today); prev/next viewing dates
// mirror CalendarHeader navigation steps per view type.
const calendarViewingDates = (today: Date) => ({
    month: [addMonths(startOfMonth(today), -1), today, addMonths(startOfMonth(today), 1)],
    // Week periods also serve DayView, which fetches the whole containing week.
    week: [addWeeks(startOfWeek(today, {weekStartsOn: 1}), -1), today, addWeeks(startOfWeek(today, {weekStartsOn: 1}), 1)],
    twoDay: [addDays(today, -2), today, addDays(today, 2)]
});

const calendarPeriods = (tier: DeviceTier): ICalendarViewPeriod[] => {
    const today = startOfDay(new Date());
    const viewingDates = calendarViewingDates(today);
    // Low tier keeps only the period each view opens on; prev/next warmth is skipped.
    const pick = (dates: Date[]) => (tier === "low" ? [today] : dates);
    return [
        ...pick(viewingDates.month).map(computeMonthViewPeriod),
        ...pick(viewingDates.week).map(computeWeekViewPeriod),
        ...pick(viewingDates.twoDay).map(computeTwoDayViewPeriod)
    ];
};

// Root folder + the FilesSectionSideMenu quick filters (recent/images/documents/shared).
const materialFilters: WorkspacePrefetchMaterialFilterRequest[] = [
    {materialSearchSortType: null, materialSearchContentFilterType: null},
    {materialSearchSortType: "IDATE_DESC", materialSearchContentFilterType: null},
    {materialSearchSortType: "IDATE_DESC", materialSearchContentFilterType: "IMAGE"},
    {materialSearchSortType: "IDATE_DESC", materialSearchContentFilterType: "DOC"},
    {materialSearchSortType: "IDATE_DESC", materialSearchContentFilterType: "SHARED"}
];

// Low tier warms only the first few projects and skips their file listings; the project
// task list and workflow statuses stay because they back the default project route.
const LOW_TIER_PROJECT_LIMIT = 3;

export const buildPrefetchRequest = ({workspaceId, tier = "high"}: {
    workspaceId: string;
    tier?: DeviceTier;
}): WorkspacePrefetchRequest => ({
    workspaceId,
    calendarTimespans: calendarPeriods(tier).map(({periodStart, periodEnd}) => ({
        timespanStart: periodStart,
        timespanEnd: periodEnd
    })),
    // Low tier warms only the root folder, the quick filters load on demand.
    materialFilters: tier === "low" ? materialFilters.slice(0, 1) : materialFilters,
    projectLimit: tier === "low" ? LOW_TIER_PROJECT_LIMIT : null,
    includeProjectTaskMedia: tier !== "low"
});

const buildProjectSeeds = (workspaceId: string, project: WorkspacePrefetchProjectDto): PrefetchSeed[] => [
    // /tasks/:projectUsername/tasks (MultiViewTaskList); nulls mirror useQueryState defaults
    ...seed<ExtendedTaskFilterRequest, typeof project.tasks>(taskListingApi.endpoints.filterTasks, {
        page: 0,
        workspaceId,
        projectIdList: [project.projectId],
        topicIds: null,
        ownerIds: null,
        assigneeIds: null,
        collaboratorIds: null,
        workflowStatusIdList: null,
        workflowStateGroups: null,
        timespanStart: null,
        timespanEnd: null,
        hasPreciseFromDate: null,
        hasPreciseToDate: null
    }, project.tasks),
    ...seed(projectWorkflowStatusApi.endpoints.retrieveAllFromProject, {projectId: project.projectId}, project.workflowStatuses),
    // project task list filter bar (assignee/owner/collaborator + topic pickers, custom fields)
    ...seed(projectMemberApi.endpoints.retrieveProjectMembers, {projectId: project.projectId}, project.members),
    ...seed(topicListingApi.endpoints.searchProjectTopics, {projectId: project.projectId, nameOrTag: ""}, project.topics),
    ...seed(taskCustomFieldApi.endpoints.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined, {projectId: project.projectId}, project.workspaceAndProjectCustomFieldsCombined),
    // /tasks/:projectUsername/files (ProjectFileList)
    ...seed(taskMediaApi.endpoints.retrieveTaskMediaListFromProject, {projectId: project.projectId, page: 0}, project.taskMedia)
];

export const buildPrefetchSeeds = ({request, prefetch, accountId}: {
    request: WorkspacePrefetchRequest;
    prefetch: WorkspacePrefetchDto;
    accountId: string;
}): PrefetchSeed[] => {
    const {workspaceId} = request;
    return [
        // /tasks (WorkspaceTasksPage) redirects to the first project once this resolves
        ...seed(projectApi.endpoints.retrieveWorkspaceProjects, workspaceId, prefetch.workspaceProjects),
        ...seed(projectMemberApi.endpoints.retrieveMemberships, {workspaceId}, prefetch.projectMemberships),
        // /tasks/last-activities (LastWorkspaceActivitiesList)
        ...seed(workspaceActivityApi.endpoints.filterWorkspaceActivities, {workspaceId, page: 0}, prefetch.workspaceActivities),
        // /tasks/all-tasks?assigneeIds=<accountId> (Assignments -> MultiViewTaskList)
        ...seed<ExtendedTaskFilterRequest, typeof prefetch.assignedTasks>(taskListingApi.endpoints.filterTasks, {
            page: 0,
            workspaceId,
            projectIdList: undefined,
            topicIds: null,
            ownerIds: null,
            assigneeIds: [accountId],
            collaboratorIds: null,
            workflowStatusIdList: null,
            workflowStateGroups: null,
            timespanStart: null,
            timespanEnd: null,
            hasPreciseFromDate: null,
            hasPreciseToDate: null
        }, prefetch.assignedTasks),
        ...seed(topicListingApi.endpoints.retrieveTopicsOfAccountActiveProjectsGroupedByProjectId, workspaceId, prefetch.topicsOfAccountActiveProjectsGroupedByProjectId),
        // /inbox + InboxButton badge
        ...seed(notificationEventApi.endpoints.retrieveNotifications, {workspaceId, page: 0}, prefetch.notifications),
        ...seed(notificationEventApi.endpoints.retrieveUnreadNotificationCount, {workspaceId}, prefetch.unreadNotificationCount),
        // calendar + files side menus
        ...seed(calendarMemberApi.endpoints.retrieveCalendarMemberships, {workspaceId}, prefetch.calendarMemberships),
        ...seed(workspaceMediaApi.endpoints.retrieveWorkspaceMediaLimits, {workspaceId}, prefetch.workspaceMediaLimits),
        ...request.calendarTimespans.flatMap(({timespanStart, timespanEnd}, index) =>
            seed(calendarEventApi.endpoints.filterCalendarEvents, {
                workspaceId,
                taskboardIds: [],
                assigneeIds: [],
                collaboratorIds: [],
                workflowStatusIdList: [],
                timespanStart,
                timespanEnd
            }, prefetch.calendarEvents[index])
        ),
        // /files root + quick filters (FilesPage -> WorkspaceFilesPage)
        ...request.materialFilters.flatMap((materialFilter, index) =>
            seed(materialListingApi.endpoints.searchMaterial, {
                workspaceId,
                page: 0,
                parentMaterialId: null,
                ...materialFilter
            }, prefetch.materials[index])
        ),
        ...prefetch.projects.flatMap((project) => buildProjectSeeds(workspaceId, project)),
        // /notebook (useFirstAvailableNote): drafts, then each notebook in order until one has a note;
        // the per-notebook keys also back NoteHierarchyList, whose undefined parentNoteId drops out
        ...seed(notebookListingApi.endpoints.listWorkspaceNotebooks, {workspaceId, page: 0}, prefetch.notebooks),
        ...seed(noteFilterApi.endpoints.filterNotes, {workspaceId, page: 0}, prefetch.draftNotes),
        ...prefetch.notebookNotes.flatMap(({notebookId, notes}) =>
            seed(noteFilterApi.endpoints.filterNotes, {workspaceId, notebookId, page: 0}, notes)
        )
    ];
};
