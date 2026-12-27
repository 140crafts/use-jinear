import {SHORTCUT_ATTRIBUTE, type ShortcutId} from "@/keyboard/keymap";
import React from "react";
import {Link} from "react-router-dom";
import styles from "./DropdownMenu.module.css";

interface DropdownMenuItemProps {
    icon: React.ReactNode;
    label: string;
    title?: string;
    endIcon?: React.ReactNode;
    href?: string;
    isCurrent?: boolean;
    shortcut?: ShortcutId;
    onSelect?: () => void;
}

const DropdownMenuItem: React.FC<DropdownMenuItemProps> = ({
                                                               icon,
                                                               label,
                                                               title,
                                                               endIcon,
                                                               href,
                                                               isCurrent,
                                                               shortcut,
                                                               onSelect
                                                           }) => {
    const itemProps = {
        role: "menuitem",
        className: styles.item,
        title,
        "aria-current": isCurrent,
        onClick: onSelect,
        ...(shortcut && {[SHORTCUT_ATTRIBUTE]: shortcut})
    };
    const content = (
        <>
            <span className={styles.icon}>{icon}</span>
            <span className={styles.label}>{label}</span>
            {endIcon && <span className={styles.icon}>{endIcon}</span>}
        </>
    );

    return href
        ? <Link to={href} {...itemProps}>{content}</Link>
        : <button type="button" {...itemProps}>{content}</button>;
};

export default DropdownMenuItem;
