import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {DISMISS_ATTRIBUTE, SCOPE_ATTRIBUTE, type ShortcutId} from "@/keyboard/keymap";
import React, {useEffect, useState} from "react";
import {createPortal} from "react-dom";
import styles from "./DropdownMenu.module.css";

interface DropdownMenuProps {
    label: string;
    trigger: React.ReactNode;
    triggerClassName?: string;
    shortcut?: ShortcutId;
    align?: "left" | "right";
    children: React.ReactNode;
}

interface MenuPosition {
    top: number;
    left?: number;
    right?: number;
}

const GAP_BELOW_TRIGGER = 6;

const DropdownMenu: React.FC<DropdownMenuProps> = ({
                                                       label,
                                                       trigger,
                                                       triggerClassName,
                                                       shortcut,
                                                       align = "left",
                                                       children
                                                   }) => {
    const [position, setPosition] = useState<MenuPosition | null>(null);
    const isOpen = position != null;

    const open = (event: React.MouseEvent<HTMLElement>) => {
        const {bottom, left, right} = event.currentTarget.getBoundingClientRect();
        const top = bottom + GAP_BELOW_TRIGGER;
        setPosition(align == "left" ? {top, left} : {top, right: document.documentElement.clientWidth - right});
    };

    const close = () => setPosition(null);

    useEffect(() => {
        if (!isOpen) {
            return;
        }
        window.addEventListener("resize", close);
        return () => window.removeEventListener("resize", close);
    }, [isOpen]);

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
            {isOpen && createPortal(
                <div {...{[SCOPE_ATTRIBUTE]: true}} className={styles.container}>
                    <div
                        role="menu"
                        aria-label={label}
                        className={styles.menu}
                        style={{...position, maxHeight: `calc(100dvh - ${position.top}px - 1rem)`}}
                        onClick={close}
                    >
                        {children}
                    </div>
                    <div {...{[DISMISS_ATTRIBUTE]: true}} className={styles.backdrop} onClick={close}/>
                </div>,
                document.body
            )}
        </>
    );
};

export default DropdownMenu;
