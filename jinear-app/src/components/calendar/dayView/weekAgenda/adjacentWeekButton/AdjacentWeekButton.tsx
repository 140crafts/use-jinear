import Button, {ButtonVariants} from "@/components/button";
import {queryStateDateToShortDateConverter, useSetQueryState} from "@/hooks/useQueryState";
import useTranslation from "@/locales/useTranslation";
import {format} from "date-fns";
import React from "react";
import styles from "./AdjacentWeekButton.module.scss";

interface AdjacentWeekButtonProps {
    label: string;
    icon: React.ReactNode;
    adjacentWeekFirstDay: Date;
    adjacentWeekLastDay: Date;
    dayToViewOnClick: Date;
}

const AdjacentWeekButton: React.FC<AdjacentWeekButtonProps> = ({
                                                                   label,
                                                                   icon,
                                                                   adjacentWeekFirstDay,
                                                                   adjacentWeekLastDay,
                                                                   dayToViewOnClick
                                                               }) => {
    const {dateFnsLocale} = useTranslation();
    const setQueryState = useSetQueryState();

    const formatDayAndMonth = (day: Date) => format(day, "d MMM", {locale: dateFnsLocale});

    const setViewingDateToDayToViewOnClick = () => {
        setQueryState("viewingDate", queryStateDateToShortDateConverter(dayToViewOnClick));
    };

    return (
        <Button onClick={setViewingDateToDayToViewOnClick} variant={ButtonVariants.filled} className={styles.button}>
            {icon}
            <span>{label}</span>
            <span className={styles.dateRange}>
                {formatDayAndMonth(adjacentWeekFirstDay)} - {formatDayAndMonth(adjacentWeekLastDay)}
            </span>
        </Button>
    );
};

export default AdjacentWeekButton;
