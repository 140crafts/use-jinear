import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoClose} from "react-icons/io5";
import styles from "./RemovableFilterButton.module.css";

interface RemovableFilterButtonProps {
    popPicker: () => void;
    removeFilter: () => void;
    children: React.ReactNode;
}

const RemovableFilterButton: React.FC<RemovableFilterButtonProps> = ({popPicker, removeFilter, children}) => {
    const {t} = useTranslation();

    return (
        <div className={styles.container}>
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.filled}
                className={styles.pickerButton}
                onClick={popPicker}
            >
                {children}
            </Button>
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.filled}
                className={styles.removeButton}
                onClick={removeFilter}
                aria-label={t("taskListFilterRemove")}
            >
                <IoClose/>
            </Button>
        </div>
    );
};

export default RemovableFilterButton;
