import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TimePicker from "@/components/timePicker/TimePicker";
import {
    queryStateAnyToStringConverter,
    queryStateBooleanParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import {format, getHours, getMinutes, setHours, setMinutes} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoAdd, IoClose, IoPlaySkipBackOutline, IoTimeOutline} from "react-icons/io5";
import {useTimespanDateFilter} from "../dateFilter/useTimespanDateFilter";
import styles from "./ToDatePickerButton.module.css";

interface ToDatePickerButtonProps {
}

const ToDatePickerButton: React.FC<ToDatePickerButtonProps> = ({}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const {selectedDate: toDate, setSelectedDate: setToDate, popPicker} = useTimespanDateFilter("timespanEnd");
    const hasPreciseToDate = useQueryState<boolean>("hasPreciseToDate", queryStateBooleanParser);

    const setHasPreciseToDate = (hasPreciseToDate?: boolean) => {
        setQueryState("hasPreciseToDate", queryStateAnyToStringConverter(hasPreciseToDate));
    };

    const onHourChange = (val: string) => {
        if (toDate) {
            const result = setHours(toDate, parseInt(val));
            setToDate?.(result);
        }
    };

    const onMinuteChange = (val: string) => {
        if (toDate) {
            const result = setMinutes(toDate, parseInt(val));
            setToDate?.(result);
        }
    };

    const onUnpickClick = () => {
        if (hasPreciseToDate) {
            setHasPreciseToDate?.(false);
            return;
        }
        setToDate?.(undefined);
    };

    const toggleHasPreciseDate = () => {
        const next = !hasPreciseToDate;
        setHasPreciseToDate?.(next);
    };

    if (!toDate) {
        return null;
    }

    return (
        <div className={styles.container}>
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.filled}
                className={styles.selectedButton}
                onClick={popPicker}
            >
                <div className={styles.labelButton}>
                    <IoPlaySkipBackOutline/>
                    <b>{t("taskFilterToDateFilterButtonEmpty")}: {format(toDate, t("dateFormat"))}</b>
                </div>
            </Button>
            {hasPreciseToDate ? (
                <TimePicker
                    id={`task-filter-to-date-time`}
                    minuteResolution={15}
                    onHourChange={onHourChange}
                    onMinuteChange={onMinuteChange}
                    defaultHours={`${getHours(toDate)}`.padStart(2, "0")}
                    defaultMinutes={`${getMinutes(toDate)}`.padStart(2, "0")}
                    hourSelectClassName={styles.hourSelectClassName}
                    minuteSelectClassName={styles.minuteSelectClassName}
                    containerClassName={styles.timePickerContainerClassName}
                />
            ) : (
                <Button variant={ButtonVariants.filled} className={styles.timePickerToggleButton} onClick={toggleHasPreciseDate}>
                    <IoAdd size={11}/>
                    <IoTimeOutline size={14}/>
                </Button>
            )}
            <Button
                heightVariant={ButtonHeight.short}
                variant={ButtonVariants.filled}
                className={styles.deselectButton}
                onClick={onUnpickClick}
                aria-label={t("taskListFilterRemove")}
            >
                <IoClose/>
            </Button>
        </div>
    );
};

export default ToDatePickerButton;
