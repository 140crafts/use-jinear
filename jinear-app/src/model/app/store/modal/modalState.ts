import type {DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import type {
    AccountDto,
    AppIconEnumType,
    CalendarEventDto,
    IntegrationProvider,
    NotebookDto,
    NoteTagDto,
    TaskBoardDto,
    TaskCustomFieldOptionDto,
    TaskDto,
    TaskInitializeReminderRequest,
    ProjectDto,
    ProjectMemberDto,
    ProjectWorkflowStatusDto,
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
    project?: ProjectDto;
    initialName?: string;
}

export interface ChangeTaskDateModalState extends ModalState {
    task?: TaskDto;
}

export interface ChangeTaskAssigneeModalState extends ModalState {
    task?: TaskDto;
}

export interface NewProjectModalState extends ModalState {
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
    projectIds?: string[];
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

export interface AddMemberToProjectModalState extends ModalState {
    workspace?: WorkspaceDto;
    project?: ProjectDto;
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

export interface TaskWorkflowStatusMenuState extends ModalState {
    task?: TaskDto;
    anchor?: DropdownMenuAnchor;
}

export interface NewTaskModalState extends ModalState {
    workspace?: WorkspaceDto;
    project?: ProjectDto;
    subTaskOf?: string;
    subTaskOfLabel?: string;
    initialAssignedDate?: Date;
    initialAssignedDateIsPrecise?: boolean;
    initialDueDate?: Date;
    initialDueDateIsPrecise?: boolean;
    initialRelatedFeedItemData?: IRelatedFeedItemData;
    initialBoard?: TaskBoardDto;
}

export interface ProjectPickerModalState extends ModalState {
    workspaceId?: string;
    filterActiveProjects?: boolean;
    onPick?: (project: ProjectDto) => void;
}

export interface WorkspacePickerModalState extends ModalState {
    currentWorkspaceId?: string;
    onPick?: (workspace: WorkspaceDto) => void;
}

export interface NewTaskBoardModalState extends ModalState {
    workspace?: WorkspaceDto;
    project?: ProjectDto;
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
    project?: ProjectDto;
    multiple?: boolean;
    initialSelectionOnMultiple?: TopicDto[];
    currentTopicId?: string | null;
    title?: string;
    onPick?: (pickedList: TopicDto[]) => void;
    onRemove?: () => void;
}

export interface ProjectMemberPickerModalState extends ModalState {
    workspaceId?: string;
    projectId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: ProjectMemberDto[];
    currentAccountId?: string | null;
    onPick?: (pickedList: ProjectMemberDto[]) => void;
    title?: string;
    onRemove?: () => void;
}

export interface ProjectWorkflowStatusPickerModalState extends ModalState {
    workspaceId?: string;
    projectId?: string;
    multiple?: boolean;
    initialSelectionOnMultiple?: ProjectWorkflowStatusDto[];
    onPick?: (pickedList: ProjectWorkflowStatusDto[]) => void;
}

export interface WorkspaceWideWorkflowStatusPickerModalState extends ModalState {
    workspaceId?: string;
    // Empty or omitted lists every project the account belongs to.
    onlyForProjectIds?: string[];
    // Ids rather than dtos, because a caller holding only ids cannot resolve them without
    // loading every project's statuses, which is what this modal already does.
    initialSelectionIds?: string[];
    onPick?: (pickedList: ProjectWorkflowStatusDto[]) => void;
}

export interface TaskBoardPickerModalState extends ModalState {
    workspaceId?: string;
    projectId?: string;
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

export interface ProjectPickerModalV2State extends ModalState {
    workspaceId?: string;
    multiple?: boolean;
    modalData?: ProjectDto[],
    initialSelectionOnMultiple?: ProjectDto[];
    onPick?: (pickedList: ProjectDto[]) => void;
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
    projectOrUndefinedForWorkspaceFields?: ProjectDto,
    taskCustomFieldIdToEdit?: string
}

export interface TaskCustomFieldOptionPickerModalState extends ModalState {
    projectIdOfTask?: string,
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

export interface AdminProjectMembersModalState extends ModalState {
    project?: ProjectDto;
}

export interface AdminAccountWorkspacesModalState extends ModalState {
    account?: AccountDto;
}

export interface AdminAccountProjectsModalState extends ModalState {
    account?: AccountDto;
}
