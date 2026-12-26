import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useSetQueryState} from "@/hooks/useQueryState";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoClose} from "react-icons/io5";
import styles from "./SelectedFilterButton.module.css";

interface SelectedFilterButtonProps {
    queryStateKey: string;
    popPicker: () => void;
    children: React.ReactNode;
}

const SelectedFilterButton: React.FC<SelectedFilterButtonProps> = ({queryStateKey, popPicker, children}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();

    const removeFilter = () => {
        setQueryState(queryStateKey, undefined);
    };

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

export default SelectedFilterButton;
