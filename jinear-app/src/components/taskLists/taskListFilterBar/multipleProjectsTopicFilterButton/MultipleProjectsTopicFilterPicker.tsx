import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import useTranslation from "@/locales/useTranslation";
import type {ProjectDto, TopicDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./MultipleProjectsTopicFilterPicker.module.css";
import {useMultipleProjectsTopicFilterSelection} from "./useMultipleProjectsTopicFilterSelection";

interface MultipleProjectsTopicFilterPickerProps {
    workspaceId: string;
    activeProjectsOfAccount: ProjectDto[];
    requestClose: () => void;
}

const MultipleProjectsTopicFilterPicker: React.FC<MultipleProjectsTopicFilterPickerProps> = ({
                                                                                                 workspaceId,
                                                                                                 activeProjectsOfAccount,
                                                                                                 requestClose
                                                                                             }) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const selectedProjectIds = useQueryState<string[]>("projectIdList", queryStateArrayParser);
    const {selectedTopics, topicsOfActiveProjectsGroupedByProjectId} = useMultipleProjectsTopicFilterSelection(workspaceId);

    const projectsWhoseTopicsArePickable = selectedProjectIds != null && selectedProjectIds.length != 0 ?
        activeProjectsOfAccount.filter((project) => selectedProjectIds.indexOf(project.projectId) != -1) :
        activeProjectsOfAccount;
    const showsProjectNameNextToTopicName = projectsWhoseTopicsArePickable.length > 1;
    const pickableTopics = projectsWhoseTopicsArePickable.flatMap(
        (project) => topicsOfActiveProjectsGroupedByProjectId?.[project.projectId] ?? []
    );

    const retrieveProjectNameOfTopic = (topic: TopicDto) =>
        activeProjectsOfAccount.find((project) => project.projectId == topic.projectId)?.name;

    const toPickerElement = (topic: TopicDto): IGenericPickerModalElement => ({
        id: topic.topicId,
        label: showsProjectNameNextToTopicName ? `${topic.name} (${retrieveProjectNameOfTopic(topic)})` : topic.name,
        data: topic,
        Icon: <span className={styles.colorDot} style={{backgroundColor: `#${topic.color}`}}/>
    });

    const onPick = (pickedList: IGenericPickerModalElement[]) => {
        setQueryState("topicIds", queryStateAnyToStringConverter(pickedList.map((element) => element.id)));
    };

    if (!topicsOfActiveProjectsGroupedByProjectId) {
        return null;
    }

    return (
        <GenericSelectModal
            visible={true}
            title={t("topicPickerModalTitle")}
            multiple={true}
            modalData={pickableTopics.map(toPickerElement)}
            initialSelectionOnMultiple={selectedTopics.map(toPickerElement)}
            onPick={onPick}
            searchable={true}
            searchInputPlaceholder={t("taskFilterMultipleProjectsTopicPickerSearchPlaceholder")}
            emptyLabel={t("topicPickerModalEmptyState")}
            requestClose={requestClose}
        />
    );
};

export default MultipleProjectsTopicFilterPicker;
