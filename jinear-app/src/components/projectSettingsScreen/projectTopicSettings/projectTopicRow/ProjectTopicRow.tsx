import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {TopicDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoPencil} from "react-icons/io5";
import {LuListChecks} from "react-icons/lu";
import styles from "./ProjectTopicRow.module.scss";

interface ProjectTopicRowProps {
    topic: TopicDto;
    topicTasksPath: string;
    topicEditPath: string;
}

const ProjectTopicRow: React.FC<ProjectTopicRowProps> = ({topic, topicTasksPath, topicEditPath}) => {
    const {t} = useTranslation();

    return (
        <div className={styles.container}>
            <div className={styles.colorSwatchContainer}>
                <div className={styles.colorSwatch} style={{backgroundColor: `#${topic.color}`}}/>
            </div>
            <div className={styles.labelContainer}>
                <span className={styles.name}>{topic.name}</span>
                <span className={styles.tag}>{topic.tag}</span>
            </div>
            <div className={styles.actionContainer}>
                <Button
                    href={topicTasksPath}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.hoverFilled2}
                    data-tooltip-right={t("projectTopicRowShowTasksTooltip")}
                >
                    <LuListChecks/>
                </Button>
                <Button
                    href={topicEditPath}
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.hoverFilled2}
                    data-tooltip-right={t("projectTopicRowEditTooltip")}
                >
                    <IoPencil/>
                </Button>
            </div>
        </div>
    );
};

export default ProjectTopicRow;
