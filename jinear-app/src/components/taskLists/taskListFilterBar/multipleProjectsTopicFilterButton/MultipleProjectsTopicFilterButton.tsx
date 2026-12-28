import useTranslation from "@/locales/useTranslation";
import type {ProjectDto} from "@/model/be/jinear-core";
import React, {useState} from "react";
import {LuTag} from "react-icons/lu";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./MultipleProjectsTopicFilterButton.module.css";
import MultipleProjectsTopicFilterPicker from "./MultipleProjectsTopicFilterPicker";
import {useMultipleProjectsTopicFilterSelection} from "./useMultipleProjectsTopicFilterSelection";

interface MultipleProjectsTopicFilterButtonProps {
    workspaceId: string;
    activeProjectsOfAccount: ProjectDto[];
}

const MultipleProjectsTopicFilterButton: React.FC<MultipleProjectsTopicFilterButtonProps> = ({workspaceId, activeProjectsOfAccount}) => {
    const {t} = useTranslation();
    const [pickerVisible, setPickerVisible] = useState(false);
    const {selectedTopicIds, selectedTopics} = useMultipleProjectsTopicFilterSelection(workspaceId);

    if (selectedTopicIds.length == 0) {
        return null;
    }

    return (
        <>
            <SelectedFilterButton queryStateKey="topicIds" popPicker={() => setPickerVisible(true)}>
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
            </SelectedFilterButton>
            {pickerVisible && (
                <MultipleProjectsTopicFilterPicker
                    workspaceId={workspaceId}
                    activeProjectsOfAccount={activeProjectsOfAccount}
                    requestClose={() => setPickerVisible(false)}
                />
            )}
        </>
    );
};

export default MultipleProjectsTopicFilterButton;
