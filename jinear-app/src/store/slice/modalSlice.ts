import {createSlice, type PayloadAction} from "@reduxjs/toolkit";
import type ModalState from "@/model/app/store/modal/modalState";
import type {
    AddMemberToProjectModalState,
    AdminAccountPickerModalState,
    AdminAccountProjectsModalState,
    AdminAccountWorkspacesModalState,
    AdminProjectMembersModalState,
    AdminWorkspaceMembersModalState,
    AdminWorkspacePickerModalState,
    AdminWorkspaceTierModalState,
    BasicTextInputModalState,
    ConfirmEmailCodeModalState,
    CalendarExternalEventViewModalState,
    CalendarShareEventsModalState,
    ChangeTaskAssigneeModalState,
    ChangeTaskDateModalState,
    ChangeTaskWorkflowStatusModalState,
    ChannelListModalState,
    ChannelSettingsModalState,
    ConversationSettingsModalState,
    DatePickerModalState,
    DialogModalState,
    IntegrationFeedItemDetailModalState, IPresignedUploadData, IUploadQueueItem,
    LoginWith2FaMailModalState, MaterialAccessModalState, MaterialFolderPickerModalState,
    NewCalendarIntegrationModalState,
    NewChannelModalState,
    NewConversationModalState,
    NewMailIntegrationModalState,
    NewReminderModalState,
    NewTaskBoardModalState,
    NewTaskModalState,
    NewProjectModalState,
    NewTopicModalState,
    NotebookInitializeModalState,
    NotebookPickerModalState,
    NoteTagPickerModalState,
    NoteHistoryModalState,
    TaskCustomFieldEditorModalState,
    TaskCustomFieldOptionPickerModalState,
    IconAndColorPickerModalState,
    NotFoundModalState,
    NotificationPermissionModalState,
    PasswordChangeModalState,
    ReminderListModalState,
    GlobalSearchModalState,
    SearchTaskModalState,
    TaskBoardPickerModalState,
    TaskOverviewModalState,
    TaskContextMenuState,
    TaskTaskBoardAssignModalState,
    ProjectMemberPickerModalState,
    ProjectPickerModalState,
    ProjectPickerModalV2State,
    ProjectWorkflowStatusPickerModalState,
    TopicPickerModalState,
    TourModalState,
    UpgradeWorkspacePlanModalState,
    UploadStatus,
    UploadStatusModalState,
    WorkspaceMemberInviteModalState,
    WorkspaceMemberPickerModalState,
    WorkspacePickerModalState,
    WorkspaceWideWorkflowStatusPickerModalState
} from "@/model/app/store/modal/modalState";
import {accountApi} from "@/api/accountApi";
import type {RootState} from "@/store";


const initialState = {
    loginWith2FaMailModal: {
        visible: false,
        rerouteDisabled: false
    },
    loadingModal: {
        visible: false
    },
    notFoundModal: {
        visible: false,
        imgSrc: "/images/gif/sad-doge.gif",
        imgAlt: "Illustration for not found modal. Sad doge gif.",
        title: undefined,
        label: undefined
    },
    newTaskModal: {
        visible: false
    },
    newTopicModal: {
        visible: false
    },
    changeTaskWorkflowStatusModal: {
        visible: false
    },
    changeTaskDateModal: {
        visible: false,
        dateType: "assigned"
    },
    changeTaskAssigneeModal: {
        visible: false
    },
    newWorkspaceModal: {
        visible: false
    },
    newProjectModal: {
        visible: false,
        workspace: undefined
    },
    notebookInitializeModal: {
        visible: false,
        workspace: undefined
    },
    searchTaskModal: {
        visible: false
    },
    globalSearchModal: {
        visible: false
    },
    dialogModal: {
        visible: false
    },
    reminderListModal: {
        visible: false
    },
    newReminderModal: {
        visible: false
    },
    datePickerModal: {
        visible: false
    },
    workspaceMemberInviteModal: {
        visible: false
    },
    addMemberToProjectModal: {
        visible: false
    },
    notificationPermissionModal: {
        visible: false,
        platform: "web"
    },
    taskOverviewModal: {
        visible: false
    },
    taskContextMenu: {
        visible: false
    },
    projectPickerModal: {
        visible: false
    },
    workspacePickerModal: {
        visible: false
    },
    newTaskBoardModal: {
        visible: false
    },
    basicTextInputModal: {
        visible: false
    },
    confirmEmailCodeModal: {
        visible: false
    },
    taskTaskBoardAssignModal: {
        visible: false
    },
    topicPickerModal: {
        visible: false
    },
    projectMemberPickerModal: {
        visible: false
    },
    projectWorkflowStatusPickerModal: {
        visible: false
    },
    workspaceWideWorkflowStatusPickerModal: {
        visible: false
    },
    taskBoardPickerModal: {
        visible: false
    },
    upgradeWorkspacePlanModal: {
        visible: false
    },
    accountProfileModal: {
        visible: false
    },
    themePickerModal: {
        visible: false
    },
    whatsNewModal: {
        visible: false
    },
    deviceOfflineModal: {
        visible: false
    },
    newMailIntegrationModal: {
        visible: false
    },
    integrationFeedItemDetailModal: {
        visible: false
    },
    workspaceMemberPickerModal: {
        visible: false
    },
    newCalendarIntegrationModal: {
        visible: false
    },
    calendarExternalEventViewModal: {
        visible: false
    },
    calendarShareEventsModal: {
        visible: false
    },
    channelSettingsModal: {
        visible: false
    },
    newChannelModal: {
        visible: false
    },
    conversationSettingsModal: {
        visible: false
    },
    channelListModal: {
        visible: false
    },
    newConversationModal: {
        visible: false
    },
    installPwaInstructionsModal: {
        visible: false
    },
    projectPickerModalV2: {
        visible: false
    },
    passwordChangeModal: {
        visible: false
    },
    tourModal: {
        visible: false
    },
    feedbackModal: {
        visible: false
    },
    materialFolderPickerModal: {
        visible: false
    },
    notebookPickerModal: {
        visible: false
    },
    noteTagPickerModal: {
        visible: false
    },
    noteHistoryModal: {
        visible: false
    },
    taskCustomFieldEditorModal: {
        visible: false
    },
    taskCustomFieldOptionPickerModal: {
        visible: false
    },
    iconAndColorPickerModal: {
        visible: false
    },
    uploadStatusModal: {
        visible: false
    },
    materialAccessModal: {
        visible: false,
        resetList: () => {
        }
    },
    adminAccountPickerModal: {
        visible: false
    },
    adminWorkspacePickerModal: {
        visible: false
    },
    adminCreateWorkspaceModal: {
        visible: false
    },
    adminWorkspaceMembersModal: {
        visible: false
    },
    adminWorkspaceTierModal: {
        visible: false
    },
    adminCreateProjectModal: {
        visible: false
    },
    adminProjectMembersModal: {
        visible: false
    },
    adminCreateAccountModal: {
        visible: false
    },
    adminAccountWorkspacesModal: {
        visible: false
    },
    adminAccountProjectsModal: {
        visible: false
    }
} as {
    loginWith2FaMailModal: null | LoginWith2FaMailModalState;
    loadingModal: null | ModalState;
    notFoundModal: null | NotFoundModalState;
    newTaskModal: null | NewTaskModalState;
    newTopicModal: null | NewTopicModalState;
    changeTaskWorkflowStatusModal: null | ChangeTaskWorkflowStatusModalState;
    changeTaskDateModal: null | ChangeTaskDateModalState;
    changeTaskAssigneeModal: null | ChangeTaskAssigneeModalState;
    newWorkspaceModal: null | ModalState;
    newProjectModal: null | NewProjectModalState;
    notebookInitializeModal: null | NotebookInitializeModalState;
    searchTaskModal: null | SearchTaskModalState;
    globalSearchModal: null | GlobalSearchModalState;
    dialogModal: null | DialogModalState;
    reminderListModal: null | ReminderListModalState;
    newReminderModal: null | NewReminderModalState;
    datePickerModal: null | DatePickerModalState;
    workspaceMemberInviteModal: null | WorkspaceMemberInviteModalState;
    addMemberToProjectModal: null | AddMemberToProjectModalState;
    notificationPermissionModal: null | NotificationPermissionModalState;
    taskOverviewModal: null | TaskOverviewModalState;
    taskContextMenu: null | TaskContextMenuState;
    projectPickerModal: null | ProjectPickerModalState;
    workspacePickerModal: null | WorkspacePickerModalState;
    newTaskBoardModal: null | NewTaskBoardModalState;
    basicTextInputModal: null | BasicTextInputModalState;
    confirmEmailCodeModal: null | ConfirmEmailCodeModalState;
    taskTaskBoardAssignModal: null | TaskTaskBoardAssignModalState;
    topicPickerModal: null | TopicPickerModalState;
    projectMemberPickerModal: null | ProjectMemberPickerModalState;
    projectWorkflowStatusPickerModal: null | ProjectWorkflowStatusPickerModalState;
    workspaceWideWorkflowStatusPickerModal: null | WorkspaceWideWorkflowStatusPickerModalState;
    taskBoardPickerModal: null | TaskBoardPickerModalState;
    upgradeWorkspacePlanModal: null | UpgradeWorkspacePlanModalState;
    accountProfileModal: null | ModalState;
    themePickerModal: null | ModalState;
    whatsNewModal: null | ModalState;
    deviceOfflineModal: null | ModalState;
    newMailIntegrationModal: null | NewMailIntegrationModalState;
    integrationFeedItemDetailModal: null | IntegrationFeedItemDetailModalState;
    workspaceMemberPickerModal: null | WorkspaceMemberPickerModalState;
    newCalendarIntegrationModal: null | NewCalendarIntegrationModalState;
    calendarExternalEventViewModal: null | CalendarExternalEventViewModalState;
    calendarShareEventsModal: null | CalendarShareEventsModalState;
    channelSettingsModal: null | ChannelSettingsModalState;
    newChannelModal: null | NewChannelModalState;
    conversationSettingsModal: null | ConversationSettingsModalState;
    channelListModal: null | ChannelListModalState;
    newConversationModal: null | NewConversationModalState;
    installPwaInstructionsModal: null | ModalState;
    projectPickerModalV2: null | ProjectPickerModalV2State;
    passwordChangeModal: null | PasswordChangeModalState,
    tourModal: null | TourModalState,
    feedbackModal: null | ModalState,
    materialFolderPickerModal: null | MaterialFolderPickerModalState,
    notebookPickerModal: null | NotebookPickerModalState,
    noteTagPickerModal: null | NoteTagPickerModalState,
    noteHistoryModal: null | NoteHistoryModalState,
    taskCustomFieldEditorModal: null | TaskCustomFieldEditorModalState,
    taskCustomFieldOptionPickerModal: null | TaskCustomFieldOptionPickerModalState,
    iconAndColorPickerModal: null | IconAndColorPickerModalState,
    uploadStatusModal: null | UploadStatusModalState;
    materialAccessModal: null | MaterialAccessModalState;
    adminAccountPickerModal: null | AdminAccountPickerModalState;
    adminWorkspacePickerModal: null | AdminWorkspacePickerModalState;
    adminCreateWorkspaceModal: null | ModalState;
    adminWorkspaceMembersModal: null | AdminWorkspaceMembersModalState;
    adminWorkspaceTierModal: null | AdminWorkspaceTierModalState;
    adminCreateProjectModal: null | ModalState;
    adminProjectMembersModal: null | AdminProjectMembersModalState;
    adminCreateAccountModal: null | ModalState;
    adminAccountWorkspacesModal: null | AdminAccountWorkspacesModalState;
    adminAccountProjectsModal: null | AdminAccountProjectsModalState;
};

const toQueuedUploadItem = (uploadData: IPresignedUploadData): IUploadQueueItem => ({...uploadData, status: "QUEUED"});

const slice = createSlice({
    name: "modal",
    initialState,
    reducers: {
        changeLoginWith2FaMailModalVisibility: (state, action: PayloadAction<LoginWith2FaMailModalState>) => {
            state.loginWith2FaMailModal = action.payload;
        },
        changeLoadingModalVisibility: (state, action: PayloadAction<ModalState>) => {
            state.loadingModal = action.payload;
        },
        popNotFoundModal: (state, action: PayloadAction<NotFoundModalState>) => {
            state.notFoundModal = {
                ...state.notFoundModal,
                ...action.payload,
                visible: true
            };
        },
        closeNotFoundModal: (state, action: PayloadAction<void>) => {
            state.notFoundModal = initialState.notFoundModal;
        },
        popNewTaskModal: (state, action: PayloadAction<NewTaskModalState>) => {
            state.newTaskModal = {...action.payload, visible: true};
        },
        popNewTaskWithSubtaskRelationModal: (state, action: PayloadAction<NewTaskModalState>) => {
            state.newTaskModal = {...action.payload, visible: true};
        },
        closeNewTaskModal: (state, action: PayloadAction<void>) => {
            state.newTaskModal = initialState.newTaskModal;
        },
        popNewTopicModal: (state, action: PayloadAction<NewTopicModalState>) => {
            state.newTopicModal = {...action.payload, visible: true};
        },
        closeNewTopicModal: (state, action: PayloadAction<void>) => {
            state.newTopicModal = {visible: false};
        },
        popChangeTaskWorkflowStatusModal: (state, action: PayloadAction<ChangeTaskWorkflowStatusModalState>) => {
            state.changeTaskWorkflowStatusModal = {
                visible: true,
                task: action.payload.task
            };
        },
        closeChangeTaskWorkflowStatusModal: (state, action: PayloadAction<void>) => {
            state.changeTaskWorkflowStatusModal = {visible: false};
        },


        popChangeTaskDateModal: (state, action: PayloadAction<ChangeTaskDateModalState>) => {
            state.changeTaskDateModal = {...action.payload, visible: true};
        },
        closeChangeTaskDateModal: (state, action: PayloadAction<void>) => {
            state.changeTaskDateModal = initialState.changeTaskDateModal;
        },

        popChangeTaskAssigneeModal: (state, action: PayloadAction<ChangeTaskAssigneeModalState>) => {
            state.changeTaskAssigneeModal = {...action.payload, visible: true};
        },
        closeChangeTaskAssigneeModal: (state, action: PayloadAction<void>) => {
            state.changeTaskAssigneeModal = initialState.changeTaskAssigneeModal;
        },

        popNewWorkspaceModal: (state, action: PayloadAction<void>) => {
            state.newWorkspaceModal = {visible: true};
        },
        closeNewWorkspaceModal: (state, action: PayloadAction<void>) => {
            state.newWorkspaceModal = initialState.newWorkspaceModal;
        },

        popNewProjectModal: (state, action: PayloadAction<NewProjectModalState>) => {
            state.newProjectModal = {visible: true, workspace: action.payload.workspace};
        },
        closeNewProjectModal: (state, action: PayloadAction<void>) => {
            state.newProjectModal = initialState.newProjectModal;
        },
        popNotebookInitializeModal: (state, action: PayloadAction<NotebookInitializeModalState>) => {
            state.notebookInitializeModal = {visible: true, workspace: action.payload.workspace};
        },
        closeNotebookInitializeModal: (state, action: PayloadAction<void>) => {
            state.notebookInitializeModal = initialState.notebookInitializeModal;
        },

        popDialogModal: (state, action: PayloadAction<DialogModalState>) => {
            state.dialogModal = {...action.payload, visible: true};
        },
        closeDialogModal: (state, action: PayloadAction<void>) => {
            state.dialogModal = initialState.dialogModal;
        },

        popSearchTaskModal: (state, action: PayloadAction<SearchTaskModalState>) => {
            state.searchTaskModal = {...action.payload, visible: true};
        },
        closeSearchTaskModal: (state, action: PayloadAction<void>) => {
            state.searchTaskModal = initialState.searchTaskModal;
        },

        popGlobalSearchModal: (state, action: PayloadAction<GlobalSearchModalState>) => {
            state.globalSearchModal = {...action.payload, visible: true};
        },
        closeGlobalSearchModal: (state, action: PayloadAction<void>) => {
            state.globalSearchModal = initialState.globalSearchModal;
        },

        popReminderListModal: (state, action: PayloadAction<ReminderListModalState>) => {
            state.reminderListModal = {...action.payload, visible: true};
        },
        closeReminderListModal: (state, action: PayloadAction<void>) => {
            state.reminderListModal = initialState.reminderListModal;
        },

        popNewReminderModal: (state, action: PayloadAction<NewReminderModalState>) => {
            state.newReminderModal = {...action.payload, visible: true};
        },
        closeNewReminderModal: (state, action: PayloadAction<void>) => {
            state.newReminderModal = initialState.newReminderModal;
        },

        popDatePickerModal: (state, action: PayloadAction<DatePickerModalState>) => {
            state.datePickerModal = {...action.payload, visible: true};
        },
        closeDatePickerModal: (state, action: PayloadAction<void>) => {
            state.datePickerModal = initialState.datePickerModal;
        },

        popWorkspaceMemberInviteModal: (state, action: PayloadAction<WorkspaceMemberInviteModalState>) => {
            state.workspaceMemberInviteModal = {...action.payload, visible: true};
        },
        closeWorkspaceMemberInviteModal: (state, action: PayloadAction<void>) => {
            state.workspaceMemberInviteModal = initialState.workspaceMemberInviteModal;
        },

        popAddMemberToProjectModal: (state, action: PayloadAction<AddMemberToProjectModalState>) => {
            state.addMemberToProjectModal = {...action.payload, visible: true};
        },
        closeAddMemberToProjectModal: (state, action: PayloadAction<void>) => {
            state.addMemberToProjectModal = initialState.addMemberToProjectModal;
        },
        popNotificationPermissionModal: (state, action: PayloadAction<NotificationPermissionModalState>) => {
            state.notificationPermissionModal = {...action.payload, visible: true};
        },
        closeNotificationPermissionModal: (state, action: PayloadAction<void>) => {
            state.notificationPermissionModal = initialState.notificationPermissionModal;
        },

        popTaskOverviewModal: (state, action: PayloadAction<TaskOverviewModalState>) => {
            state.taskOverviewModal = {...action.payload, visible: true};
        },
        closeTaskOverviewModal: (state, action: PayloadAction<void>) => {
            state.taskOverviewModal = initialState.taskOverviewModal;
        },

        popTaskContextMenu: (state, action: PayloadAction<TaskContextMenuState>) => {
            state.taskContextMenu = {...action.payload, visible: true};
        },
        closeTaskContextMenu: (state, action: PayloadAction<void>) => {
            state.taskContextMenu = initialState.taskContextMenu;
        },

        popProjectPickerModal: (state, action: PayloadAction<ProjectPickerModalState>) => {
            state.projectPickerModal = {...action.payload, visible: true};
        },
        closeProjectPickerModal: (state, action: PayloadAction<void>) => {
            state.projectPickerModal = initialState.projectPickerModal;
        },

        popWorkspacePickerModal: (state, action: PayloadAction<WorkspacePickerModalState>) => {
            state.workspacePickerModal = {...action.payload, visible: true};
        },
        closeWorkspacePickerModal: (state, action: PayloadAction<void>) => {
            state.workspacePickerModal = initialState.workspacePickerModal;
        },

        popNewTaskBoardModal: (state, action: PayloadAction<NewTaskBoardModalState>) => {
            state.newTaskBoardModal = {...action.payload, visible: true};
        },
        closeNewTaskBoardModal: (state, action: PayloadAction<void>) => {
            state.newTaskBoardModal = initialState.newTaskBoardModal;
        },

        popBasicTextInputModal: (state, action: PayloadAction<BasicTextInputModalState>) => {
            state.basicTextInputModal = {...action.payload, visible: true};
        },
        closeBasicTextInputModal: (state, action: PayloadAction<void>) => {
            state.basicTextInputModal = initialState.basicTextInputModal;
        },

        popConfirmEmailCodeModal: (state, action: PayloadAction<ConfirmEmailCodeModalState>) => {
            state.confirmEmailCodeModal = {...action.payload, visible: true};
        },
        closeConfirmEmailCodeModal: (state, action: PayloadAction<void>) => {
            state.confirmEmailCodeModal = initialState.confirmEmailCodeModal;
        },

        popTaskTaskBoardAssignModal: (state, action: PayloadAction<TaskTaskBoardAssignModalState>) => {
            state.taskTaskBoardAssignModal = {...action.payload, visible: true};
        },
        closeTaskTaskBoardAssignModal: (state, action: PayloadAction<void>) => {
            state.taskTaskBoardAssignModal = initialState.taskTaskBoardAssignModal;
        },

        popTopicPickerModal: (state, action: PayloadAction<TopicPickerModalState>) => {
            state.topicPickerModal = {...action.payload, visible: true};
        },
        closeTopicPickerModal: (state, action: PayloadAction<void>) => {
            state.topicPickerModal = initialState.topicPickerModal;
        },

        popProjectMemberPickerModal: (state, action: PayloadAction<ProjectMemberPickerModalState>) => {
            state.projectMemberPickerModal = {...action.payload, visible: true};
        },
        closeProjectMemberPickerModal: (state, action: PayloadAction<void>) => {
            state.projectMemberPickerModal = initialState.projectMemberPickerModal;
        },

        popProjectWorkflowStatusPickerModal: (state, action: PayloadAction<ProjectWorkflowStatusPickerModalState>) => {
            state.projectWorkflowStatusPickerModal = {...action.payload, visible: true};
        },
        closeProjectWorkflowStatusPickerModal: (state, action: PayloadAction<void>) => {
            state.projectWorkflowStatusPickerModal = initialState.projectWorkflowStatusPickerModal;
        },

        popWorkspaceWideWorkflowStatusPickerModal: (state, action: PayloadAction<WorkspaceWideWorkflowStatusPickerModalState>) => {
            state.workspaceWideWorkflowStatusPickerModal = {...action.payload, visible: true};
        },
        closeWorkspaceWideWorkflowStatusPickerModal: (state, action: PayloadAction<void>) => {
            state.workspaceWideWorkflowStatusPickerModal = initialState.workspaceWideWorkflowStatusPickerModal;
        },

        popBoardPickerModal: (state, action: PayloadAction<TaskBoardPickerModalState>) => {
            state.taskBoardPickerModal = {...action.payload, visible: true};
        },
        closeBoardPickerModal: (state, action: PayloadAction<void>) => {
            state.taskBoardPickerModal = initialState.taskBoardPickerModal;
        },

        popUpgradeWorkspacePlanModal: (state, action: PayloadAction<UpgradeWorkspacePlanModalState>) => {
            state.upgradeWorkspacePlanModal = {...action.payload, visible: true};
        },
        closeUpgradeWorkspacePlanModal: (state, action: PayloadAction<void>) => {
            state.upgradeWorkspacePlanModal = initialState.upgradeWorkspacePlanModal;
        },

        popAccountProfileModal: (state, action: PayloadAction<void>) => {
            state.accountProfileModal = {visible: true};
        },
        closeAccountProfileModal: (state, action: PayloadAction<void>) => {
            state.accountProfileModal = initialState.accountProfileModal;
        },

        popWhatsNewModal: (state, action: PayloadAction<void>) => {
            state.whatsNewModal = {visible: true};
        },
        closeWhatsNewModal: (state, action: PayloadAction<void>) => {
            state.whatsNewModal = initialState.whatsNewModal;
        },

        popThemePickerModal: (state, action: PayloadAction<void>) => {
            state.themePickerModal = {visible: true};
        },
        closeThemePickerModal: (state, action: PayloadAction<void>) => {
            state.themePickerModal = initialState.themePickerModal;
        },

        popDeviceOfflineModal: (state, action: PayloadAction<void>) => {
            state.deviceOfflineModal = {visible: true};
        },
        closeDeviceOfflineModal: (state, action: PayloadAction<void>) => {
            state.deviceOfflineModal = initialState.deviceOfflineModal;
        },

        popNewMailIntegrationModal: (state, action: PayloadAction<NewMailIntegrationModalState>) => {
            state.newMailIntegrationModal = {visible: true, workspaceId: action.payload.workspaceId};
        },
        closeNewMailIntegrationModal: (state, action: PayloadAction<void>) => {
            state.newMailIntegrationModal = initialState.newMailIntegrationModal;
        },

        popIntegrationFeedItemDetailModal: (state, action: PayloadAction<IntegrationFeedItemDetailModalState>) => {
            state.integrationFeedItemDetailModal = {...action.payload, visible: true};
        },
        closeIntegrationFeedItemDetailModal: (state, action: PayloadAction<void>) => {
            state.integrationFeedItemDetailModal = initialState.integrationFeedItemDetailModal;
        },

        popWorkspaceMemberPickerModal: (state, action: PayloadAction<WorkspaceMemberPickerModalState>) => {
            state.workspaceMemberPickerModal = {...action.payload, visible: true};
        },
        closeWorkspaceMemberPickerModal: (state, action: PayloadAction<void>) => {
            state.workspaceMemberPickerModal = initialState.workspaceMemberPickerModal;
        },

        popNewCalendarIntegrationModal: (state, action: PayloadAction<NewCalendarIntegrationModalState>) => {
            state.newCalendarIntegrationModal = {visible: true, workspaceId: action.payload.workspaceId};
        },
        closeNewCalendarIntegrationModal: (state, action: PayloadAction<void>) => {
            state.newCalendarIntegrationModal = initialState.newMailIntegrationModal;
        },

        popCalendarExternalEventViewModal: (state, action: PayloadAction<CalendarExternalEventViewModalState>) => {
            state.calendarExternalEventViewModal = {...action.payload, visible: true};
        },
        closeCalendarExternalEventViewModal: (state, action: PayloadAction<void>) => {
            state.calendarExternalEventViewModal = initialState.calendarExternalEventViewModal;
        },

        popCalendarShareEventsModal: (state, action: PayloadAction<CalendarShareEventsModalState>) => {
            state.calendarShareEventsModal = {...action.payload, visible: true};
        },
        closeCalendarShareEventsModal: (state, action: PayloadAction<void>) => {
            state.calendarShareEventsModal = initialState.calendarShareEventsModal;
        },

        popChannelSettingsModal: (state, action: PayloadAction<ChannelSettingsModalState>) => {
            state.channelSettingsModal = {...action.payload, visible: true};
        },
        closeChannelSettingsModal: (state, action: PayloadAction<void>) => {
            state.channelSettingsModal = initialState.channelSettingsModal;
        },

        popNewChannelModal: (state, action: PayloadAction<NewChannelModalState>) => {
            state.newChannelModal = {...action.payload, visible: true};
        },
        closeNewChannelModal: (state, action: PayloadAction<void>) => {
            state.newChannelModal = initialState.newChannelModal;
        },

        popConversationSettingsModal: (state, action: PayloadAction<ConversationSettingsModalState>) => {
            state.conversationSettingsModal = {...action.payload, visible: true};
        },
        closeConversationSettingsModal: (state, action: PayloadAction<void>) => {
            state.conversationSettingsModal = initialState.conversationSettingsModal;
        },

        popChannelListModal: (state, action: PayloadAction<ChannelListModalState>) => {
            state.channelListModal = {...action.payload, visible: true};
        },
        closeChannelListModal: (state, action: PayloadAction<void>) => {
            state.channelListModal = initialState.channelListModal;
        },

        popNewConversationModal: (state, action: PayloadAction<NewConversationModalState>) => {
            state.newConversationModal = {...action.payload, visible: true};
        },
        closeNewConversationModal: (state, action: PayloadAction<void>) => {
            state.newConversationModal = initialState.newConversationModal;
        },

        popInstallPwaInstructionsModal: (state, action: PayloadAction<void>) => {
            state.installPwaInstructionsModal = {visible: true};
        },
        closeInstallPwaInstructionsModal: (state, action: PayloadAction<void>) => {
            state.installPwaInstructionsModal = initialState.installPwaInstructionsModal;
        },

        popProjectPickerModalV2: (state, action: PayloadAction<ProjectPickerModalV2State>) => {
            state.projectPickerModalV2 = {...action.payload, visible: true};
        },
        closeProjectPickerModalV2: (state, action: PayloadAction<void>) => {
            state.projectPickerModalV2 = initialState.projectPickerModalV2;
        },

        popPasswordChangeModal: (state, action: PayloadAction<PasswordChangeModalState>) => {
            state.passwordChangeModal = {...action.payload, visible: true};
        },
        closePasswordChangeModal: (state, action: PayloadAction<void>) => {
            state.passwordChangeModal = initialState.passwordChangeModal;
        },

        popTourModal: (state, action: PayloadAction<Omit<TourModalState, "visible">>) => {
            state.tourModal = {...action.payload, visible: true};
        },
        closeTourModal: (state, action: PayloadAction<void>) => {
            state.tourModal = initialState.tourModal;
        },

        popFeedbackModal: (state, action: PayloadAction<ModalState>) => {
            state.feedbackModal = {...action.payload, visible: true};
        },
        closeFeedbackModal: (state, action: PayloadAction<void>) => {
            state.feedbackModal = initialState.passwordChangeModal;
        },

        popMaterialFolderPickerModal: (state, action: PayloadAction<MaterialFolderPickerModalState>) => {
            state.materialFolderPickerModal = {...action.payload, visible: true};
        },
        closeMaterialFolderPickerModal: (state, action: PayloadAction<void>) => {
            state.materialFolderPickerModal = initialState.materialFolderPickerModal;
        },

        popNotebookPickerModal: (state, action: PayloadAction<NotebookPickerModalState>) => {
            state.notebookPickerModal = {...action.payload, visible: true};
        },
        closeNotebookPickerModal: (state, action: PayloadAction<void>) => {
            state.notebookPickerModal = initialState.notebookPickerModal;
        },
        popNoteTagPickerModal: (state, action: PayloadAction<NoteTagPickerModalState>) => {
            state.noteTagPickerModal = {...action.payload, visible: true};
        },
        closeNoteTagPickerModal: (state, action: PayloadAction<void>) => {
            state.noteTagPickerModal = initialState.noteTagPickerModal;
        },
        popNoteHistoryModal: (state, action: PayloadAction<NoteHistoryModalState>) => {
            state.noteHistoryModal = {...action.payload, visible: true};
        },
        closeNoteHistoryModal: (state, action: PayloadAction<void>) => {
            state.noteHistoryModal = initialState.noteHistoryModal;
        },
        popTaskCustomFieldEditorModal: (state, action: PayloadAction<TaskCustomFieldEditorModalState>) => {
            state.taskCustomFieldEditorModal = {...action.payload, visible: true};
        },
        closeTaskCustomFieldEditorModal: (state, action: PayloadAction<void>) => {
            state.taskCustomFieldEditorModal = initialState.taskCustomFieldEditorModal;
        },
        popTaskCustomFieldOptionPickerModal: (state, action: PayloadAction<TaskCustomFieldOptionPickerModalState>) => {
            state.taskCustomFieldOptionPickerModal = {...action.payload, visible: true};
        },
        closeTaskCustomFieldOptionPickerModal: (state, action: PayloadAction<void>) => {
            state.taskCustomFieldOptionPickerModal = initialState.taskCustomFieldOptionPickerModal;
        },
        popIconAndColorPickerModal: (state, action: PayloadAction<IconAndColorPickerModalState>) => {
            state.iconAndColorPickerModal = {...action.payload, visible: true};
        },
        closeIconAndColorPickerModal: (state, action: PayloadAction<void>) => {
            state.iconAndColorPickerModal = initialState.iconAndColorPickerModal;
        },

        pushDataToUploadStatusModalQueue: (state, action: PayloadAction<IPresignedUploadData[]>) => {
            const queuedItems = action.payload.map(toQueuedUploadItem);
            const existingItems = state.uploadStatusModal?.presignedUploadData ?? [];
            state.uploadStatusModal = {
                ...state.uploadStatusModal,
                presignedUploadData: [...existingItems, ...queuedItems],
                visible: true,
                minimized: false
            };
        },
        setUploadStatusModalItemStatus: (state, action: PayloadAction<{ relatedObjectId: string, status: UploadStatus }>) => {
            const item = state.uploadStatusModal?.presignedUploadData?.find(
                (item) => item.relatedObjectId === action.payload.relatedObjectId
            );
            if (item) {
                item.status = action.payload.status;
            }
        },
        toggleUploadStatusModalMinimized: (state, action: PayloadAction<void>) => {
            if (state.uploadStatusModal) {
                state.uploadStatusModal.minimized = !state.uploadStatusModal.minimized;
            }
        },
        setUploadStatusModalMouseOver: (state, action: PayloadAction<boolean>) => {
            if (state.uploadStatusModal) {
                state.uploadStatusModal.mouseOver = action.payload;
            }
        },
        removeFromUploadStatusModalQueue: (state, action: PayloadAction<string>) => {
            const remainingItems = (state.uploadStatusModal?.presignedUploadData ?? []).filter(
                (item) => item.relatedObjectId !== action.payload
            );
            if (remainingItems.length == 0) {
                state.uploadStatusModal = initialState.uploadStatusModal;
                return;
            }
            state.uploadStatusModal = {...state.uploadStatusModal, visible: true, presignedUploadData: remainingItems};
        },

        closeUploadStatusModal: (state, action: PayloadAction<void>) => {
            state.uploadStatusModal = initialState.uploadStatusModal;
        },

        popMaterialAccessModal: (state, action: PayloadAction<MaterialAccessModalState>) => {
            state.materialAccessModal = {...action.payload, visible: true};
        },
        closeMaterialAccessModal: (state, action: PayloadAction<void>) => {
            state.materialAccessModal = initialState.materialAccessModal;
        },

        popAdminAccountPickerModal: (state, action: PayloadAction<AdminAccountPickerModalState>) => {
            state.adminAccountPickerModal = {...action.payload, visible: true};
        },
        closeAdminAccountPickerModal: (state, action: PayloadAction<void>) => {
            state.adminAccountPickerModal = initialState.adminAccountPickerModal;
        },

        popAdminWorkspacePickerModal: (state, action: PayloadAction<AdminWorkspacePickerModalState>) => {
            state.adminWorkspacePickerModal = {...action.payload, visible: true};
        },
        closeAdminWorkspacePickerModal: (state, action: PayloadAction<void>) => {
            state.adminWorkspacePickerModal = initialState.adminWorkspacePickerModal;
        },

        popAdminCreateWorkspaceModal: (state, action: PayloadAction<ModalState>) => {
            state.adminCreateWorkspaceModal = {...action.payload, visible: true};
        },
        closeAdminCreateWorkspaceModal: (state, action: PayloadAction<void>) => {
            state.adminCreateWorkspaceModal = initialState.adminCreateWorkspaceModal;
        },

        popAdminWorkspaceMembersModal: (state, action: PayloadAction<AdminWorkspaceMembersModalState>) => {
            state.adminWorkspaceMembersModal = {...action.payload, visible: true};
        },
        closeAdminWorkspaceMembersModal: (state, action: PayloadAction<void>) => {
            state.adminWorkspaceMembersModal = initialState.adminWorkspaceMembersModal;
        },

        popAdminWorkspaceTierModal: (state, action: PayloadAction<AdminWorkspaceTierModalState>) => {
            state.adminWorkspaceTierModal = {...action.payload, visible: true};
        },
        closeAdminWorkspaceTierModal: (state, action: PayloadAction<void>) => {
            state.adminWorkspaceTierModal = initialState.adminWorkspaceTierModal;
        },

        popAdminCreateProjectModal: (state, action: PayloadAction<ModalState>) => {
            state.adminCreateProjectModal = {...action.payload, visible: true};
        },
        closeAdminCreateProjectModal: (state, action: PayloadAction<void>) => {
            state.adminCreateProjectModal = initialState.adminCreateProjectModal;
        },

        popAdminProjectMembersModal: (state, action: PayloadAction<AdminProjectMembersModalState>) => {
            state.adminProjectMembersModal = {...action.payload, visible: true};
        },
        closeAdminProjectMembersModal: (state, action: PayloadAction<void>) => {
            state.adminProjectMembersModal = initialState.adminProjectMembersModal;
        },

        popAdminCreateAccountModal: (state, action: PayloadAction<ModalState>) => {
            state.adminCreateAccountModal = {...action.payload, visible: true};
        },
        closeAdminCreateAccountModal: (state, action: PayloadAction<void>) => {
            state.adminCreateAccountModal = initialState.adminCreateAccountModal;
        },

        popAdminAccountWorkspacesModal: (state, action: PayloadAction<AdminAccountWorkspacesModalState>) => {
            state.adminAccountWorkspacesModal = {...action.payload, visible: true};
        },
        closeAdminAccountWorkspacesModal: (state, action: PayloadAction<void>) => {
            state.adminAccountWorkspacesModal = initialState.adminAccountWorkspacesModal;
        },

        popAdminAccountProjectsModal: (state, action: PayloadAction<AdminAccountProjectsModalState>) => {
            state.adminAccountProjectsModal = {...action.payload, visible: true};
        },
        closeAdminAccountProjectsModal: (state, action: PayloadAction<void>) => {
            state.adminAccountProjectsModal = initialState.adminAccountProjectsModal;
        },

        resetModals: () => initialState
    },
    extraReducers: (builder) => {
        builder
            .addMatcher(accountApi.endpoints.me.matchPending, (state, action) => {
                // state.loadingModal = {visible: true};
            })
            .addMatcher(accountApi.endpoints.me.matchFulfilled, (state, action) => {
                // state.loadingModal = {visible: false};
            })
            .addMatcher(accountApi.endpoints.me.matchRejected, (state, action) => {
                // state.loadingModal = {visible: false};
            });
    }
});

export const {
    changeLoginWith2FaMailModalVisibility,
    changeLoadingModalVisibility,
    popNotFoundModal,
    closeNotFoundModal,
    popNewTaskModal,
    popNewTaskWithSubtaskRelationModal,
    closeNewTaskModal,
    popNewTopicModal,
    closeNewTopicModal,
    popChangeTaskWorkflowStatusModal,
    closeChangeTaskWorkflowStatusModal,
    popChangeTaskDateModal,
    closeChangeTaskDateModal,
    popChangeTaskAssigneeModal,
    closeChangeTaskAssigneeModal,
    popNewWorkspaceModal,
    closeNewWorkspaceModal,
    popNewProjectModal,
    closeNewProjectModal,
    popNotebookInitializeModal,
    closeNotebookInitializeModal,
    popSearchTaskModal,
    closeSearchTaskModal,
    popGlobalSearchModal,
    closeGlobalSearchModal,
    popDialogModal,
    closeDialogModal,
    popReminderListModal,
    closeReminderListModal,
    popNewReminderModal,
    closeNewReminderModal,
    popDatePickerModal,
    closeDatePickerModal,
    popWorkspaceMemberInviteModal,
    closeWorkspaceMemberInviteModal,
    popAddMemberToProjectModal,
    closeAddMemberToProjectModal,
    popNotificationPermissionModal,
    closeNotificationPermissionModal,
    popTaskOverviewModal,
    closeTaskOverviewModal,
    popTaskContextMenu,
    closeTaskContextMenu,
    popProjectPickerModal,
    closeProjectPickerModal,
    popWorkspacePickerModal,
    closeWorkspacePickerModal,
    popNewTaskBoardModal,
    closeNewTaskBoardModal,
    popBasicTextInputModal,
    closeBasicTextInputModal,
    popConfirmEmailCodeModal,
    closeConfirmEmailCodeModal,
    popTaskTaskBoardAssignModal,
    closeTaskTaskBoardAssignModal,
    popTopicPickerModal,
    closeTopicPickerModal,
    popProjectMemberPickerModal,
    closeProjectMemberPickerModal,
    popProjectWorkflowStatusPickerModal,
    closeProjectWorkflowStatusPickerModal,
    popWorkspaceWideWorkflowStatusPickerModal,
    closeWorkspaceWideWorkflowStatusPickerModal,
    popBoardPickerModal,
    closeBoardPickerModal,
    popUpgradeWorkspacePlanModal,
    closeUpgradeWorkspacePlanModal,
    popAccountProfileModal,
    closeAccountProfileModal,
    popWhatsNewModal,
    closeWhatsNewModal,
    popThemePickerModal,
    closeThemePickerModal,
    popDeviceOfflineModal,
    closeDeviceOfflineModal,
    popNewMailIntegrationModal,
    closeNewMailIntegrationModal,
    popIntegrationFeedItemDetailModal,
    closeIntegrationFeedItemDetailModal,
    popWorkspaceMemberPickerModal,
    closeWorkspaceMemberPickerModal,
    popNewCalendarIntegrationModal,
    closeNewCalendarIntegrationModal,
    popCalendarExternalEventViewModal,
    closeCalendarExternalEventViewModal,
    popCalendarShareEventsModal,
    closeCalendarShareEventsModal,
    popChannelSettingsModal,
    closeChannelSettingsModal,
    popNewChannelModal,
    closeNewChannelModal,
    popConversationSettingsModal,
    closeConversationSettingsModal,
    popChannelListModal,
    closeChannelListModal,
    popNewConversationModal,
    closeNewConversationModal,
    popInstallPwaInstructionsModal,
    closeInstallPwaInstructionsModal,
    popProjectPickerModalV2,
    closeProjectPickerModalV2,
    popPasswordChangeModal,
    closePasswordChangeModal,
    popTourModal,
    closeTourModal,
    popFeedbackModal,
    closeFeedbackModal,
    popMaterialFolderPickerModal,
    closeMaterialFolderPickerModal,
    popNotebookPickerModal,
    closeNotebookPickerModal,
    popNoteTagPickerModal,
    closeNoteTagPickerModal,
    popNoteHistoryModal,
    closeNoteHistoryModal,
    popTaskCustomFieldEditorModal,
    closeTaskCustomFieldEditorModal,
    popTaskCustomFieldOptionPickerModal,
    closeTaskCustomFieldOptionPickerModal,
    popIconAndColorPickerModal,
    closeIconAndColorPickerModal,
    closeUploadStatusModal,
    pushDataToUploadStatusModalQueue,
    setUploadStatusModalItemStatus,
    toggleUploadStatusModalMinimized,
    setUploadStatusModalMouseOver,
    removeFromUploadStatusModalQueue,
    popMaterialAccessModal,
    closeMaterialAccessModal,
    popAdminAccountPickerModal,
    closeAdminAccountPickerModal,
    popAdminWorkspacePickerModal,
    closeAdminWorkspacePickerModal,
    popAdminCreateWorkspaceModal,
    closeAdminCreateWorkspaceModal,
    popAdminWorkspaceMembersModal,
    closeAdminWorkspaceMembersModal,
    popAdminWorkspaceTierModal,
    closeAdminWorkspaceTierModal,
    popAdminCreateProjectModal,
    closeAdminCreateProjectModal,
    popAdminProjectMembersModal,
    closeAdminProjectMembersModal,
    popAdminCreateAccountModal,
    closeAdminCreateAccountModal,
    popAdminAccountWorkspacesModal,
    closeAdminAccountWorkspacesModal,
    popAdminAccountProjectsModal,
    closeAdminAccountProjectsModal,
    resetModals
} = slice.actions;
export default slice.reducer;

export const selectAnyModalVisible = (state: RootState) => {
    const modalState = state.modal || {};

    return Object.entries(modalState)
        .map(([key, value]) => {
            if (key == "uploadStatusModal") {
                // const uploadStatusModal = value as UploadStatusModalState;
                // return (uploadStatusModal?.presignedUploadData ?? [])?.length > 0;
                return false;
            }
            return (value?.visible || false);
        })
        .reduce((prev, curr) => prev || curr, false);
};

export const selectLoginWith2FaMailModalVisible = (state: RootState) => state.modal.loginWith2FaMailModal?.visible;
export const selectLoginWith2FaMailModalAutoSubmitEmail = (state: RootState) =>
    state.modal.loginWith2FaMailModal?.autoSubmitEmail;

export const selectLoadingModalVisible = (state: RootState) => state.modal.loadingModal?.visible;

export const selectNotFoundModalVisible = (state: RootState) => state.modal.notFoundModal?.visible;
export const selectNotFoundModalTitle = (state: RootState) => state.modal.notFoundModal?.title;
export const selectNotFoundModalLabel = (state: RootState) => state.modal.notFoundModal?.label;
export const selectNotFoundModalImgSrc = (state: RootState) => state.modal.notFoundModal?.imgSrc;
export const selectNotFoundModalImgAlt = (state: RootState) => state.modal.notFoundModal?.imgAlt;

export const selectNewTaskModalVisible = (state: RootState) => state.modal.newTaskModal?.visible;
export const selectNewTaskModalSubTaskOf = (state: RootState) => state.modal.newTaskModal?.subTaskOf;
export const selectNewTaskModalSubTaskOfLabel = (state: RootState) => state.modal.newTaskModal?.subTaskOfLabel;
export const selectNewTaskModalWorkspace = (state: RootState) => state.modal.newTaskModal?.workspace;
export const selectNewTaskModalProject = (state: RootState) => state.modal.newTaskModal?.project;
export const selectNewTaskModalInitialAssignedDate = (state: RootState) => state.modal.newTaskModal?.initialAssignedDate;
export const selectNewTaskModalInitialAssignedDateIsPrecise = (state: RootState) =>
    state.modal.newTaskModal?.initialAssignedDateIsPrecise;
export const selectNewTaskModalInitialDueDate = (state: RootState) => state.modal.newTaskModal?.initialDueDate;
export const selectNewTaskModalInitialDueDateIsPrecise = (state: RootState) => state.modal.newTaskModal?.initialDueDateIsPrecise;
export const selectNewTaskModalInitialRelatedFeedItemData = (state: RootState) =>
    state.modal.newTaskModal?.initialRelatedFeedItemData;
export const selectNewTaskModalInitialBoard = (state: RootState) =>
    state.modal.newTaskModal?.initialBoard;

export const selectNewTopicModalVisible = (state: RootState) => state.modal.newTopicModal?.visible;
export const selectNewTopicModalWorkspace = (state: RootState) => state.modal.newTopicModal?.workspace;
export const selectNewTopicModalProject = (state: RootState) => state.modal.newTopicModal?.project;
export const selectNewTopicModalInitialName = (state: RootState) => state.modal.newTopicModal?.initialName;

export const selectChangeTaskWorkflowStatusModalVisible = (state: RootState) =>
    state.modal.changeTaskWorkflowStatusModal?.visible;
export const selectChangeTaskWorkflowStatusModalTask = (state: RootState) => state.modal.changeTaskWorkflowStatusModal?.task;


export const selectChangeTaskDateModalVisible = (state: RootState) => state.modal.changeTaskDateModal?.visible;
export const selectChangeTaskDateModalTaskId = (state: RootState) => state.modal.changeTaskDateModal?.task?.taskId;
export const selectChangeTaskDateModalTaskCurrentAssignedDate = (state: RootState) =>
    state.modal.changeTaskDateModal?.task?.assignedDate;
export const selectChangeTaskDateModalTaskCurrentDueDate = (state: RootState) => state.modal.changeTaskDateModal?.task?.dueDate;
export const selectChangeTaskDateModalHasPreciseAssignedDate = (state: RootState) =>
    state.modal.changeTaskDateModal?.task?.hasPreciseAssignedDate;
export const selectChangeTaskDateModalHasPreciseDueDate = (state: RootState) =>
    state.modal.changeTaskDateModal?.task?.hasPreciseDueDate;

export const selectChangeTaskAssigneeModalVisible = (state: RootState) => state.modal.changeTaskAssigneeModal?.visible;
export const selectChangeTaskAssigneeModalTaskId = (state: RootState) => state.modal.changeTaskAssigneeModal?.task?.taskId;
export const selectChangeTaskAssigneeModalTaskCurrentAssigneeId = (state: RootState) =>
    state.modal.changeTaskAssigneeModal?.task?.assignedTo;
export const selectChangeTaskAssigneeModalTaskCurrentProjectId = (state: RootState) =>
    state.modal.changeTaskAssigneeModal?.task?.projectId;

export const selectNewWorkspaceModalVisible = (state: RootState) => state.modal.newWorkspaceModal?.visible;

export const selectNewProjectModalVisible = (state: RootState) => state.modal.newProjectModal?.visible;
export const selectNewProjectModalWorkspace = (state: RootState) => state.modal.newProjectModal?.workspace;
export const selectNotebookInitializeModalVisible = (state: RootState) => state.modal.notebookInitializeModal?.visible;
export const selectNotebookInitializeModalWorkspace = (state: RootState) => state.modal.notebookInitializeModal?.workspace;

export const selectSearchTaskModalVisible = (state: RootState) => state.modal.searchTaskModal?.visible;
export const selectSearchTaskModalWorkspaceId = (state: RootState) => state.modal.searchTaskModal?.workspaceId;
export const selectSearchTaskModalProjectIds = (state: RootState) => state.modal.searchTaskModal?.projectIds;
export const selectSearchTaskModalOnSelect = (state: RootState) => state.modal.searchTaskModal?.onSelect;

export const selectGlobalSearchModalVisible = (state: RootState) => state.modal.globalSearchModal?.visible;
export const selectGlobalSearchModalWorkspaceId = (state: RootState) => state.modal.globalSearchModal?.workspaceId;
export const selectGlobalSearchModalWorkspaceUsername = (state: RootState) => state.modal.globalSearchModal?.workspaceUsername;

export const selectDialogModalVisible = (state: RootState) => state.modal.dialogModal?.visible;
export const selectDialogModalTitle = (state: RootState) => state.modal.dialogModal?.title;
export const selectDialogModalContent = (state: RootState) => state.modal.dialogModal?.content;
export const selectDialogModalHtmlContent = (state: RootState) => state.modal.dialogModal?.htmlContent;
export const selectDialogModalCloseButtonLabel = (state: RootState) => state.modal.dialogModal?.closeButtonLabel;
export const selectDialogModalConfirmButtonLabel = (state: RootState) => state.modal.dialogModal?.confirmButtonLabel;
export const selectDialogModalOnConfirm = (state: RootState) => state.modal.dialogModal?.onConfirm;
export const selectDialogModalOnClose = (state: RootState) => state.modal.dialogModal?.onClose;

export const selectReminderListModalVisible = (state: RootState) => state.modal.reminderListModal?.visible;
export const selectReminderListModalTask = (state: RootState) => state.modal.reminderListModal?.task;

export const selectNewReminderModalVisible = (state: RootState) => state.modal.newReminderModal?.visible;
export const selectNewReminderModalTask = (state: RootState) => state.modal.newReminderModal?.task;
export const selectNewReminderModalDraft = (state: RootState) => state.modal.newReminderModal?.draft;
export const selectNewReminderModalOnDraftSave = (state: RootState) => state.modal.newReminderModal?.onDraftSave;

export const selectDatePickerModalVisible = (state: RootState) => state.modal.datePickerModal?.visible;
export const selectDatePickerModalTitle = (state: RootState) => state.modal.datePickerModal?.title;
export const selectDatePickerModalInitialDate = (state: RootState) => state.modal.datePickerModal?.initialDate;
export const selectDatePickerModalDateSpanStart = (state: RootState) => state.modal.datePickerModal?.dateSpanStart;
export const selectDatePickerModalDateSpanEnd = (state: RootState) => state.modal.datePickerModal?.dateSpanEnd;
export const selectDatePickerModalDisabledBefore = (state: RootState) => state.modal.datePickerModal?.disabledBefore;
export const selectDatePickerModalDisabledAfter = (state: RootState) => state.modal.datePickerModal?.disabledAfter;
export const selectDatePickerModalOnDateChange = (state: RootState) => state.modal.datePickerModal?.onDateChange;
export const selectDatePickerModalUnpickable = (state: RootState) => state.modal.datePickerModal?.unpickable;

export const selectWorkspaceMemberInviteModalVisible = (state: RootState) => state.modal.workspaceMemberInviteModal?.visible;
export const selectWorkspaceMemberInviteModalWorkspaceId = (state: RootState) =>
    state.modal.workspaceMemberInviteModal?.workspaceId;

export const selectAddMemberToProjectModalVisible = (state: RootState) => state.modal.addMemberToProjectModal?.visible;
export const selectAddMemberToProjectModalWorkspace = (state: RootState) => state.modal.addMemberToProjectModal?.workspace;
export const selectAddMemberToProjectModalProject = (state: RootState) => state.modal.addMemberToProjectModal?.project;

export const selectNotificationPermissionModalVisible = (state: RootState) => state.modal.notificationPermissionModal?.visible;
export const selectNotificationPermissionModalPlatform = (state: RootState) => state.modal.notificationPermissionModal?.platform;

export const selectTaskOverviewModalVisible = (state: RootState) => state.modal.taskOverviewModal?.visible;
export const selectTaskOverviewModalTaskTag = (state: RootState) => state.modal.taskOverviewModal?.taskTag;
export const selectTaskOverviewModalWorkspaceName = (state: RootState) => state.modal.taskOverviewModal?.workspaceName;
export const selectTaskOverviewModalTask = (state: RootState) => state.modal.taskOverviewModal?.task;

export const selectTaskContextMenu = (state: RootState) => state.modal.taskContextMenu;

export const selectProjectPickerModalVisible = (state: RootState) => state.modal.projectPickerModal?.visible;
export const selectProjectPickerModalWorkspaceId = (state: RootState) => state.modal.projectPickerModal?.workspaceId;
export const selectProjectPickerModalFilterActiveProjects = (state: RootState) => state.modal.projectPickerModal?.filterActiveProjects;
export const selectProjectPickerModalOnPick = (state: RootState) => state.modal.projectPickerModal?.onPick;

export const selectWorkspacePickerModalVisible = (state: RootState) => state.modal.workspacePickerModal?.visible;
export const selectWorkspacePickerModalCurrentWorkspaceId = (state: RootState) =>
    state.modal.workspacePickerModal?.currentWorkspaceId;
export const selectWorkspacePickerModalOnPick = (state: RootState) => state.modal.workspacePickerModal?.onPick;

export const selectNewTaskBoardModalVisible = (state: RootState) => state.modal.newTaskBoardModal?.visible;
export const selectNewTaskBoardModalWorkspace = (state: RootState) => state.modal.newTaskBoardModal?.workspace;
export const selectNewTaskBoardModalProject = (state: RootState) => state.modal.newTaskBoardModal?.project;

export const selectConfirmEmailCodeModalVisible = (state: RootState) => state.modal.confirmEmailCodeModal?.visible;
export const selectConfirmEmailCodeModalEmail = (state: RootState) => state.modal.confirmEmailCodeModal?.email;
export const selectConfirmEmailCodeModalOnSubmitCode = (state: RootState) => state.modal.confirmEmailCodeModal?.onSubmitCode;
export const selectConfirmEmailCodeModalOnCancel = (state: RootState) => state.modal.confirmEmailCodeModal?.onCancel;

export const selectBasicTextInputModalVisible = (state: RootState) => state.modal.basicTextInputModal?.visible;
export const selectBasicTextInputModalTitle = (state: RootState) => state.modal.basicTextInputModal?.title;
export const selectBasicTextInputModalInfoText = (state: RootState) => state.modal.basicTextInputModal?.infoText;
export const selectBasicTextInputModalInputType = (state: RootState) => state.modal.basicTextInputModal?.inputType;
export const selectBasicTextInputModalInfoInitialText = (state: RootState) => state.modal.basicTextInputModal?.initialText;
export const selectBasicTextInputModalInfoOnSubmit = (state: RootState) => state.modal.basicTextInputModal?.onSubmit;

export const selectTaskTaskBoardAssignModalVisible = (state: RootState) => state.modal.taskTaskBoardAssignModal?.visible;
export const selectTaskTaskBoardAssignModalTaskId = (state: RootState) => state.modal.taskTaskBoardAssignModal?.taskId;

export const selectTopicPickerModalVisible = (state: RootState) => state.modal.topicPickerModal?.visible;
export const selectTopicPickerModalWorkspace = (state: RootState) => state.modal.topicPickerModal?.workspace;
export const selectTopicPickerModalProject = (state: RootState) => state.modal.topicPickerModal?.project;
export const selectTopicPickerModalMultiple = (state: RootState) => state.modal.topicPickerModal?.multiple;
export const selectTopicPickerModalInitialSelectionOnMultiple = (state: RootState) =>
    state.modal.topicPickerModal?.initialSelectionOnMultiple;
export const selectTopicPickerModalOnPick = (state: RootState) => state.modal.topicPickerModal?.onPick;
export const selectTopicPickerModalCurrentTopicId = (state: RootState) => state.modal.topicPickerModal?.currentTopicId;
export const selectTopicPickerModalOnRemove = (state: RootState) => state.modal.topicPickerModal?.onRemove;
export const selectTopicPickerModalTitle = (state: RootState) => state.modal.topicPickerModal?.title;

export const selectProjectMemberPickerModalVisible = (state: RootState) => state.modal.projectMemberPickerModal?.visible;
export const selectProjectMemberPickerModalProjectId = (state: RootState) => state.modal.projectMemberPickerModal?.projectId;
export const selectProjectMemberPickerModalWorkspaceId = (state: RootState) => state.modal.projectMemberPickerModal?.workspaceId;
export const selectProjectMemberPickerModalMultiple = (state: RootState) => state.modal.projectMemberPickerModal?.multiple;
export const selectProjectMemberPickerModalInitialSelectionOnMultiple = (state: RootState) =>
    state.modal.projectMemberPickerModal?.initialSelectionOnMultiple;
export const selectProjectMemberPickerModalCurrentAccountId = (state: RootState) => state.modal.projectMemberPickerModal?.currentAccountId;
export const selectProjectMemberPickerModalOnPick = (state: RootState) => state.modal.projectMemberPickerModal?.onPick;
export const selectProjectMemberPickerModalTitle = (state: RootState) => state.modal.projectMemberPickerModal?.title;
export const selectProjectMemberPickerModalOnRemove = (state: RootState) => state.modal.projectMemberPickerModal?.onRemove;

export const selectProjectWorkflowStatusPickerModalVisible = (state: RootState) =>
    state.modal.projectWorkflowStatusPickerModal?.visible;
export const selectProjectWorkflowStatusPickerModalProjectId = (state: RootState) => state.modal.projectWorkflowStatusPickerModal?.projectId;
export const selectProjectWorkflowStatusPickerModalWorkspaceId = (state: RootState) =>
    state.modal.projectWorkflowStatusPickerModal?.workspaceId;
export const selectProjectWorkflowStatusPickerModalMultiple = (state: RootState) =>
    state.modal.projectWorkflowStatusPickerModal?.multiple;
export const selectProjectWorkflowStatusPickerModalInitialSelectionOnMultiple = (state: RootState) =>
    state.modal.projectWorkflowStatusPickerModal?.initialSelectionOnMultiple;
export const selectProjectWorkflowStatusPickerModalOnPick = (state: RootState) => state.modal.projectWorkflowStatusPickerModal?.onPick;

export const selectWorkspaceWideWorkflowStatusPickerModalVisible = (state: RootState) =>
    state.modal.workspaceWideWorkflowStatusPickerModal?.visible;
export const selectWorkspaceWideWorkflowStatusPickerModalWorkspaceId = (state: RootState) =>
    state.modal.workspaceWideWorkflowStatusPickerModal?.workspaceId;
export const selectWorkspaceWideWorkflowStatusPickerModalOnlyForProjectIds = (state: RootState) =>
    state.modal.workspaceWideWorkflowStatusPickerModal?.onlyForProjectIds;
export const selectWorkspaceWideWorkflowStatusPickerModalInitialSelectionIds = (state: RootState) =>
    state.modal.workspaceWideWorkflowStatusPickerModal?.initialSelectionIds;
export const selectWorkspaceWideWorkflowStatusPickerModalOnPick = (state: RootState) =>
    state.modal.workspaceWideWorkflowStatusPickerModal?.onPick;

export const selectTaskBoardPickerModalVisible = (state: RootState) => state.modal.taskBoardPickerModal?.visible;
export const selectTaskBoardPickerModalProjectId = (state: RootState) => state.modal.taskBoardPickerModal?.projectId;
export const selectTaskBoardPickerModalWorkspaceId = (state: RootState) => state.modal.taskBoardPickerModal?.workspaceId;
export const selectTaskBoardPickerModalMultiple = (state: RootState) => state.modal.taskBoardPickerModal?.multiple;
export const selectTaskBoardPickerModalInitialSelectionOnMultiple = (state: RootState) =>
    state.modal.taskBoardPickerModal?.initialSelectionOnMultiple;
export const selectTaskBoardPickerModalOnPick = (state: RootState) => state.modal.taskBoardPickerModal?.onPick;

export const selectUpgradeWorkspacePlanModalVisible = (state: RootState) => state.modal.upgradeWorkspacePlanModal?.visible;
export const selectUpgradeWorkspacePlanModalWorkspaceId = (state: RootState) =>
    state.modal.upgradeWorkspacePlanModal?.workspaceId;

export const selectAccountProfileModalVisible = (state: RootState) => state.modal.accountProfileModal?.visible;

export const selectWhatsNewModalVisible = (state: RootState) => state.modal.whatsNewModal?.visible;

export const selectThemePickerModalVisible = (state: RootState) => state.modal.themePickerModal?.visible;

export const selectDeviceOfflineModal = (state: RootState) => state.modal.deviceOfflineModal?.visible;

export const selectNewMailIntegrationModalVisible = (state: RootState) => state.modal.newMailIntegrationModal?.visible;
export const selectNewMailIntegrationModalWorkspaceId = (state: RootState) => state.modal.newMailIntegrationModal?.workspaceId;

export const selectIntegrationFeedItemDetailModalVisible = (state: RootState) =>
    state.modal.integrationFeedItemDetailModal?.visible;
export const selectIntegrationFeedItemDetailModalWorkspace = (state: RootState) =>
    state.modal.integrationFeedItemDetailModal?.workspace;
export const selectIntegrationFeedItemDetailModalFeedId = (state: RootState) =>
    state.modal.integrationFeedItemDetailModal?.feedId;
export const selectIntegrationFeedItemDetailModalFeedItemId = (state: RootState) =>
    state.modal.integrationFeedItemDetailModal?.itemId;
export const selectIntegrationFeedItemDetailModalTitle = (state: RootState) => state.modal.integrationFeedItemDetailModal?.title;

export const selectWorkspaceMemberPickerModalVisible = (state: RootState) => state.modal.workspaceMemberPickerModal?.visible;
export const selectWorkspaceMemberPickerModalWorkspaceId = (state: RootState) =>
    state.modal.workspaceMemberPickerModal?.workspaceId;
export const selectWorkspaceMemberPickerModalMultiple = (state: RootState) => state.modal.workspaceMemberPickerModal?.multiple;
export const selectWorkspaceMemberPickerModalInitialSelectionOnMultiple = (state: RootState) =>
    state.modal.workspaceMemberPickerModal?.initialSelectionOnMultiple;
export const selectWorkspaceMemberPickerModalOnPick = (state: RootState) => state.modal.workspaceMemberPickerModal?.onPick;
export const selectWorkspaceMemberPickerModalDeselectable = (state: RootState) => state.modal.workspaceMemberPickerModal?.deselectable;
export const selectWorkspaceMemberPickerModalOnDeselect = (state: RootState) => state.modal.workspaceMemberPickerModal?.onDeselect;

export const selectNewCalendarIntegrationModalVisible = (state: RootState) => state.modal.newCalendarIntegrationModal?.visible;
export const selectNewCalendarIntegrationModalWorkspaceId = (state: RootState) =>
    state.modal.newCalendarIntegrationModal?.workspaceId;

export const selectCalendarExternalEventViewModalVisible = (state: RootState) =>
    state.modal.calendarExternalEventViewModal?.visible;
export const selectCalendarExternalEventViewModalCalendarEvent = (state: RootState) =>
    state.modal.calendarExternalEventViewModal?.calendarEventDto;

export const selectCalendarShareEventsModalVisible = (state: RootState) => state.modal.calendarShareEventsModal?.visible;
export const selectCalendarShareEventsModalWorkspaceId = (state: RootState) => state.modal.calendarShareEventsModal?.workspaceId;

export const selectChannelSettingsModalVisible = (state: RootState) => state.modal.channelSettingsModal?.visible;
export const selectChannelSettingsModalChannelId = (state: RootState) => state.modal.channelSettingsModal?.channelId;
export const selectChannelSettingsModalWorkspaceName = (state: RootState) => state.modal.channelSettingsModal?.workspaceName;
export const selectChannelSettingsModalWorkspaceId = (state: RootState) => state.modal.channelSettingsModal?.workspaceId;

export const selectNewChannelModalVisible = (state: RootState) => state.modal.newChannelModal?.visible;
export const selectNewChannelModalWorkspaceId = (state: RootState) => state.modal.newChannelModal?.workspaceId;

export const selectConversationSettingsModalVisible = (state: RootState) => state.modal.conversationSettingsModal?.visible;
export const selectConversationSettingsModalConversationId = (state: RootState) => state.modal.conversationSettingsModal?.conversationId;
export const selectConversationSettingsModalWorkspaceId = (state: RootState) => state.modal.conversationSettingsModal?.workspaceId;

export const selectChannelListModalVisible = (state: RootState) => state.modal.channelListModal?.visible;
export const selectChannelListModalWorkspaceId = (state: RootState) => state.modal.channelListModal?.workspaceId;

export const selectNewConversationModalVisible = (state: RootState) => state.modal.newConversationModal?.visible;
export const selectNewConversationModalWorkspaceId = (state: RootState) => state.modal.newConversationModal?.workspaceId;
export const selectNewConversationModalWorkspaceName = (state: RootState) => state.modal.newConversationModal?.workspaceName;

export const selectInstallPwaInstructionsModalVisible = (state: RootState) => state.modal.installPwaInstructionsModal?.visible;

export const selectProjectPickerModalV2Visible = (state: RootState) => state.modal.projectPickerModalV2?.visible;
export const selectProjectPickerModalV2WorkspaceId = (state: RootState) => state.modal.projectPickerModalV2?.workspaceId;
export const selectProjectPickerModalV2Multiple = (state: RootState) => state.modal.projectPickerModalV2?.multiple;
export const selectProjectPickerModalV2ModalData = (state: RootState) => state.modal.projectPickerModalV2?.modalData;
export const selectProjectPickerModalV2InitialSelectionOnMultiple = (state: RootState) => state.modal.projectPickerModalV2?.initialSelectionOnMultiple;
export const selectProjectPickerModalV2OnPick = (state: RootState) => state.modal.projectPickerModalV2?.onPick;

export const selectPasswordChangeModalVisible = (state: RootState) => state.modal.passwordChangeModal?.visible;
export const selectPasswordChangeModalForced = (state: RootState) => state.modal.passwordChangeModal?.forced;

export const selectTourModalVisible = (state: RootState) => state.modal.tourModal?.visible;
export const selectTourModalManifest = (state: RootState) => state.modal.tourModal?.manifest;

export const selectFeedbackModalVisible = (state: RootState) => state.modal.feedbackModal?.visible;

export const selectMaterialFolderPickerModalVisible = (state: RootState) => state.modal.materialFolderPickerModal?.visible;
export const selectMaterialFolderPickerModalWorkspaceId = (state: RootState) => state.modal.materialFolderPickerModal?.workspaceId;
export const selectMaterialFolderPickerModalOnPick = (state: RootState) => state.modal.materialFolderPickerModal?.onPick;
export const selectMaterialFolderPickerModalTitle = (state: RootState) => state.modal.materialFolderPickerModal?.title;

export const selectNotebookPickerModalVisible = (state: RootState) => state.modal.notebookPickerModal?.visible;
export const selectNotebookPickerModalWorkspaceId = (state: RootState) => state.modal.notebookPickerModal?.workspaceId;
export const selectNotebookPickerModalOnPick = (state: RootState) => state.modal.notebookPickerModal?.onPick;

export const selectNoteTagPickerModalVisible = (state: RootState) => state.modal.noteTagPickerModal?.visible;
export const selectNoteTagPickerModalNotebookId = (state: RootState) => state.modal.noteTagPickerModal?.notebookId;
export const selectNoteTagPickerModalInitialSelection = (state: RootState) => state.modal.noteTagPickerModal?.initialSelection;
export const selectNoteTagPickerModalOnPick = (state: RootState) => state.modal.noteTagPickerModal?.onPick;

export const selectNoteHistoryModalVisible = (state: RootState) => state.modal.noteHistoryModal?.visible;
export const selectNoteHistoryModalWorkspace = (state: RootState) => state.modal.noteHistoryModal?.workspace;
export const selectNoteHistoryModalRichTextId = (state: RootState) => state.modal.noteHistoryModal?.richTextId;
export const selectNoteHistoryModalNoteTitle = (state: RootState) => state.modal.noteHistoryModal?.noteTitle;
export const selectNoteHistoryModalOnRestore = (state: RootState) => state.modal.noteHistoryModal?.onRestore;

export const selectTaskCustomFieldEditorModalVisible = (state: RootState) => state.modal.taskCustomFieldEditorModal?.visible;
export const selectTaskCustomFieldEditorModalWorkspace = (state: RootState) => state.modal.taskCustomFieldEditorModal?.workspace;
export const selectTaskCustomFieldEditorModalProjectOrUndefinedForWorkspaceFields = (state: RootState) => state.modal.taskCustomFieldEditorModal?.projectOrUndefinedForWorkspaceFields;
export const selectTaskCustomFieldEditorModalTaskCustomFieldIdToEdit = (state: RootState) => state.modal.taskCustomFieldEditorModal?.taskCustomFieldIdToEdit;

export const selectTaskCustomFieldOptionPickerModalVisible = (state: RootState) => state.modal.taskCustomFieldOptionPickerModal?.visible;
export const selectTaskCustomFieldOptionPickerModalProjectIdOfTask = (state: RootState) => state.modal.taskCustomFieldOptionPickerModal?.projectIdOfTask;
export const selectTaskCustomFieldOptionPickerModalTaskCustomFieldId = (state: RootState) => state.modal.taskCustomFieldOptionPickerModal?.taskCustomFieldId;
export const selectTaskCustomFieldOptionPickerModalInitiallyPickedOptionIds = (state: RootState) => state.modal.taskCustomFieldOptionPickerModal?.initiallyPickedOptionIds;
export const selectTaskCustomFieldOptionPickerModalOnSubmitPickedOptions = (state: RootState) => state.modal.taskCustomFieldOptionPickerModal?.onSubmitPickedOptions;

export const selectIconAndColorPickerModalVisible = (state: RootState) => state.modal.iconAndColorPickerModal?.visible;
export const selectIconAndColorPickerModalInitiallyPickedIcon = (state: RootState) => state.modal.iconAndColorPickerModal?.initiallyPickedIcon;
export const selectIconAndColorPickerModalInitiallyPickedHexColorWithoutHash = (state: RootState) => state.modal.iconAndColorPickerModal?.initiallyPickedHexColorWithoutHash;
export const selectIconAndColorPickerModalIconShownWhenNoIconIsPicked = (state: RootState) => state.modal.iconAndColorPickerModal?.iconShownWhenNoIconIsPicked;
export const selectIconAndColorPickerModalScaleOfIconsFromIconMap = (state: RootState) => state.modal.iconAndColorPickerModal?.scaleOfIconsFromIconMap;
export const selectIconAndColorPickerModalOnSubmitPickedIconAndColor = (state: RootState) => state.modal.iconAndColorPickerModal?.onSubmitPickedIconAndColor;

export const selectUploadStatusModalVisible = (state: RootState) => state.modal.uploadStatusModal?.visible;
export const selectUploadStatusModalPresignedUploadData = (state: RootState) => state.modal.uploadStatusModal?.presignedUploadData;
export const selectUploadStatusModalMinimized = (state: RootState) => state.modal.uploadStatusModal?.minimized;
export const selectUploadStatusModalMouseOver = (state: RootState) => state.modal.uploadStatusModal?.mouseOver;

export const selectMaterialAccessModalVisible = (state: RootState) => state.modal.materialAccessModal?.visible;
export const selectMaterialAccessModalMaterialId = (state: RootState) => state.modal.materialAccessModal?.materialId;
export const selectMaterialAccessModalResetList = (state: RootState) => state.modal.materialAccessModal?.resetList;

export const selectAdminAccountPickerModalVisible = (state: RootState) => state.modal.adminAccountPickerModal?.visible;
export const selectAdminAccountPickerModalWorkspaceId = (state: RootState) =>
    state.modal.adminAccountPickerModal?.workspaceId;
export const selectAdminAccountPickerModalOnPick = (state: RootState) => state.modal.adminAccountPickerModal?.onPick;

export const selectAdminWorkspacePickerModalVisible = (state: RootState) =>
    state.modal.adminWorkspacePickerModal?.visible;
export const selectAdminWorkspacePickerModalOnPick = (state: RootState) =>
    state.modal.adminWorkspacePickerModal?.onPick;

export const selectAdminCreateWorkspaceModalVisible = (state: RootState) =>
    state.modal.adminCreateWorkspaceModal?.visible;

export const selectAdminWorkspaceMembersModalVisible = (state: RootState) =>
    state.modal.adminWorkspaceMembersModal?.visible;
export const selectAdminWorkspaceMembersModalWorkspace = (state: RootState) =>
    state.modal.adminWorkspaceMembersModal?.workspace;

export const selectAdminWorkspaceTierModalVisible = (state: RootState) => state.modal.adminWorkspaceTierModal?.visible;
export const selectAdminWorkspaceTierModalWorkspace = (state: RootState) =>
    state.modal.adminWorkspaceTierModal?.workspace;

export const selectAdminCreateProjectModalVisible = (state: RootState) => state.modal.adminCreateProjectModal?.visible;

export const selectAdminProjectMembersModalVisible = (state: RootState) => state.modal.adminProjectMembersModal?.visible;
export const selectAdminProjectMembersModalProject = (state: RootState) => state.modal.adminProjectMembersModal?.project;

export const selectAdminCreateAccountModalVisible = (state: RootState) => state.modal.adminCreateAccountModal?.visible;

export const selectAdminAccountWorkspacesModalVisible = (state: RootState) =>
    state.modal.adminAccountWorkspacesModal?.visible;
export const selectAdminAccountWorkspacesModalAccount = (state: RootState) =>
    state.modal.adminAccountWorkspacesModal?.account;

export const selectAdminAccountProjectsModalVisible = (state: RootState) => state.modal.adminAccountProjectsModal?.visible;
export const selectAdminAccountProjectsModalAccount = (state: RootState) => state.modal.adminAccountProjectsModal?.account;
