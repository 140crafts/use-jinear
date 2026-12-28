import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./AssigneeFilterButton.module.css";

interface AssigneeFilterButtonProps {
}

const AssigneeFilterButton: React.FC<AssigneeFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("assigneeIds");

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="assigneeIds" popPicker={popPicker}>
            <b>
                {selectedAccountCount == 1 && selectedAccounts.length == 1 ? (
                    <div className={styles.singleItem}>
                        {t("taskFilterAssigneeFilterButtonSingleSelection")}
                        <ProfilePhoto
                            boringAvatarKey={selectedAccounts[0].accountId || ""}
                            url={selectedAccounts[0].profilePicture?.url}
                            wrapperClassName={styles.profilePic}
                        />
                        {selectedAccounts[0].username}
                    </div>
                ) : (
                    t("taskFilterAssigneeFilterButtonSelected")?.replace("${count}", `${selectedAccountCount}`)
                )}
            </b>
        </SelectedFilterButton>
    );
};

export default AssigneeFilterButton;
