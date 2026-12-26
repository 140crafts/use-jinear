import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./OwnerFilterButton.module.css";

interface OwnerFilterButtonProps {
}

const OwnerFilterButton: React.FC<OwnerFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("ownerIds");

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="ownerIds" popPicker={popPicker}>
            <b>
                {selectedAccountCount == 1 && selectedAccounts.length == 1 ? (
                    <div className={styles.singleItem}>
                        {t("taskFilterOwnerFilterButtonSingleSelection")}
                        <ProfilePhoto
                            boringAvatarKey={selectedAccounts[0].accountId || ""}
                            url={selectedAccounts[0].profilePicture?.url}
                            wrapperClassName={styles.profilePic}
                        />
                        {selectedAccounts[0].username}
                    </div>
                ) : (
                    t("taskFilterOwnerFilterButtonSelected")?.replace("${count}", `${selectedAccountCount}`)
                )}
            </b>
        </SelectedFilterButton>
    );
};

export default OwnerFilterButton;
