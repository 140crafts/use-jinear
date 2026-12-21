import Line from "@/components/line/Line";
import TabbedPanel from "@/components/tabbedPanel/TabbedPanel";
import TabView from "@/components/tabbedPanel/tabView/TabView";
import TeamCustomFieldSettings from "@/components/teamSettingsScreen/teamCustomFieldSettings/TeamCustomFieldSettings";
import TeamNameSettings from "@/components/teamSettingsScreen/teamNameSettings/TeamNameSettings";
import TeamStateSettings from "@/components/teamSettingsScreen/teamStateSettings/TeamStateSettings";
import TeamTaskVisibilityTypeSettings
    from "@/components/teamSettingsScreen/teamTaskVisibilityTypeSettings/TeamTaskVisibilityTypeSettings";
import TeamTopicSettings from "@/components/teamSettingsScreen/teamTopicSettings/TeamTopicSettings";
import TeamWorkflowSettings from "@/components/teamSettingsScreen/teamWorkflowSettings/TeamWorkflowSettings";
import {useTeamRole} from "@/hooks/useTeamRole";
import {useRetrieveWorkspaceTeamsQuery} from "@/store/api/teamApi";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./index.module.css";
import {useWorkspaceOwnerOrAdminOrTeamAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrTeamAdmin";
import {useParams} from "react-router-dom";

interface SettingsScreenProps {
}

const SettingsScreen: React.FC<SettingsScreenProps> = ({}) => {
    const {t} = useTranslation();
    const params = useParams();
    const workspaceName: string = params?.workspaceName as string;
    const teamUsername: string = params?.teamUsername as string;

    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const {
        data: teamsResponse,
        isFetching: isTeamsFetching
    } = useRetrieveWorkspaceTeamsQuery(workspace?.workspaceId || "", {
        skip: workspace == null
    });
    const team = teamsResponse?.data.find((teamDto) => teamDto.username == teamUsername);
    const teamRole = useTeamRole({workspaceId: workspace?.workspaceId, teamId: team?.teamId});

    const accountHasEditRole = useWorkspaceOwnerOrAdminOrTeamAdmin({
        workspaceId: team?.workspaceId,
        teamId: team?.teamId
    });

    return (
        <div className={styles.container}>
            {team && workspace && (
                <TabbedPanel>
                    <TabView name="general" label={t("teamSettingsPageGeneralTab")} containerClassName={styles.tabContent}>
                        <TeamNameSettings team={team} accountHasEditRole={accountHasEditRole}/>
                        <Line/>
                        <TeamTaskVisibilityTypeSettings team={team} workspace={workspace} accountHasEditRole={accountHasEditRole}/>
                        {teamRole == "ADMIN" && (
                            <>
                                <Line/>
                                <TeamStateSettings team={team}/>
                            </>
                        )}
                    </TabView>
                    <TabView name="topics" label={t("teamSettingsPageTopicsTab")} containerClassName={styles.tabContent}>
                        <TeamTopicSettings workspace={workspace} team={team}/>
                    </TabView>
                    <TabView name="workflow" label={t("teamSettingsPageWorkflowTab")} containerClassName={styles.tabContent}>
                        <TeamWorkflowSettings teamId={team.teamId} teamRole={teamRole}/>
                    </TabView>
                    <TabView name="custom-fields" label={t("teamSettingsPageCustomFieldsTab")} containerClassName={styles.tabContent}>
                        <TeamCustomFieldSettings workspace={workspace} team={team} accountHasEditRole={accountHasEditRole}/>
                    </TabView>
                </TabbedPanel>
            )}
        </div>
    );
};

export default SettingsScreen;
