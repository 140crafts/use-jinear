import type {
    AccountDto,
    AppIconEnumType,
    CalendarEventDto,
    IntegrationProvider,
    MilestoneDto,
    NotebookDto,
    NoteTagDto,
    ProjectDto,
    ProjectPriorityType,
    ProjectStateType,
    TaskBoardDto,
    TaskCustomFieldOptionDto,
    TaskDto,
    TaskInitializeReminderRequest,
    TeamDto,
    TeamMemberDto,
    TeamWorkflowStatusDto,
    RichTextVersionDetailDto,
    TopicDto,
    WorkspaceDto,
    WorkspaceMemberDto
} from "@/model/be/jinear-core";
import type {TourManifest} from "@/model/app/tour/tourManifest";
import type {IconType} from "react-icons/lib";

export interface IRelatedFeedItemData {
    feedId: string;
    feedItemId: string;
    itemTitle?: string;
    integrationProvider?: IntegrationProvider;
}

export default interface ModalState {
    visible: boolean;
}

export interface LoginWith2FaMailModalState extends ModalState {
    rerouteDisabled?: boolean;
    autoSubmitEmail?: string;
}

export interface NotFoundModalState extends ModalState {
    imgSrc?: string;
    imgAlt?: string;
    title?: string;
    label?: string;
}

export interface NewTopicModalState extends ModalState {
    workspace?: WorkspaceDto;
    team?: TeamDto;
    initialName?: string;
}

export interface ChangeTaskWorkflowStatusModalState extends ModalState {
    task?: TaskDto;
}

export interface ChangeTaskDateModalState extends ModalState {
    task?: TaskDto;
}

export interface ChangeTaskAssigneeModalState extends ModalState {
    task?: TaskDto;
}

export interface NewTeamModalState extends ModalState {
    workspace?: WorkspaceDto;
}

export interface NotebookInitializeModalState extends ModalState {
    workspace?: WorkspaceDto;
}

export interface GlobalSearchModalState extends ModalState {
    workspaceId?: string;
    workspaceUsername?: string;
}

export interface SearchTaskModalState extends ModalState {
    workspaceId?: string;
    teamIds?: string[];
    onSelect?: (task: TaskDto) => void;
}

export interface DialogModalState extends ModalState {
    title?: string;
    content?: string;
    htmlContent?: string;
    closeButtonLabel?: string;
    confirmButtonLabel?: string;
    onConfirm?: () => void;
    onClose?: () => void;
}

export interface ReminderListModalState extends ModalState {
    task?: TaskDto;
}

export interface NewReminderDraft {
    assignedDate?: Date | null;
    hasPreciseAssignedDate?: boolean;
    dueDate?: Date | null;
    hasPreciseDueDate?: boolean;
    reminder?: TaskInitializeReminderRequest | null;
}

export interface NewReminderModalState extends ModalState {
    task?: TaskDto;
    draft?: NewReminderDraft;
    onDraftSave?: (reminder: TaskInitializeReminderRequest | null) => void;
}

export interface DatePickerModalState extends ModalState {
    title?: string;
    initialDate?: Date | null;
    dateSpanStart?: Date | null;
    dateSpanEnd?: Date | null;
    disabledBefore?: Date | null;
    disabledAfter?: Date | null;
    onDateChange?: (date: Date | null) => void;
    unpickable?: boolean;
}

export interface WorkspaceMemberInviteModalState extends ModalState {
    workspaceId?: string;
}

export interface AddMemberToTeamModalState extends ModalState {
    workspace?: WorkspaceDto;
    team?: TeamDto;
}

export interface NotificationPermissionModalState extends ModalState {
    platform: "web" | "expo-webview";
}

export interface TaskOverviewModalState extends ModalState {
    workspaceName?: string;
    taskTag?: string;
    task?: TaskDto
}

export interface TaskContextMenuState extends ModalState {
    task?: TaskDto;
    x?: number;
    y?: number;
}

export interface NewTaskModalState extends ModalState {
    workspace?: WorkspaceDto;
    team?: TeamDto;
    subTaskOf?: string;
    subTaskOfLabel?: string;
    initialAssignedDate?: Date;
    initialAssignedDateIsPrecise?: boolean;
    initialDueDate?: Date;
    initialDueDateIsPrecise?: boolean;
    initialRelatedFeedItemData?: IRelatedFeedItemData;
    initialBoard?: TaskBoardDto;
}

export interface TeamPickerModalState extends ModalState {
    workspaceId?: string;
    filterActiveTeams?: boolean;
    onPick?: (team: TeamDto) => void;
}

export interface WorkspacePickerModalState extends ModalState {
    currentWorkspaceId?: string;
    onPick?: (workspace: WorkspaceDto) => void;
}

export interface NewTaskBoardModalState extends ModalState {
    workspace?: WorkspaceDto;
    team?: TeamDto;
}

export interface BasicTextInputModalState extends ModalState {
    title?: string;
    infoText?: string;
    initialText?: string;
    inputType?: "text" | "number" | "email" | "password",
    onSubmit?: (text: string) => void;
}

export interface ConfirmEmailCodeModalState extends ModalState {
    email?: string;
    onSubmitCode?: (code: string) => Promise<void>;
    onCancel?: () => void;
}

export interface TaskTaskBoardAssignModalState extends ModalState {
    taskId?: string;
}

export interface TopicPickerModalState extends ModalState {
    workspace?: WorkspaceDto;
    team?: TeamDto;
    multiple?: boolean;
    initialSelectionOnMultiple?: TopicDto[];
    currentTopicId?: string | null;
    title?: string;
    onPick?: (pickedList: TopicDto[]) => void;
    onRemove?: () => void;
}

export interface TeamMemberPickerModalState extends ModalState {
    workspaceId?: string;
    teamId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: TeamMemberDto[];
    currentAccountId?: string | null;
    onPick?: (pickedList: TeamMemberDto[]) => void;
    title?: string;
    onRemove?: () => void;
}

export interface TeamWorkflowStatusPickerModalState extends ModalState {
    workspaceId?: string;
    teamId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: TeamWorkflowStatusDto[];
    onPick?: (pickedList: TeamWorkflowStatusDto[]) => void;
}

export interface WorkspaceWideWorkflowStatusPickerModalState extends ModalState {
    workspaceId?: string;
    // Empty or omitted lists every team the account belongs to.
    onlyForTeamIds?: string[];
    // Ids rather than dtos, because a caller holding only ids cannot resolve them without
    // loading every team's statuses, which is what this modal already does.
    initialSelectionIds?: string[];
    onPick?: (pickedList: TeamWorkflowStatusDto[]) => void;
}

export interface TaskBoardPickerModalState extends ModalState {
    workspaceId?: string;
    teamId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: TaskBoardDto[];
    onPick?: (pickedList: TaskBoardDto[]) => void;
}

export interface UpgradeWorkspacePlanModalState extends ModalState {
    workspaceId?: string;
}

export interface NewMailIntegrationModalState extends ModalState {
    workspaceId?: string;
}

export interface IntegrationFeedItemDetailModalState extends ModalState {
    workspace?: WorkspaceDto;
    feedId?: string;
    itemId?: string;
    title?: string | null;
}

export interface WorkspaceMemberPickerModalState extends ModalState {
    workspaceId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: WorkspaceMemberDto[];
    onPick?: (pickedList: WorkspaceMemberDto[]) => void;
    deselectable?: boolean;
    onDeselect?: () => void;
}

export interface NewCalendarIntegrationModalState extends ModalState {
    workspaceId?: string;
}

export interface CalendarExternalEventViewModalState extends ModalState {
    workspaceId?: string;
    calendarEventDto?: CalendarEventDto;
}

export interface CalendarShareEventsModalState extends ModalState {
    workspaceId?: string;
}

export interface ChannelSettingsModalState extends ModalState {
    workspaceName?: string;
    channelId?: string;
    workspaceId?: string;
}

export interface NewChannelModalState extends ModalState {
    workspaceId?: string;
}

export interface ConversationSettingsModalState extends ModalState {
    workspaceId?: string;
    conversationId?: string;
}

export interface ChannelListModalState extends ModalState {
    workspaceId?: string;
}

export interface NewConversationModalState extends ModalState {
    workspaceId?: string;
    workspaceName?: string;
}

export interface NewProjectModalState extends ModalState {
    workspace?: WorkspaceDto;
}

export interface TeamPickerModalV2State extends ModalState {
    workspaceId?: string;
    multiple?: boolean;
    modalData?: TeamDto[],
    initialSelectionOnMultiple?: TeamDto[];
    onPick?: (pickedList: TeamDto[]) => void;
}

export interface ProjectPrioritySelectModalState extends ModalState {
    onPick?: (picked: ProjectPriorityType) => void;
}

export interface ProjectStateSelectModalState extends ModalState {
    onPick?: (picked: ProjectStateType) => void;
}

export interface ProjectAndMilestonePickerModalState extends ModalState {
    workspaceId?: string,
    initialProject?: ProjectDto | null,
    initialMilestone?: MilestoneDto | null,
    onPick?: ({project, milestone}: { project: ProjectDto, milestone: MilestoneDto }) => void;
    onUnpick?: (projectUnpicked: boolean, milestoneUnpicked: boolean) => void
}

export interface NewMilestoneModalState extends ModalState {
    project?: ProjectDto,
}

export interface NewCustomProjectDomainModalState extends ModalState {
    projectId?: string,
}

export interface PasswordChangeModalState extends ModalState {
    forced?: boolean,
}

export interface TourModalState extends ModalState {
    manifest?: TourManifest;
}

export interface NotebookPickerModalState extends ModalState {
    workspaceId?: string,
    onPick?: (notebook: NotebookDto) => void
}

export interface NoteTagPickerModalState extends ModalState {
    notebookId?: string,
    initialSelection?: NoteTagDto[],
    onPick?: (pickedList: NoteTagDto[]) => void
}

export interface NoteHistoryModalState extends ModalState {
    workspace?: WorkspaceDto,
    richTextId?: string,
    noteTitle?: string,
    onRestore?: (version: RichTextVersionDetailDto) => void
}

export interface TaskCustomFieldEditorModalState extends ModalState {
    workspace?: WorkspaceDto,
    teamOrUndefinedForWorkspaceFields?: TeamDto,
    taskCustomFieldIdToEdit?: string
}

export interface TaskCustomFieldOptionPickerModalState extends ModalState {
    teamIdOfTask?: string,
    taskCustomFieldId?: string,
    initiallyPickedOptionIds?: string[],
    onSubmitPickedOptions?: (pickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void
}

export interface PickedIconAndColor {
    icon: AppIconEnumType | null,
    hexColorWithoutHash: string | null
}

export interface IconAndColorPickerModalState extends ModalState {
    initiallyPickedIcon?: AppIconEnumType | null,
    initiallyPickedHexColorWithoutHash?: string | null,
    iconShownWhenNoIconIsPicked?: IconType,
    scaleOfIconsFromIconMap?: number,
    onSubmitPickedIconAndColor?: (pickedIconAndColor: PickedIconAndColor) => void
}

export interface MaterialFolderPickerModalState extends ModalState {
    workspaceId?: string,
    onPick?: (pickedMaterialId?: string) => void,
    title?: string
}

export interface IPresignedUploadData {
    relatedObjectId: string,
    presignedUrl: string,
    file: File,
    onComplete: () => void
}

export type UploadStatus = "QUEUED" | "DONE" | "FAILED";

export interface IUploadQueueItem extends IPresignedUploadData {
    status: UploadStatus
}

export interface UploadStatusModalState extends ModalState {
    minimized?: boolean,
    mouseOver?: boolean,
    presignedUploadData?: IUploadQueueItem[]
}

export interface MaterialAccessModalState extends ModalState {
    materialId?: string,
    resetList: () => void
}

export interface AdminAccountPickerModalState extends ModalState {
    workspaceId?: string;
    onPick?: (account: AccountDto) => void;
}

export interface AdminWorkspacePickerModalState extends ModalState {
    onPick?: (workspace: WorkspaceDto) => void;
}

export interface AdminWorkspaceMembersModalState extends ModalState {
    workspace?: WorkspaceDto;
}

export interface AdminWorkspaceTierModalState extends ModalState {
    workspace?: WorkspaceDto;
}

export interface AdminTeamMembersModalState extends ModalState {
    team?: TeamDto;
}

export interface AdminAccountWorkspacesModalState extends ModalState {
    account?: AccountDto;
}

export interface AdminAccountTeamsModalState extends ModalState {
    account?: AccountDto;
}
