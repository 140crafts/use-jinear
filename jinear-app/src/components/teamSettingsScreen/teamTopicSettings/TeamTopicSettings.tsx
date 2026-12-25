import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {TeamDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveTeamTopicsQuery} from "@/store/api/topicListingApi";
import React from "react";
import {LuPlus} from "react-icons/lu";
import styles from "./TeamTopicSettings.module.scss";
import TeamTopicRow from "./teamTopicRow/TeamTopicRow";

interface TeamTopicSettingsProps {
    workspace: WorkspaceDto;
    team: TeamDto;
}

const TeamTopicSettings: React.FC<TeamTopicSettingsProps> = ({workspace, team}) => {
    const {t} = useTranslation();
    const teamTasksPath = `/${workspace.username}/tasks/${encodeURIComponent(team.username)}`;
    const {
        currentData: teamTopicListingResponse,
        isFetching: isTeamTopicListingFetching
    } = useRetrieveTeamTopicsQuery(team.teamId);
    const teamTopics = teamTopicListingResponse?.data.content;

    return (
        <div className={styles.container}>
            <span>{t("teamTopicSettingsDescription")}</span>
            {isTeamTopicListingFetching && teamTopicListingResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {teamTopics && (
                <>
                    {teamTopics.length == 0 && (
                        <div className={styles.emptyState}>{t("teamTopicSettingsEmpty")}</div>
                    )}
                    {teamTopics.length != 0 && (
                        <div className={styles.topicList}>
                            {teamTopics.map((topic) => (
                                <TeamTopicRow
                                    key={topic.topicId}
                                    topic={topic}
                                    topicTasksPath={`${teamTasksPath}/tasks?topicIds=${topic.topicId}`}
                                    topicEditPath={`${teamTasksPath}/topic/edit/${topic.topicId}`}
                                />
                            ))}
                        </div>
                    )}
                    {team.teamState == "ACTIVE" && (
                        <div className={styles.listFooter}>
                            <Button
                                variant={ButtonVariants.contrast}
                                heightVariant={ButtonHeight.short}
                                href={`${teamTasksPath}/topic/new`}
                            >
                                <LuPlus/>
                                {t("teamTopicSettingsNewTopicButton")}
                            </Button>
                        </div>
                    )}
                </>
            )}
        </div>
    );
};

export default TeamTopicSettings;
