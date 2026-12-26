import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto} from "@/model/be/jinear-core";
import React from "react";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./ProjectFilterButton.module.css";
import {useProjectFilterSelection} from "./useProjectFilterSelection";

interface ProjectFilterButtonProps {
    workspaceId: string;
    activeProjectsOfAccount: ProjectDto[];
}

const ProjectFilterButton: React.FC<ProjectFilterButtonProps> = ({workspaceId, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedProjects, popPicker} = useProjectFilterSelection(workspaceId, activeProjectsOfAccount);

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="projectIdList" popPicker={popPicker}>
            <div className={styles.singleItem}>
                <ProjectIcon project={selectedProjects.length == 1 ? selectedProjects[0] : undefined}/>
                {selectedProjects.length == 1 ?
                    <b>{selectedProjects[0].name}</b> :
                    <b>{t("taskFilterProjectFilterButtonSelected").replace("${count}", `${selectedProjects.length}`)}</b>}
            </div>
        </SelectedFilterButton>
    );
};

export default ProjectFilterButton;
