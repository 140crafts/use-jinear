import TabbedPanel from "@/components/tabbedPanel/TabbedPanel";
import TabView from "@/components/tabbedPanel/tabView/TabView";
import WorkspaceInfoTab from "@/components/workspaceSettingsScreen/workspaceInfoTab/WorkspaceInfoTab";
import WorkspaceBillingTab from "@/components/workspaceSettingsScreen/workspaceBillingTab/WorkspaceBillingTab";
import WorkspaceCustomFieldsTab
    from "@/components/workspaceSettingsScreen/workspaceCustomFieldsTab/WorkspaceCustomFieldsTab";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner";
import {useRetrieveWorkspaceTeamsQuery} from "@/store/api/teamApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useParams} from "react-router-dom";

interface WorkspaceSettingsScreenProps {
}

const WorkspaceSettingsScreen: React.FC<WorkspaceSettingsScreenProps> = ({}) => {
    const {t} = useTranslation();
    const {workspaceName} = useParams();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));

    const {data: teamsResponse} = useRetrieveWorkspaceTeamsQuery(workspace?.workspaceId || "", {
        skip: workspace == null,
    });
    const team = teamsResponse?.data?.find((team) => team);
    const isWorkspaceOwnerOrAdmin = useWorkspaceRoleIsAdminOrOwner({workspaceId: workspace?.workspaceId});

    return (
        <div className={styles.container}>
            <TabbedPanel initialTabName="workflow">
                <TabView name="workspace-info" label={t("workspaceSettingsPageWorkspaceInfoTab")}>
                    {workspace && <WorkspaceInfoTab workspace={workspace}/>}
                </TabView>
                <TabView name="billing" label={t("billingTitle")}>
                    {workspace && <WorkspaceBillingTab workspace={workspace}/>}
                </TabView>
                {workspace && isWorkspaceOwnerOrAdmin && (
                    <TabView name="custom-fields" label={t("workspaceSettingsPageCustomFieldsTab")}>
                        <WorkspaceCustomFieldsTab workspace={workspace}/>
                    </TabView>
                )}
            </TabbedPanel>
        </div>
    );
};

export default WorkspaceSettingsScreen;
