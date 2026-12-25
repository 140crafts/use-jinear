import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryStateMultiple
} from "@/hooks/useQueryState";
import type {ProjectDto} from "@/model/be/jinear-core";
import {useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery} from "@/store/api/topicListingApi";
import {popProjectPickerModalV2} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import styles from "./ProjectFilterButton.module.css";

interface ProjectFilterButtonProps {
    workspaceId: string;
    activeProjectsOfAccount: ProjectDto[];
}

const ProjectFilterButton: React.FC<ProjectFilterButtonProps> = ({workspaceId, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const setQueryStateMultiple = useSetQueryStateMultiple();
    const selectedProjectIds = useQueryState<string[]>("projectIdList", queryStateArrayParser);
    const selectedProjects = activeProjectsOfAccount.filter((project) => selectedProjectIds && selectedProjectIds.indexOf(project.projectId) != -1);
    const isEmpty = selectedProjects.length == 0;
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const {currentData: topicsOfActiveProjectsResponse} = useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery(
        workspaceId,
        {skip: selectedTopicIds == null || selectedTopicIds.length == 0}
    );
    const topicsOfActiveProjectsGroupedByProjectId = topicsOfActiveProjectsResponse?.data;

    const isTopicOfProjects = (topicId: string, projectIds: string[]) =>
        projectIds.some((projectId) => topicsOfActiveProjectsGroupedByProjectId?.[projectId]?.some((topic) => topic.topicId == topicId) == true);

    const onPick = (pickedList: ProjectDto[]) => {
        const pickedProjectIds = pickedList.map((project) => project.projectId);
        const selectedTopicIdsOfPickedProjects = pickedProjectIds.length == 0 ?
            selectedTopicIds :
            selectedTopicIds?.filter((topicId) => isTopicOfProjects(topicId, pickedProjectIds));
        setQueryStateMultiple(
            new Map([
                ["projectIdList", queryStateAnyToStringConverter(pickedProjectIds)],
                ["topicIds", queryStateAnyToStringConverter(selectedTopicIdsOfPickedProjects)]
            ])
        );
    };

    const popPicker = () => {
        dispatch(popProjectPickerModalV2({
            visible: true,
            workspaceId,
            multiple: true,
            modalData: activeProjectsOfAccount,
            initialSelectionOnMultiple: selectedProjects,
            onPick
        }));
    };

    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            <div className={styles.singleItem}>
                <ProjectIcon project={selectedProjects.length == 1 ? selectedProjects[0] : undefined}/>
                {isEmpty ? t("taskFilterProjectFilterButtonEmpty") :
                    selectedProjects.length == 1 ? <b>{selectedProjects[0].name}</b> :
                        <b>{t("taskFilterProjectFilterButtonSelected").replace("${count}", `${selectedProjects.length}`)}</b>}
            </div>
        </Button>
    );
};

export default ProjectFilterButton;
