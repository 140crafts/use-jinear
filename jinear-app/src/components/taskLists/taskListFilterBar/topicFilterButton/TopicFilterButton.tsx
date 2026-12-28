import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useTopicFilterSelection} from "./useTopicFilterSelection";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./TopicFilterButton.module.css";
import {LuTag} from "react-icons/lu";

interface TopicFilterButtonProps {
}

const TopicFilterButton: React.FC<TopicFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedTopics, popPicker} = useTopicFilterSelection();

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="topicIds" popPicker={popPicker}>
            <b>
                {selectedTopics?.length == 1 ? (
                    <div className={styles.singleItem}>
                        <LuTag/>
                        {selectedTopics[0]?.name}
                    </div>
                ) : (
                    t("taskFilterTopicFilterButtonSelected")?.replace("${count}", `${selectedTopics?.length}`)
                )}
            </b>
        </SelectedFilterButton>
    );
};

export default TopicFilterButton;
