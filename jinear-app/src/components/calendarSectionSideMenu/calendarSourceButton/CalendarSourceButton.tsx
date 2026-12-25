import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import {shortenStringIfMoreThanMaxLength} from "@/util/textUtil";
import cn from "classnames";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuEye, LuEyeOff} from "react-icons/lu";
import styles from "./CalendarSourceButton.module.css";

interface CalendarSourceButtonProps {
    projectId?: string;
    calendarId?: string;
    calendarSourceId?: string;
    label: string;
    icon?: React.ReactNode;
    type: "PROJECT" | "EXTERNAL-CAL";
}

const CalendarSourceButton: React.FC<CalendarSourceButtonProps> = ({
                                                                       projectId,
                                                                       calendarId,
                                                                       calendarSourceId,
                                                                       label,
                                                                       icon,
                                                                       type
                                                                   }) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const lookUpParam = type == "EXTERNAL-CAL" ? "hiddenCalendars" : "hiddenProjects";
    const lookUpValue = type == "EXTERNAL-CAL" ? calendarSourceId : projectId;
    const hiddenList = useQueryState<string[]>(lookUpParam, queryStateArrayParser) || [];
    const isHidden = hiddenList?.findIndex((val) => val == lookUpValue) != -1;

    const toggleHidden = () => {
        const nextList = isHidden ? hiddenList.filter((val) => val != lookUpValue) : [lookUpValue, ...hiddenList];
        setQueryState(lookUpParam, queryStateAnyToStringConverter(nextList));
    };

    return (
        <Button
            className={styles.container}
            variant={ButtonVariants.hoverFilled2}
            heightVariant={ButtonHeight.short}
            onClick={toggleHidden}
        >
            {icon}
      <span
          className={cn(styles.calendarSourceName, "single-line", type == "PROJECT" && "bold", isHidden && styles.hidden)}>
        {shortenStringIfMoreThanMaxLength({
            text: label,
            maxLength: 29,
        })}
      </span>
            {!isHidden ? (
                <div className={styles.icon} data-tooltip-right={t("calendarSourceButtonHide")}>
                    <LuEye size={11}/>
                </div>
            ) : (
                <LuEyeOff size={11}/>
            )}
        </Button>
    );
};

export default CalendarSourceButton;
