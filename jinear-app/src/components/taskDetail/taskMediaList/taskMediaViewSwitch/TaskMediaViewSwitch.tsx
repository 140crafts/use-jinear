import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {
    changeTaskAttachmentView,
    selectTaskAttachmentView,
    type TaskAttachmentView
} from "@/slice/displayPreferenceSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React from "react";
import type {IconType} from "react-icons";
import {LuLayoutGrid, LuList} from "react-icons/lu";
import styles from "./TaskMediaViewSwitch.module.css";

const VIEWS: { view: TaskAttachmentView, label: StringKeys, Icon: IconType }[] = [
    {view: "list", label: "taskDetailMediaListView", Icon: LuList},
    {view: "icons", label: "taskDetailMediaIconView", Icon: LuLayoutGrid}
];

const TaskMediaViewSwitch: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const currentView = useTypedSelector(selectTaskAttachmentView);

    return (
        <div className={styles.container}>
            {VIEWS.map(({view, label, Icon}) => (
                <Button
                    key={view}
                    className={styles.viewButton}
                    variant={view == currentView ? ButtonVariants.filled2 : ButtonVariants.hoverFilled}
                    heightVariant={ButtonHeight.short}
                    onClick={() => dispatch(changeTaskAttachmentView(view))}
                    title={t(label)}
                    aria-label={t(label)}
                    aria-pressed={view == currentView}
                >
                    <Icon size={14}/>
                </Button>
            ))}
        </div>
    );
};

export default TaskMediaViewSwitch;
