import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import type {ShortcutId} from "@/keyboard/keymap";
import React, {useCallback, useState} from "react";
import DropdownMenuPanel, {anchorOfTrigger, type DropdownMenuAnchor} from "./DropdownMenuPanel";

interface DropdownMenuProps {
    label: string;
    trigger: React.ReactNode;
    triggerClassName?: string;
    shortcut?: ShortcutId;
    align?: "left" | "right";
    children: React.ReactNode;
}

const DropdownMenu: React.FC<DropdownMenuProps> = ({
                                                       label,
                                                       trigger,
                                                       triggerClassName,
                                                       shortcut,
                                                       align = "left",
                                                       children
                                                   }) => {
    const [anchor, setAnchor] = useState<DropdownMenuAnchor | null>(null);
    const isOpen = anchor != null;

    const open = (event: React.MouseEvent<HTMLElement>) => {
        setAnchor(anchorOfTrigger(event.currentTarget, align));
    };

    const close = useCallback(() => setAnchor(null), []);

    return (
        <>
            <Button
                className={triggerClassName}
                variant={isOpen ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                heightVariant={ButtonHeight.short}
                shortcut={shortcut}
                onClick={open}
                aria-label={label}
                aria-haspopup="menu"
                aria-expanded={isOpen}
            >
                {trigger}
            </Button>
            {isOpen && <DropdownMenuPanel label={label} anchor={anchor} onClose={close}>{children}</DropdownMenuPanel>}
        </>
    );
};

export default DropdownMenu;
