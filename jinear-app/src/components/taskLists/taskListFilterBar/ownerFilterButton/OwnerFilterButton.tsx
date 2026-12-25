import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import styles from "./OwnerFilterButton.module.css";
import {LuUser} from "react-icons/lu";

interface OwnerFilterButtonProps {
}

const OwnerFilterButton: React.FC<OwnerFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("ownerIds");

    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            {isEmpty ? (
                <div className={styles.singleItem}>
                    <LuUser/>
                    {t("taskFilterOwnerFilterButtonEmpty")}
                </div>
            ) : (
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
            )}
        </Button>
    );
};

export default OwnerFilterButton;
