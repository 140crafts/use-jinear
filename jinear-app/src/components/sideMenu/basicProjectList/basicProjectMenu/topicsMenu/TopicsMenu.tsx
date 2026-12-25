import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import {useRetrieveProjectTopicsQuery} from "@/store/api/topicListingApi";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./TopicsMenu.module.css";
import TopicItemButton from "./topicItemButton/TopicItemButton";
import TopicsMenuTitle from "./topicsMenuTitle/TopicsMenuTitle";
import {useFeatureFlag} from "@/hooks/useFeatureFlag";

interface TopicsMenuProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
}

const VISIBLE_SIZE = 4;

const TopicsMenu: React.FC<TopicsMenuProps> = ({workspace, project}) => {
    const {t} = useTranslation();
    const extendedSideMenuProjectActionButtonsVisible = useFeatureFlag("EXTENDED_SIDE_MENU_PROJECT_ACTION_BUTTONS_VISIBLE");

    const {currentData: projectTopicListingResponse, isFetching} = useRetrieveProjectTopicsQuery(project.projectId);

    const hasMore =
        projectTopicListingResponse?.data.totalElements != null && projectTopicListingResponse?.data.totalElements > VISIBLE_SIZE;
    const notVisibleSize = hasMore ? projectTopicListingResponse?.data.totalElements - VISIBLE_SIZE : 0;

    return (
        <div className={styles.container}>
            <TopicsMenuTitle workspace={workspace} project={project}/>
            {extendedSideMenuProjectActionButtonsVisible && <div className={styles.list}>
                {isFetching && projectTopicListingResponse == null && <CircularLoading/>}
                {projectTopicListingResponse?.data?.content?.slice(0, VISIBLE_SIZE).map((topicDto) => (
                    <TopicItemButton
                        key={`side-menu-topic-list-topic-${topicDto.topicId}`}
                        workspace={workspace}
                        project={project}
                        topic={topicDto}
                    />
                ))}
                {hasMore && (
                    <Button
                        variant={ButtonVariants.hoverFilled}
                        className={styles.hasMoreButton}
                        heightVariant={ButtonHeight.short}
                        href={`/${workspace.username}/tasks/${project.username}/topic/list`}
                    >
                        {t("sideMenuProjectTopicListsShowMore").replace("${number}", `${notVisibleSize}`)}
                    </Button>
                )}
            </div>}
        </div>
    );
};

export default TopicsMenu;
