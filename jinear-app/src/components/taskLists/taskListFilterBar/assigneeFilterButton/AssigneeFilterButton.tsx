import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import ProfilePhoto from "@/components/profilePhoto";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useMemberFilterSelection} from "../memberFilter/useMemberFilterSelection";
import styles from "./AssigneeFilterButton.module.css";
import {LuUser} from "react-icons/lu";

interface AssigneeFilterButtonProps {
}

const AssigneeFilterButton: React.FC<AssigneeFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedAccounts, selectedAccountCount, popPicker} = useMemberFilterSelection("assigneeIds");

    return (
        <Button
            heightVariant={ButtonHeight.short}
            variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
            onClick={popPicker}
        >
            {isEmpty ? (
                <div className={styles.singleItem}>
                    <LuUser/>
                    {t("taskFilterAssigneeFilterButtonEmpty")}
                </div>
            ) : (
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
            )}
        </Button>
    );
};

export default AssigneeFilterButton;
