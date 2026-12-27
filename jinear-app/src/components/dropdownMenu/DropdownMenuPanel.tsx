import {DISMISS_ATTRIBUTE, SCOPE_ATTRIBUTE} from "@/keyboard/keymap";
import React, {useEffect, useLayoutEffect, useRef, useState} from "react";
import {createPortal} from "react-dom";
import styles from "./DropdownMenu.module.css";

export interface DropdownMenuAnchor {
    topOfMenuBelow: number;
    bottomOfMenuAbove: number;
    left?: number;
    right?: number;
}

interface DropdownMenuPanelProps {
    label: string;
    anchor: DropdownMenuAnchor;
    onClose: () => void;
    children: React.ReactNode;
}

const GAP_TO_TRIGGER = 6;
const GAP_TO_SCREEN_EDGE = 16;

export const anchorOfTrigger = (trigger: HTMLElement, align: "left" | "right" = "left"): DropdownMenuAnchor => {
    const {top, bottom, left, right} = trigger.getBoundingClientRect();
    return {
        topOfMenuBelow: bottom + GAP_TO_TRIGGER,
        bottomOfMenuAbove: top - GAP_TO_TRIGGER,
        ...(align == "left" ? {left} : {right: document.documentElement.clientWidth - right})
    };
};

const DropdownMenuPanel: React.FC<DropdownMenuPanelProps> = ({label, anchor, onClose, children}) => {
    const menuRef = useRef<HTMLDivElement>(null);
    const [opensAbove, setOpensAbove] = useState(false);
    const {topOfMenuBelow, bottomOfMenuAbove, left, right} = anchor;
    const heightBelow = window.innerHeight - topOfMenuBelow - GAP_TO_SCREEN_EDGE;
    const heightAbove = bottomOfMenuAbove - GAP_TO_SCREEN_EDGE;

    useLayoutEffect(() => {
        const menuHeight = menuRef.current?.scrollHeight ?? 0;
        setOpensAbove(menuHeight > heightBelow && heightAbove > heightBelow);
    }, [children, heightBelow, heightAbove]);

    useEffect(() => {
        window.addEventListener("resize", onClose);
        return () => window.removeEventListener("resize", onClose);
    }, [onClose]);

    const verticalPosition = opensAbove
        ? {bottom: window.innerHeight - bottomOfMenuAbove, maxHeight: heightAbove}
        : {top: topOfMenuBelow, maxHeight: heightBelow};
    const horizontalPosition = left == null ? {right} : {left: `min(${left}px, 100vw - var(--dropdown-menu-width) - 0.5rem)`};

    return createPortal(
        <div {...{[SCOPE_ATTRIBUTE]: true}} className={styles.container}>
            <div
                ref={menuRef}
                role="menu"
                aria-label={label}
                className={styles.menu}
                style={{...verticalPosition, ...horizontalPosition}}
                onClick={onClose}
            >
                {children}
            </div>
            <div {...{[DISMISS_ATTRIBUTE]: true}} className={styles.backdrop} onClick={onClose}/>
        </div>,
        document.body
    );
};

export default DropdownMenuPanel;
