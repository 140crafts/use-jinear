import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {ProjectDto, TopicDto} from "@/model/be/jinear-core";
import {useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery} from "@/store/api/topicListingApi";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import {LuTag} from "react-icons/lu";
import styles from "./MultipleProjectsTopicFilterButton.module.css";

interface MultipleProjectsTopicFilterButtonProps {
    workspaceId: string;
    activeProjectsOfAccount: ProjectDto[];
}

const MultipleProjectsTopicFilterButton: React.FC<MultipleProjectsTopicFilterButtonProps> = ({workspaceId, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const [pickerVisible, setPickerVisible] = useState(false);
    const selectedProjectIds = useQueryState<string[]>("projectIdList", queryStateArrayParser);
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const isEmpty = selectedTopicIds == null || selectedTopicIds.length == 0;

    const {currentData: topicsOfActiveProjectsResponse} = useRetrieveTopicsOfAccountActiveProjectsGroupedByProjectIdQuery(workspaceId);
    const topicsOfActiveProjectsGroupedByProjectId = topicsOfActiveProjectsResponse?.data;

    const projectsWhoseTopicsArePickable = selectedProjectIds != null && selectedProjectIds.length != 0 ?
        activeProjectsOfAccount.filter((project) => selectedProjectIds.indexOf(project.projectId) != -1) :
        activeProjectsOfAccount;
    const showsProjectNameNextToTopicName = projectsWhoseTopicsArePickable.length > 1;
    const pickableTopics = projectsWhoseTopicsArePickable.flatMap(
        (project) => topicsOfActiveProjectsGroupedByProjectId?.[project.projectId] ?? []
    );
    const selectedTopics = Object.values(topicsOfActiveProjectsGroupedByProjectId ?? {}).flat().filter(
        (topic) => selectedTopicIds != null && selectedTopicIds.indexOf(topic.topicId) != -1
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

    return (
        <>
            <Button
                heightVariant={ButtonHeight.short}
                variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
                onClick={() => setPickerVisible(true)}
            >
                {isEmpty ? (
                    <div className={styles.singleItem}>
                        <LuTag/>
                        {t("taskFilterTopicFilterButtonEmpty")}
                    </div>
                ) : (
                    <b>
                        {selectedTopicIds.length == 1 && selectedTopics.length == 1 ? (
                            <div className={styles.singleItem}>
                                <LuTag/>
                                {selectedTopics[0].name}
                            </div>
                        ) : (
                            t("taskFilterTopicFilterButtonSelected").replace("${count}", `${selectedTopicIds.length}`)
                        )}
                    </b>
                )}
            </Button>
            {pickerVisible && topicsOfActiveProjectsGroupedByProjectId && (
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
                    requestClose={() => setPickerVisible(false)}
                />
            )}
        </>
    );
};

export default MultipleProjectsTopicFilterButton;
