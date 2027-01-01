import Button, {ButtonVariants} from "@/components/button";
import {anchorOfTrigger, type DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import type {ProjectDto} from "@/model/be/jinear-core";
import React, {useCallback, useState} from "react";
import ProjectPickerMenu from "./ProjectPickerMenu";

interface ProjectPickerButtonProps {
    workspaceId: string;
    currentProjectId?: string;
    align?: "left" | "right";
    disabled?: boolean;
    className?: string;
    heightVariant?: string;
    onPick: (project: ProjectDto) => void;
    children: React.ReactNode;
}

const ProjectPickerButton: React.FC<ProjectPickerButtonProps> = ({
                                                                     workspaceId,
                                                                     currentProjectId,
                                                                     align = "left",
                                                                     disabled,
                                                                     className,
                                                                     heightVariant,
                                                                     onPick,
                                                                     children
                                                                 }) => {
    const [anchor, setAnchor] = useState<DropdownMenuAnchor | null>(null);

    const open = (event: React.MouseEvent<HTMLElement>) => {
        setAnchor(anchorOfTrigger(event.currentTarget, align));
    };

    const close = useCallback(() => setAnchor(null), []);

    return (
        <>
            <Button
                disabled={disabled}
                className={className}
                variant={ButtonVariants.filled}
                heightVariant={heightVariant}
                onClick={open}
                aria-haspopup="menu"
                aria-expanded={anchor != null}
            >
                {children}
            </Button>
            {anchor && (
                <ProjectPickerMenu
                    workspaceId={workspaceId}
                    currentProjectId={currentProjectId}
                    anchor={anchor}
                    onPick={onPick}
                    onClose={close}
                />
            )}
        </>
    );
};

export default ProjectPickerButton;
