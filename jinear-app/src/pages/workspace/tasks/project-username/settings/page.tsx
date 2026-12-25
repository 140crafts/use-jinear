import Line from "@/components/line/Line";
import TabbedPanel from "@/components/tabbedPanel/TabbedPanel";
import TabView from "@/components/tabbedPanel/tabView/TabView";
import ProjectCustomFieldSettings from "@/components/projectSettingsScreen/projectCustomFieldSettings/ProjectCustomFieldSettings";
import ProjectIconSettings from "@/components/projectSettingsScreen/projectIconSettings/ProjectIconSettings";
import ProjectNameSettings from "@/components/projectSettingsScreen/projectNameSettings/ProjectNameSettings";
import ProjectStateSettings from "@/components/projectSettingsScreen/projectStateSettings/ProjectStateSettings";
import ProjectTaskVisibilityTypeSettings
    from "@/components/projectSettingsScreen/projectTaskVisibilityTypeSettings/ProjectTaskVisibilityTypeSettings";
import ProjectTopicSettings from "@/components/projectSettingsScreen/projectTopicSettings/ProjectTopicSettings";
import ProjectWorkflowSettings from "@/components/projectSettingsScreen/projectWorkflowSettings/ProjectWorkflowSettings";
import {useProjectRole} from "@/hooks/useProjectRole";
import {useRetrieveWorkspaceProjectsQuery} from "@/store/api/projectApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import {useParams} from "react-router-dom";

interface SettingsScreenProps {
}

const SettingsScreen: React.FC<SettingsScreenProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const projectUsername: string = params?.projectUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        data: projectsResponse,
        isFetching: isProjectsFetching
    } = useRetrieveWorkspaceProjectsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });
    const project = projectsResponse?.data.find((projectDto) => projectDto.username == projectUsername);
    const projectRole = useProjectRole({workspaceId: workspace?.workspaceId, projectId: project?.projectId});

    const accountHasEditRole = useWorkspaceOwnerOrAdminOrProjectAdmin({
        workspaceId: project?.workspaceId,
        projectId: project?.projectId
    });

    return (
        <div className={styles.container}>
            {project && workspace && (
                <TabbedPanel>
                    <TabView name="general" label={t("projectSettingsPageGeneralTab")} containerClassName={styles.tabContent}>
                        <ProjectNameSettings project={project} accountHasEditRole={accountHasEditRole}/>
                        <Line/>
                        <ProjectIconSettings project={project} accountHasEditRole={accountHasEditRole}/>
                        <Line/>
                        <ProjectTaskVisibilityTypeSettings project={project} workspace={workspace} accountHasEditRole={accountHasEditRole}/>
                        {projectRole == "ADMIN" && (
                            <>
                                <Line/>
                                <ProjectStateSettings project={project}/>
                            </>
                        )}
                    </TabView>
                    <TabView name="topics" label={t("projectSettingsPageTopicsTab")} containerClassName={styles.tabContent}>
                        <ProjectTopicSettings workspace={workspace} project={project}/>
                    </TabView>
                    <TabView name="workflow" label={t("projectSettingsPageWorkflowTab")} containerClassName={styles.tabContent}>
                        <ProjectWorkflowSettings projectId={project.projectId} projectRole={projectRole}/>
                    </TabView>
                    <TabView name="custom-fields" label={t("projectSettingsPageCustomFieldsTab")} containerClassName={styles.tabContent}>
                        <ProjectCustomFieldSettings workspace={workspace} project={project} accountHasEditRole={accountHasEditRole}/>
                    </TabView>
                </TabbedPanel>
            )}
        </div>
    );
};

export default SettingsScreen;
