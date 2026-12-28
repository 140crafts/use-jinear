import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ProjectDto, TopicDto, WorkspaceDto} from "@/model/be/jinear-core";
import {shortenStringIfMoreThanMaxLength} from "@/util/textUtil";
import cn from "classnames";
import React from "react";
import styles from "./TopicItemButton.module.css";

interface TopicItemButtonProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
    topic: TopicDto;
}

const TopicItemButton: React.FC<TopicItemButtonProps> = ({workspace, project, topic}) => {
    return (
        <Button
            className={cn(styles.button, "line-clamp")}
            variant={ButtonVariants.hoverFilled}
            heightVariant={ButtonHeight.short}
            href={`/${workspace.username}/tasks/${project.username}/tasks?topicIds=${topic.topicId}`}
        >
            {shortenStringIfMoreThanMaxLength({text: topic.name, maxLength: 34})}
        </Button>
    );
};

export default TopicItemButton;
