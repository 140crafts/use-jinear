import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import styles from "./CollaboratorFilterButton.module.css";
import {LuUsers} from "react-icons/lu";

interface CollaboratorFilterButtonProps {
}

const CollaboratorFilterButton: React.FC<CollaboratorFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("collaboratorIds");

    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            {isEmpty ? (
                <div className={styles.singleItem}>
                    <LuUsers/>
                    {t("taskFilterCollaboratorFilterButtonEmpty")}
                </div>
            ) : (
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
            )}
        </Button>
    );
};

export default CollaboratorFilterButton;
