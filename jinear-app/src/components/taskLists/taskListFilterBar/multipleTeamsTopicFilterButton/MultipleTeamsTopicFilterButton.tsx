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
import type {TeamDto, TopicDto} from "@/model/be/jinear-core";
import {useRetrieveTopicsOfAccountActiveTeamsGroupedByTeamIdQuery} from "@/store/api/topicListingApi";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import {LuTag} from "react-icons/lu";
import styles from "./MultipleTeamsTopicFilterButton.module.css";

interface MultipleTeamsTopicFilterButtonProps {
    workspaceId: string;
    activeTeamsOfAccount: TeamDto[];
}

const MultipleTeamsTopicFilterButton: React.FC<MultipleTeamsTopicFilterButtonProps> = ({workspaceId, activeTeamsOfAccount}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const [pickerVisible, setPickerVisible] = useState(false);
    const selectedTeamIds = useQueryState<string[]>("teamIdList", queryStateArrayParser);
    const selectedTopicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const isEmpty = selectedTopicIds == null || selectedTopicIds.length == 0;

    const {currentData: topicsOfActiveTeamsResponse} = useRetrieveTopicsOfAccountActiveTeamsGroupedByTeamIdQuery(workspaceId);
    const topicsOfActiveTeamsGroupedByTeamId = topicsOfActiveTeamsResponse?.data;

    const teamsWhoseTopicsArePickable = selectedTeamIds != null && selectedTeamIds.length != 0 ?
        activeTeamsOfAccount.filter((team) => selectedTeamIds.indexOf(team.teamId) != -1) :
        activeTeamsOfAccount;
    const showsTeamNameNextToTopicName = teamsWhoseTopicsArePickable.length > 1;
    const pickableTopics = teamsWhoseTopicsArePickable.flatMap(
        (team) => topicsOfActiveTeamsGroupedByTeamId?.[team.teamId] ?? []
    );
    const selectedTopics = Object.values(topicsOfActiveTeamsGroupedByTeamId ?? {}).flat().filter(
        (topic) => selectedTopicIds != null && selectedTopicIds.indexOf(topic.topicId) != -1
    );

    const retrieveTeamNameOfTopic = (topic: TopicDto) =>
        activeTeamsOfAccount.find((team) => team.teamId == topic.teamId)?.name;

    const toPickerElement = (topic: TopicDto): IGenericPickerModalElement => ({
        id: topic.topicId,
        label: showsTeamNameNextToTopicName ? `${topic.name} (${retrieveTeamNameOfTopic(topic)})` : topic.name,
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
            {pickerVisible && topicsOfActiveTeamsGroupedByTeamId && (
                <GenericSelectModal
                    visible={true}
                    title={t("topicPickerModalTitle")}
                    multiple={true}
                    modalData={pickableTopics.map(toPickerElement)}
                    initialSelectionOnMultiple={selectedTopics.map(toPickerElement)}
                    onPick={onPick}
                    searchable={true}
                    searchInputPlaceholder={t("taskFilterMultipleTeamsTopicPickerSearchPlaceholder")}
                    emptyLabel={t("topicPickerModalEmptyState")}
                    requestClose={() => setPickerVisible(false)}
                />
            )}
        </>
    );
};

export default MultipleTeamsTopicFilterButton;
