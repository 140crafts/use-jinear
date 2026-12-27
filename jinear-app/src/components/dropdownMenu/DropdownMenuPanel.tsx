import {DISMISS_ATTRIBUTE, SCOPE_ATTRIBUTE} from "@/keyboard/keymap";
import cn from "classnames";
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
    isWide?: boolean;
    onClose: () => void;
    children: React.ReactNode;
}

const GAP_TO_TRIGGER = 6;
const GAP_TO_SCREEN_EDGE = 16;
const ITEM_THAT_CLOSES_THE_MENU_SELECTOR = "[role=menuitem]";

export const anchorOfTrigger = (trigger: HTMLElement, align: "left" | "right" = "left"): DropdownMenuAnchor => {
    const {top, bottom, left, right} = trigger.getBoundingClientRect();
    return {
        topOfMenuBelow: bottom + GAP_TO_TRIGGER,
        bottomOfMenuAbove: top - GAP_TO_TRIGGER,
        ...(align == "left" ? {left} : {right: document.documentElement.clientWidth - right})
    };
};

export const anchorOfContextMenu = (event: React.MouseEvent<HTMLElement>): DropdownMenuAnchor => {
    const {clientX, clientY, currentTarget} = event;
    const isOpenedFromKeyboard = clientX == 0 && clientY == 0;
    return isOpenedFromKeyboard
        ? anchorOfTrigger(currentTarget)
        : {topOfMenuBelow: clientY, bottomOfMenuAbove: clientY, left: clientX};
};

const DropdownMenuPanel: React.FC<DropdownMenuPanelProps> = ({label, anchor, isWide = false, onClose, children}) => {
    const menuRef = useRef<HTMLDivElement>(null);
    const [tallestMenuHeight, setTallestMenuHeight] = useState(0);
    const [windowHeight, setWindowHeight] = useState(window.innerHeight);
    const {topOfMenuBelow, left, right} = anchor;
    const bottomOfMenuAbove = Math.min(anchor.bottomOfMenuAbove, windowHeight - GAP_TO_SCREEN_EDGE);
    const heightBelow = windowHeight - topOfMenuBelow - GAP_TO_SCREEN_EDGE;
    const heightAbove = bottomOfMenuAbove - GAP_TO_SCREEN_EDGE;
    const opensAbove = tallestMenuHeight > heightBelow && heightAbove > heightBelow;
    const maxHeight = opensAbove ? heightAbove : heightBelow;

    useLayoutEffect(() => {
        const menuHeight = menuRef.current?.scrollHeight ?? 0;
        setTallestMenuHeight((tallestHeightSoFar) => Math.max(tallestHeightSoFar, menuHeight));
    }, [children]);

    useEffect(() => {
        const widthWhenOpened = window.innerWidth;
        // The on-screen keyboard of a phone changes only the height, and the search field of the menu opens it.
        const closeWhenWidthChanges = () => {
            if (window.innerWidth != widthWhenOpened) {
                onClose();
                return;
            }
            setWindowHeight(window.innerHeight);
        };
        window.addEventListener("resize", closeWhenWidthChanges);
        return () => window.removeEventListener("resize", closeWhenWidthChanges);
    }, [onClose]);

    const closeWhenItemIsSelected = (event: React.MouseEvent<HTMLElement>) => {
        if ((event.target as HTMLElement).closest(ITEM_THAT_CLOSES_THE_MENU_SELECTOR)) {
            onClose();
        }
    };

    const closeInsteadOfBrowserMenu = (event: React.MouseEvent) => {
        event.preventDefault();
        onClose();
    };

    const position = {
        ...(opensAbove ? {bottom: windowHeight - bottomOfMenuAbove} : {top: topOfMenuBelow}),
        ...(left == null ? {right} : {left: `max(0.5rem, min(${left}px, 100vw - var(--dropdown-menu-width) - 0.5rem))`})
    };

    return createPortal(
        <div {...{[SCOPE_ATTRIBUTE]: true}} className={cn(styles.container, isWide && styles.wide)}>
            <div
                ref={menuRef}
                role="menu"
                aria-label={label}
                className={styles.menu}
                style={{...position, maxHeight, minHeight: Math.min(tallestMenuHeight, maxHeight)}}
                onClick={closeWhenItemIsSelected}
            >
                {children}
            </div>
            <div {...{[DISMISS_ATTRIBUTE]: true}} className={styles.backdrop} onClick={onClose} onContextMenu={closeInsteadOfBrowserMenu}/>
        </div>,
        document.body
    );
};

export default DropdownMenuPanel;
