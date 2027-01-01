import {BrowserRouter, Navigate, Outlet, Route, Routes} from 'react-router-dom'
import LoginPage from '@/pages/login/LoginPage.tsx'
import AppPage from '@/pages/app/AppPage.tsx'
import ModalProvider from "@/components/modal-provider/ModalProvider.tsx";
import FirebaseProvider from "@/components/firebaseProvider/FirebaseProvider.tsx";
import DateFnsConfigration from "@/components/dateFnsConfigration/DateFnsConfigration.tsx";
import AuthCheck from "@/components/authCheck/AuthCheck.tsx";
import ForcePasswordChangeChecker from "@/components/forcePasswordChangeChecker/ForcePasswordChangeChecker.tsx";
import WorkspaceAndProjectChangeListener
    from "@/components/workspaceAndProjectChangeListener/WorkspaceAndProjectChangeListener.tsx";
import ProjectRouteLayout from "@/components/projectRouteLayout/ProjectRouteLayout.tsx";
import OnboardListener from "@/components/onboardListener/OnboardListener.tsx";
import WebViewEventListener from "@/components/webViewEventListener/WebViewEventListener.tsx";
import ToasterProvider from "@/components/toasterProvider/ToasterProvider.tsx";
import BodyFixer from "@/components/bodyFixer/BodyFixer.tsx";
import RegisterPage from "@/pages/register/page.tsx";
import ForgotPasswordPage from "@/pages/forgot-password/page.tsx";
import NewWorkspaceScreen from "@/pages/new-workspace/page.tsx";
import DeleteAccountCompletePage from "@/pages/engage/delete-account-complete/page.tsx";
import ResetPasswordCompletePage from "@/pages/engage/reset-password-complete/page.tsx";
import WorkspaceInvitationResponseScreen from "@/pages/engage/workspace-invitation/page.tsx";
import WorkspaceLayout from "@/pages/workspace/workspace-layout/layout.tsx";
import WorkspacePage from "@/pages/workspace/workspace-home/page.tsx";
import CalendarLayout from "@/pages/workspace/calendar/calendar-layout/layout.tsx";
import CalendarPage from "@/pages/workspace/calendar/calendar-page/page.tsx";
import CalendarMembersPage from "@/pages/workspace/calendar/calendar-id/members/page.tsx";
import CalendarSettingsPage from "@/pages/workspace/calendar/calendar-id/settings/page.tsx";
import FilesLayout from "@/pages/workspace/files/files-layout/layout.tsx";
import FilesPage from "@/pages/workspace/files/files-page/page.tsx";
import InboxScreen from "@/pages/workspace/inbox/page.tsx";
import WorkspaceMembersScreen from "@/pages/workspace/members/page.tsx";
import WorkspaceSettingsScreen from "@/pages/workspace/settings/page.tsx";
import TaskDetailPage from "@/pages/workspace/task/task-detail/page.tsx";
import TasksLayout from "@/pages/workspace/tasks/tasks-layout/layout.tsx";
import WorkspaceTasksPage from "@/pages/workspace/tasks/tasks-page/page.tsx";
import ProjectPage from "@/pages/workspace/tasks/project-username/project-directory-page/page.tsx";
import FilesScreen from "@/pages/workspace/tasks/project-username/files/page.tsx";
import ProjectMembersScreen from "@/pages/workspace/tasks/project-username/members/page.tsx";
import SettingsScreen from "@/pages/workspace/tasks/project-username/settings/page.tsx";
import TaskBoardListScreen from "@/pages/workspace/tasks/project-username/task-boards/page.tsx";
import TaskBoardDetailScreen from "@/pages/workspace/tasks/project-username/task-boards/taskBoard-id/page.tsx";
import TasksScreen from "@/pages/workspace/tasks/project-username/tasks/page.tsx";
import EditTopicScreen from "@/pages/workspace/tasks/project-username/topic/edit/topic-id/page.tsx";
import ProjectTopicListScreen from "@/pages/workspace/tasks/project-username/topic/list/page.tsx";
import NewTopicPage from "@/pages/workspace/tasks/project-username/topic/new/page.tsx";
import AssignedToMeRedirectPage from "@/pages/workspace/tasks/assigned-to-me/page.tsx";
import AllTasksPage from "@/pages/workspace/tasks/all-tasks/page.tsx";
import LastActivitiesScreen from "@/pages/workspace/tasks/last-activities/page.tsx";
import ProjectsPage from "@/pages/workspace/tasks/projects/page.tsx";
import ReloadQueryRefetchHandler from "@/components/reloadQueryRefetchHandler/ReloadQueryRefetchHandler.tsx";
import OfflinePrefetchManager from "@/components/offlinePrefetchManager/OfflinePrefetchManager.tsx";
import WorkspaceActivityChangedDomainsPoller from "@/components/workspaceActivityChangedDomainsPoller/WorkspaceActivityChangedDomainsPoller.tsx";
import PendingDraftSubmitter from "@/components/pendingDraftSubmitter/PendingDraftSubmitter.tsx";
import TourOfferCard from "@/components/tourOfferCard/TourOfferCard.tsx";
import WorkspaceModalProvider from "@/components/modal-provider/WorkspaceModalProvider.tsx";
import NotesLayout from "@/pages/workspace/notebook/notebook-layout/layout.tsx";
import NotePage from "@/pages/workspace/notebook/note";
import NotebookDetailPage from "@/pages/workspace/notebook/notebook-detail/NotebookDetailPage.tsx";
import NotebookFirstNoteNavigator from "@/pages/workspace/notebook/page.tsx";
import AdminLayout from "@/pages/admin/admin-layout/layout.tsx";
import InstanceGeneralSettingsPage from "@/pages/admin/instance-settings/general/page.tsx";
import AdminWorkspacesPage from "@/pages/admin/workspaces/page.tsx";
import AdminProjectsPage from "@/pages/admin/projects/page.tsx";
import AdminAccountsPage from "@/pages/admin/accounts/page.tsx";
import AdminMcpPage from "@/pages/admin/mcp/page.tsx";
import OauthConsentPage from "@/pages/oauth/consent/page.tsx";
import OauthConsentReturnListener from "@/components/oauthConsentReturnListener/OauthConsentReturnListener.tsx";
import EasterEggEffects from "@/components/easterEggEffects/EasterEggEffects.tsx";
import KeyboardShortcuts from "@/components/keyboardShortcuts/KeyboardShortcuts.tsx";

export default function App() {
    return (
        <BrowserRouter>
            {/*<OfflineBanner/>*/}
            <DateFnsConfigration/>
            <FirebaseProvider/>
            <AuthCheck/>
            <ForcePasswordChangeChecker/>
            <OnboardListener/>
            <WebViewEventListener/>
            <ToasterProvider/>
            <BodyFixer/>
            <KeyboardShortcuts/>

            <ReloadQueryRefetchHandler/>
            <OfflinePrefetchManager/>
            <WorkspaceActivityChangedDomainsPoller/>
            <PendingDraftSubmitter/>
            <OauthConsentReturnListener/>
            <Routes>

                <Route path="*" element={<Navigate to="/" replace/>}/>
                <Route path="/" element={<AppPage/>}/>

                <Route path="/forgot-password" element={<ForgotPasswordPage/>}/>
                <Route path="/login" element={<LoginPage/>}/>
                <Route path="/register" element={<RegisterPage/>}/>
                <Route path="/new-workspace" element={<NewWorkspaceScreen/>}/>
                <Route path="/oauth/consent" element={<OauthConsentPage/>}/>

                <Route path={'/engage'}>
                    <Route path={'delete-account-complete'} element={<DeleteAccountCompletePage/>}/>
                    <Route path={'reset-password-complete'} element={<ResetPasswordCompletePage/>}/>
                    <Route path={'workspace-invitation'} element={<WorkspaceInvitationResponseScreen/>}/>
                </Route>

                <Route path="/admin" element={<AdminLayout/>}>
                    <Route index element={<Navigate to="instance-settings/general" replace/>}/>
                    <Route path="instance-settings">
                        <Route index element={<Navigate to="general" replace/>}/>
                        <Route path="general" element={<InstanceGeneralSettingsPage/>}/>
                    </Route>
                    <Route path="workspaces" element={<AdminWorkspacesPage/>}/>
                    <Route path="projects" element={<AdminProjectsPage/>}/>
                    <Route path="accounts" element={<AdminAccountsPage/>}/>
                    <Route path="mcp" element={<AdminMcpPage/>}/>
                </Route>

                <Route path="/:workspaceName"
                       element={
                           <>
                               <WorkspaceAndProjectChangeListener/>
                               <WorkspaceModalProvider/>
                               <TourOfferCard/>
                               <WorkspaceLayout/>
                           </>}
                >
                    <Route index element={<WorkspacePage/>}/>

                    <Route path="inbox" element={<InboxScreen/>}/>
                    <Route path="members" element={<WorkspaceMembersScreen/>}/>
                    <Route path="settings" element={<WorkspaceSettingsScreen/>}/>
                    <Route path="task/:taskTag" element={<TaskDetailPage/>}/>


                    <Route path="tasks" element={<TasksLayout/>}>
                        <Route index element={<WorkspaceTasksPage/>}/>
                        <Route path="all-tasks" element={<AllTasksPage/>}/>
                        <Route path="assigned-to-me" element={<AssignedToMeRedirectPage/>}/>
                        <Route path="last-activities" element={<LastActivitiesScreen/>}/>
                        <Route path="all-projects" element={<ProjectsPage/>}/>
                        <Route path=":projectUsername" element={<ProjectRouteLayout/>}>
                            <Route index element={<ProjectPage/>}/>
                            <Route path="files" element={<FilesScreen/>}/>
                            <Route path="members" element={<ProjectMembersScreen/>}/>
                            <Route path="settings" element={<SettingsScreen/>}/>
                            <Route path="task-boards">
                                <Route index element={<TaskBoardListScreen/>}/>
                                <Route path=":taskBoardId" element={<TaskBoardDetailScreen/>}/>
                            </Route>
                            <Route path="tasks" element={<TasksScreen/>}/>
                            <Route path="topic">
                                <Route index element={<Navigate to="list" replace/>}/>
                                <Route path="list" element={<ProjectTopicListScreen/>}/>
                                <Route index path="new" element={<NewTopicPage/>}/>
                                <Route path="edit/:topicId" element={<EditTopicScreen/>}/>
                            </Route>

                        </Route>
                    </Route>

                    <Route path="notebook" element={<NotesLayout/>}>
                        <Route index element={<NotebookFirstNoteNavigator/>}/>
                        <Route path=":notebookId" element={<NotebookDetailPage/>}/>
                        <Route path=":notebookId/note/:noteId" element={<NotePage/>}/>
                    </Route>

                    <Route path="calendar" element={<CalendarLayout/>}>
                        <Route index element={<CalendarPage/>}/>
                        <Route path=":calendarId">
                            <Route index path="members" element={<CalendarMembersPage/>}/>
                            <Route path="settings" element={<CalendarSettingsPage/>}/>
                        </Route>
                    </Route>

                    <Route path="files" element={<FilesLayout/>}>
                        <Route index element={<FilesPage/>}/>
                    </Route>

                </Route>

            </Routes>

            <ModalProvider/>
            <EasterEggEffects/>
        </BrowserRouter>
    )
}
