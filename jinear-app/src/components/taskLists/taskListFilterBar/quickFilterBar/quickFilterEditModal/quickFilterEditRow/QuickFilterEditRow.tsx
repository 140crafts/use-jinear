import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {useUpdateQuickFilterIsHiddenMutation} from "@/store/api/taskQuickFilterApi";
import cn from "classnames";
import React from "react";
import {IoEllipsisVertical, IoReorderThreeOutline} from "react-icons/io5";
import {LuEye, LuEyeOff, LuListFilter, LuPencil, LuTrash2} from "react-icons/lu";
import {useSelectedTaskListFilters} from "../../../useSelectedTaskListFilters";
import {useNameOfQuickFilter} from "../../useNameOfQuickFilter";
import styles from "./QuickFilterEditRow.module.css";

interface QuickFilterEditRowProps {
    quickFilter: TaskQuickFilterDto;
    onRename: () => void;
    onReplaceCriteria: () => void;
    onRemove: () => void;
}

const QuickFilterEditRow: React.FC<QuickFilterEditRowProps> = ({quickFilter, onRename, onReplaceCriteria, onRemove}) => {
    const {t} = useTranslation();
    const [updateQuickFilterIsHidden] = useUpdateQuickFilterIsHiddenMutation();
    const {isAnyFilterSelected} = useSelectedTaskListFilters();
    const {projectId, taskQuickFilterId, quickFilterType, isHidden} = quickFilter;
    const name = useNameOfQuickFilter()(quickFilter);
    const visibilityActionLabel = t(isHidden ? "quickFilterEditShow" : "quickFilterEditHide");

    return (
        <div className={cn(styles.container, isHidden && styles.hidden)}>
            <span className={styles.dragHandle}><IoReorderThreeOutline size={18}/></span>
            <span className={cn(styles.name, "single-line")} title={name}>{name}</span>
            {quickFilterType == "USER_DEFINED" && (
                <DropdownMenu
                    label={t("quickFilterEditMenu").replace("${name}", () => name)}
                    trigger={<IoEllipsisVertical size={12}/>}
                    triggerClassName={styles.shownWithRowHover}
                    align="right"
                >
                    <DropdownMenuItem icon={<LuPencil/>} label={t("quickFilterRename")} onSelect={onRename}/>
                    <DropdownMenuItem
                        icon={<LuListFilter/>}
                        label={t("quickFilterReplaceCriteria")}
                        disabled={!isAnyFilterSelected}
                        onSelect={onReplaceCriteria}
                    />
                    <DropdownMenuItem icon={<LuTrash2/>} label={t("quickFilterRemove")} onSelect={onRemove}/>
                </DropdownMenu>
            )}
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.hoverFilled2}
                className={cn(styles.visibilityButton, styles.shownWithRowHover)}
                aria-label={`${visibilityActionLabel}: ${name}`}
                onClick={() => updateQuickFilterIsHidden({projectId, taskQuickFilterId, isHidden: !isHidden})}
            >
                {isHidden ? <LuEye className={"icon"}/> : <LuEyeOff className={"icon"}/>}
                {visibilityActionLabel}
            </Button>
        </div>
    );
};

export default QuickFilterEditRow;
