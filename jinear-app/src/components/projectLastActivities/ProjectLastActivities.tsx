import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import LastProjectActivitiesList from "../lastActivitiesScreen/lastProjectActivitiesList/LastProjectActivitiesList";
import styles from "./ProjectLastActivities.module.css";

interface ProjectLastActivitiesProps {
    workspaceId: string;
    projectId: string;
    className?: string;
}

const ProjectLastActivities: React.FC<ProjectLastActivitiesProps> = ({workspaceId, projectId, className}) => {
    const {t} = useTranslation();
    return (
        <div className={cn(styles.container, className)}>
            <span>{t("projectLastActivitiesTitle")}</span>
            <LastProjectActivitiesList
                workspaceId={workspaceId}
                projectId={projectId}
                contentContainerClassName={styles.listContentContainerClassName}
                size={10}
            />
        </div>
    );
};

export default ProjectLastActivities;
