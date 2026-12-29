import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useHasMoreToScrollHorizontally} from "@/hooks/useHasMoreToScrollHorizontally";
import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterCriteriaRequest} from "@/model/be/jinear-core";
import cn from "classnames";
import React, {useRef} from "react";
import {LuChevronLeft, LuChevronRight, LuPencil} from "react-icons/lu";
import {useQuickFilterSelection} from "../useQuickFilterSelection";
import styles from "./QuickFilterButtons.module.css";

export interface QuickFilterButtonItem {
    id: string;
    name: string;
    criteria: TaskQuickFilterCriteriaRequest;
}

interface QuickFilterButtonsProps {
    items: QuickFilterButtonItem[];
    onEditClick?: () => void;
}

const SCROLLED_PART_OF_VISIBLE_WIDTH = 0.6;

const QuickFilterButtons: React.FC<QuickFilterButtonsProps> = ({items, onEditClick}) => {
    const {t} = useTranslation();
    const filterListRef = useRef<HTMLDivElement>(null);
    const {hasMoreOnLeft, hasMoreOnRight} = useHasMoreToScrollHorizontally(filterListRef);
    const {canBeSelected, isSelected, toggle} = useQuickFilterSelection();

    const scrollFilterList = (direction: 1 | -1) => {
        const visibleWidth = filterListRef.current?.clientWidth ?? 0;
        filterListRef.current?.scrollBy({left: direction * visibleWidth * SCROLLED_PART_OF_VISIBLE_WIDTH, behavior: "smooth"});
    };

    return (
        <div className={styles.container}>
            <div
                ref={filterListRef}
                className={cn(styles.filterList, hasMoreOnLeft && styles.fadedOnLeft, hasMoreOnRight && styles.fadedOnRight)}
            >
                {items.map(({id, name, criteria}) => (
                    <Button
                        key={id}
                        className={cn(styles.button, isSelected(criteria) && styles.selected)}
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.default}
                        disabled={!canBeSelected(criteria)}
                        onClick={() => toggle(criteria)}
                    >
                        {name}
                    </Button>
                ))}
                {onEditClick && (
                    <Button
                        className={styles.editButton}
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.default}
                        onClick={onEditClick}
                    >
                        <LuPencil className={"icon"}/>
                        {t("quickFilterBarEdit")}
                    </Button>
                )}
            </div>
            {hasMoreOnLeft && (
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.filled}
                    className={cn(styles.scrollButton, styles.scrollLeftButton)}
                    onClick={() => scrollFilterList(-1)}
                    aria-label={t("quickFilterBarScrollLeft")}
                >
                    <LuChevronLeft className={"icon"}/>
                </Button>
            )}
            {hasMoreOnRight && (
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.filled}
                    className={cn(styles.scrollButton, styles.scrollRightButton)}
                    onClick={() => scrollFilterList(1)}
                    aria-label={t("quickFilterBarScrollRight")}
                >
                    <LuChevronRight className={"icon"}/>
                </Button>
            )}
        </div>
    );
};

export default QuickFilterButtons;
