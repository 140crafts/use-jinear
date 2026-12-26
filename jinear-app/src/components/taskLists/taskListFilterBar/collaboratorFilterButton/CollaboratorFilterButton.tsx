import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./CollaboratorFilterButton.module.css";

interface CollaboratorFilterButtonProps {
}

const CollaboratorFilterButton: React.FC<CollaboratorFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("collaboratorIds");

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="collaboratorIds" popPicker={popPicker}>
            <b>
                {selectedAccountCount == 1 && selectedAccounts.length == 1 ? (
                    <div className={styles.singleItem}>
                        {t("taskFilterCollaboratorFilterButtonSingleSelection")}
                        <ProfilePhoto
                            boringAvatarKey={selectedAccounts[0].accountId || ""}
                            url={selectedAccounts[0].profilePicture?.url}
                            wrapperClassName={styles.profilePic}
                        />
                        {selectedAccounts[0].username}
                    </div>
                ) : (
                    t("taskFilterCollaboratorFilterButtonSelected")?.replace("${count}", `${selectedAccountCount}`)
                )}
            </b>
        </SelectedFilterButton>
    );
};

export default CollaboratorFilterButton;
