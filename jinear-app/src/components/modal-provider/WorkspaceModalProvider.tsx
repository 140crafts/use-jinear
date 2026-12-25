import ErrorBoundary from "@/components/error-boundary/ErrorBoundary";
import TourModal from "@/components/modal/tourModal/TourModal";
import WhatsNewModal from "@/components/modal/whatsNewModal/WhatsNewModal";
import React from "react";
import MaterialAccessModal from "@/components/modal/materialAccessModal/MaterialAccessModal.tsx";
import MaterialFolderPickerModal from "@/components/modal/materialFolderPickerModal/MaterialFolderPickerModal.tsx";
import ShareWorkspaceEventsModal from "@/components/modal/shareWorkspaceEventsModal/ShareWorkspaceEventsModal.tsx";
import CalendarExternalEventViewModal
    from "@/components/modal/calendarExternalEventViewModal/CalendarExternalEventViewModal.tsx";
import NewMailIntegrationModal from "@/components/modal/newMailIntegrationModal/NewMailIntegrationModal.tsx";
import AccountProfileModal from "@/components/modal/accountProfileModal/AccountProfileModal.tsx";
import TaskOverviewModal from "@/components/modal/taskOverviewModal/TaskOverviewModal.tsx";
import NotificationPermissionModal
    from "@/components/modal/notificationPermissionModal/NotificationPermissionModal.tsx";
import AddMemberToProjectModal from "@/components/modal/addMemberToProjectModal/AddMemberToProjectModal.tsx";
import WorkspaceInviteMemberModal from "@/components/modal/workspaceInviteMemberModal/WorkspaceInviteMemberModal.tsx";
import ReminderListModal from "@/components/modal/reminder/reminderListModal/ReminderListModal.tsx";
import NewReminderModal from "@/components/modal/reminder/NewReminderModal/NewReminderModal.tsx";
import SearchTaskModal from "@/components/modal/searchTaskModal/SearchTaskModal.tsx";
import GlobalSearchModal from "@/components/modal/globalSearchModal/GlobalSearchModal.tsx";
import NewProjectModal from "@/components/modal/newProjectModal/NewProjectModal.tsx";
import NewWorkspaceModal from "@/components/modal/newWorkspaceModal/NewWorkspaceModal.tsx";
import TaskAssigneeChangeModal
    from "@/components/modal/taskDetailModals/taskAssigneeChangeModal/TaskAssigneeChangeModal.tsx";
import TaskDateChangeModal from "@/components/modal/taskDetailModals/taskDateChangeModal/TaskDateChangeModal.tsx";
import TaskTaskBoardModal from "@/components/modal/taskTaskBoardModal/TaskTaskBoardModal.tsx";
import WorkflowChangeStatusModal
    from "@/components/modal/taskDetailModals/workflowChangeStatus/WorkflowChangeStatusModal.tsx";
import NewTaskModal from "@/components/modal/newTaskModal/NewTaskModal.tsx";
import WorkspaceMemberPickerModal from "@/components/modal/workspaceMemberPickerModal/WorkspaceMemberPickerModal.tsx";
import NewCalendarIntegrationModal
    from "@/components/modal/newCalendarIntegrationModal/NewCalendarIntegrationModal.tsx";
import NewTaskBoardModal from "@/components/modal/newTaskBoardModal/NewTaskBoardModal.tsx";
import ProjectPickerModal from "@/components/modal/projectPickerModal/ProjectPickerModal.tsx";
import ProjectPickerModalV2 from "@/components/modal/projectPickerModalV2/ProjectPickerModalV2.tsx";
import WorkspacePickerModal from "@/components/modal/workspacePickerModal/WorkspacePickerModal.tsx";
import ProjectMemberPickerModal from "@/components/modal/projectMemberPickerModal/ProjectMemberPickerModal.tsx";
import TopicPickerModal from "@/components/modal/topicPickerModal/TopicPickerModal.tsx";
import ProjectWorkflowStatusModal from "@/components/modal/projectWorkflowStatusModal/ProjectWorkflowStatusModal.tsx";
import WorkspaceWideWorkflowStatusPickerModal
    from "@/components/modal/workspaceWideWorkflowStatusPickerModal/WorkspaceWideWorkflowStatusPickerModal.tsx";
import BoardPickerModal from "@/components/modal/boardPickerModal/BoardPickerModal.tsx";
import NewTopicModal from "@/components/modal/newTopicModal/NewTopicModal.tsx";
import UpgradeWorkspaceModal from "@/components/modal/upgradeWorkspaceModal/UpgradeWorkspaceModal.tsx";
import DatePickerModal from "@/components/modal/datePicker/DatePickerModal.tsx";
import BasicTextInputModal from "@/components/modal/basicTextInputModal/BasicTextInputModal.tsx";
import UploadStatusModal from "@/components/modal/uploadStatusModal/UploadStatusModal.tsx";
import PasswordChangeModal from "@/components/modal/passwordChangeModal/PasswordChangeModal.tsx";
import NotebookInitializeModal from "@/components/modal/notebookInitializeModal/NotebookInitializeModal.tsx";
import NotebookPickerModal from "@/components/modal/notebookPickerModal/NotebookPickerModal.tsx";
import NoteTagPickerModal from "@/components/modal/noteTagPickerModal/NoteTagPickerModal.tsx";
import NoteHistoryModal from "@/components/modal/noteHistoryModal/NoteHistoryModal.tsx";
import TaskCustomFieldEditorModal from "@/components/modal/taskCustomFieldEditorModal/TaskCustomFieldEditorModal";
import TaskCustomFieldOptionPickerModal from "@/components/modal/taskCustomFieldOptionPickerModal/TaskCustomFieldOptionPickerModal";
import IconAndColorPickerModal from "@/components/modal/iconAndColorPickerModal/IconAndColorPickerModal";
import TaskContextMenu from "@/components/taskContextMenu/TaskContextMenu.tsx";

interface WorkspaceModalProviderProps {
}

const workspaceModals: any = (
    <>
        <MaterialAccessModal/>
        <MaterialFolderPickerModal/>

        <ShareWorkspaceEventsModal/>
        <CalendarExternalEventViewModal/>
        <NewMailIntegrationModal/>
        <AccountProfileModal/>
        <TaskOverviewModal/>
        <NotificationPermissionModal/>
        <AddMemberToProjectModal/>
        <WorkspaceInviteMemberModal/>
        <ReminderListModal/>
        <SearchTaskModal/>
        <GlobalSearchModal/>
        <NewProjectModal/>
        <NewWorkspaceModal/>
        <TaskAssigneeChangeModal/>
        <TaskDateChangeModal/>
        <TaskTaskBoardModal/>
        <WorkflowChangeStatusModal/>
        <NewTaskModal/>
        <NewReminderModal/>

        <WorkspaceMemberPickerModal/>
        <NewCalendarIntegrationModal/>
        <NewTaskBoardModal/>

        <ProjectPickerModal/>
        <ProjectPickerModalV2/>
        <WorkspacePickerModal/>
        <ProjectMemberPickerModal/>
        <TopicPickerModal/>
        <ProjectWorkflowStatusModal/>
        <WorkspaceWideWorkflowStatusPickerModal/>
        <BoardPickerModal/>
        <NewTopicModal/>
        <UpgradeWorkspaceModal/>
        <NotebookInitializeModal/>
        <NotebookPickerModal/>
        <NoteTagPickerModal/>
        <NoteHistoryModal/>
        <TaskCustomFieldEditorModal/>
        <TaskCustomFieldOptionPickerModal/>
        <IconAndColorPickerModal/>

        <PasswordChangeModal/>
        <WhatsNewModal/>
        <TourModal/>
        <UploadStatusModal/>
        <TaskContextMenu/>

    </>
);

const WorkspaceModalProvider: React.FC<WorkspaceModalProviderProps> = ({}) => {
    return (
        <ErrorBoundary message={"An unexpected error occurred while rendering workspace modals."}>
            {workspaceModals}
        </ErrorBoundary>);
};

export default WorkspaceModalProvider;
