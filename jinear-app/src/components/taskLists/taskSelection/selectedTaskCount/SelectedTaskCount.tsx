import Button, {ButtonHeight} from "@/components/button";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuX} from "react-icons/lu";
import {useTaskSelection} from "../TaskSelectionContext";
import styles from "./SelectedTaskCount.module.scss";

const SelectedTaskCount: React.FC = () => {
    const {t} = useTranslation();
    const taskSelection = useTaskSelection();

    if (!taskSelection || taskSelection.selectedTasks.length == 0) {
        return null;
    }

    return (
        <div className={styles.container}>
            <span aria-live="polite">
                {t("taskSelectionSelectedCount").replace("${count}", `${taskSelection.selectedTasks.length}`)}
            </span>
            <Button
                heightVariant={ButtonHeight.short}
                onClick={taskSelection.clearSelection}
                aria-label={t("taskSelectionClear")}
                data-tooltip={t("taskSelectionClear")}
            >
                <LuX size={14}/>
            </Button>
        </div>
    );
};

export default SelectedTaskCount;
