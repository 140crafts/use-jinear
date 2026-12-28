import type {ProjectDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./AllTasksScreenHeader.module.css";

interface AllTasksScreenHeaderProps {
    isAssignmentsView: boolean;
    selectedProjects?: ProjectDto[];
}

const AllTasksScreenHeader: React.FC<AllTasksScreenHeaderProps> = ({isAssignmentsView, selectedProjects}) => {
    const {t} = useTranslation();

    const describeProjectScope = (projects: ProjectDto[]) => {
        if (projects.length == 0) {
            return t("allTasksScreenSubtitleScopeAllProjects");
        }
        if (projects.length == 1) {
            return t("allTasksScreenSubtitleScopeSingleProject").split("${projectName}").join(projects[0].name);
        }
        return t("allTasksScreenSubtitleScopeMultipleProjects").split("${count}").join(`${projects.length}`);
    };

    const [subtitleTextBeforeProjectScope, subtitleTextAfterProjectScope] =
        t(isAssignmentsView ? "assignmentsScreenSubtitle" : "allTasksScreenSubtitle").split("${projectScope}");

    return (
        <div className={styles.container}>
            <h2>{t(isAssignmentsView ? "assignmentsScreenTitle" : "allTasksScreenTitle")}</h2>
            {selectedProjects && (
                <div>
                    {subtitleTextBeforeProjectScope}
                    <b>{describeProjectScope(selectedProjects)}</b>
                    {subtitleTextAfterProjectScope}
                </div>
            )}
        </div>
    );
};

export default AllTasksScreenHeader;
