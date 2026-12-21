import type {StringKeys} from "@/locales/useTranslation";
import useTranslation from "@/locales/useTranslation";
import type {MainMenuItem} from "@/slice/displayPreferenceSlice";
import React from "react";
import {LuCalendarDays, LuFolder, LuNotebook, LuSearch, LuSquareCheckBig} from "react-icons/lu";

const MAIN_MENU_ITEM_ICON_MAP = {
    calendar: LuCalendarDays,
    tasks: LuSquareCheckBig,
    notes: LuNotebook,
    files: LuFolder,
    search: LuSearch
};

const MAIN_MENU_ITEM_LABEL_MAP: Record<MainMenuItem, StringKeys> = {
    calendar: "mainFeaturesMenuLabelCalendar",
    tasks: "mainFeaturesMenuLabelTasks",
    notes: "mainFeaturesMenuLabelNotes",
    files: "mainFeaturesMenuLabelFiles",
    search: "mainFeaturesMenuLabelSearch"
};

interface MainMenuItemContentProps {
    mainMenuItem: MainMenuItem;
    iconClassName?: string;
}

const MainMenuItemContent: React.FC<MainMenuItemContentProps> = ({mainMenuItem, iconClassName}) => {
    const {t} = useTranslation();
    const Icon = MAIN_MENU_ITEM_ICON_MAP[mainMenuItem];

    return (
        <>
            <Icon className={iconClassName}/>
            {t(MAIN_MENU_ITEM_LABEL_MAP[mainMenuItem])}
        </>
    );
};

export default MainMenuItemContent;
