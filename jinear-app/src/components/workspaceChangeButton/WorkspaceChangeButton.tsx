import type {WorkspaceDto} from "@/model/be/jinear-core";
import {popWorkspaceSwitchModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import cn from "classnames";
import React from "react";
import {LuChevronDown} from "react-icons/lu";
import Button, {ButtonHeight, ButtonVariants} from "../button";
import styles from "./WorkspaceChangeButton.module.scss";

interface WorkspaceChangeButtonProps {
    currentWorkspace: WorkspaceDto;
    className?: string;
}

const WorkspaceChangeButton: React.FC<WorkspaceChangeButtonProps> = ({currentWorkspace, className}) => {
    const dispatch = useAppDispatch();

    const popWorkspacePicker = () => {
        dispatch(popWorkspaceSwitchModal());
    };
    return (
        <Button
            className={cn(styles.button, className)}
            variant={ButtonVariants.outline}
            heightVariant={ButtonHeight.short}
            onClick={popWorkspacePicker}
            shortcut="switchWorkspace"
        >
            <div className={cn(styles.label, "single-line")}>{currentWorkspace.title}</div>
            <div className={styles.iconContainer}>
                <LuChevronDown size={14} className={"icon"}/>
            </div>
        </Button>
    );
};

export default WorkspaceChangeButton;
