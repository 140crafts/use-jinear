import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveProjectTopicsQuery} from "@/store/api/topicListingApi";
import React from "react";
import {LuPlus} from "react-icons/lu";
import styles from "./ProjectTopicSettings.module.scss";
import ProjectTopicRow from "./projectTopicRow/ProjectTopicRow";

interface ProjectTopicSettingsProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const ProjectTopicSettings: React.FC<ProjectTopicSettingsProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const projectTasksPath = `/${workspace.username}/tasks/${encodeURIComponent(project.username)}`;
    const {
        currentData: projectTopicListingResponse,
        isFetching: isProjectTopicListingFetching
    } = useRetrieveProjectTopicsQuery(project.projectId);
    const projectTopics = projectTopicListingResponse?.data.content;

    return (
        <div className={styles.container}>
            <span>{t("projectTopicSettingsDescription")}</span>
            {isProjectTopicListingFetching && projectTopicListingResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {projectTopics && (
                <>
                    {projectTopics.length == 0 && (
                        <div className={styles.emptyState}>{t("projectTopicSettingsEmpty")}</div>
                    )}
                    {projectTopics.length != 0 && (
                        <div className={styles.topicList}>
                            {projectTopics.map((topic) => (
                                <ProjectTopicRow
                                    key={topic.topicId}
                                    topic={topic}
                                    topicTasksPath={`${projectTasksPath}/tasks?topicIds=${topic.topicId}`}
                                    topicEditPath={`${projectTasksPath}/topic/edit/${topic.topicId}`}
                                />
                            ))}
                        </div>
                    )}
                    {project.projectState == "ACTIVE" && (
                        <div className={styles.listFooter}>
                            <Button
                                variant={ButtonVariants.contrast}
                                heightVariant={ButtonHeight.short}
                                href={`${projectTasksPath}/topic/new`}
                            >
                                <LuPlus/>
                                {t("projectTopicSettingsNewTopicButton")}
                            </Button>
                        </div>
                    )}
                </>
            )}
        </div>
    );
};

export default ProjectTopicSettings;
