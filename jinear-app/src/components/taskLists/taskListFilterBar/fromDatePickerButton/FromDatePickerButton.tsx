import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TimePicker from "@/components/timePicker/TimePicker";
import {
    queryStateAnyToStringConverter,
    queryStateBooleanParser,
    useQueryState,
    useSetQueryState,
} from "@/hooks/useQueryState";
import {format, getHours, getMinutes, setHours, setMinutes} from "date-fns";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoAdd, IoClose, IoPlaySkipForwardOutline, IoTimeOutline} from "react-icons/io5";
import {useTimespanDateFilter} from "../dateFilter/useTimespanDateFilter";
import styles from "./FromDatePickerButton.module.css";

interface FromDatePickerButtonProps {
}

const FromDatePickerButton: React.FC<FromDatePickerButtonProps> = ({}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const {selectedDate: currentTimespanStart, setSelectedDate: setFromDate, popPicker} = useTimespanDateFilter("timespanStart");
    const currentHasPreciseFromDate = useQueryState<boolean>("hasPreciseFromDate", queryStateBooleanParser);

    const setHasPreciseFromDate = (hasPreciseFromDate?: boolean) => {
        setQueryState("hasPreciseFromDate", queryStateAnyToStringConverter(hasPreciseFromDate));
    };

    const onHourChange = (val: string) => {
        if (currentTimespanStart) {
            const result = setHours(currentTimespanStart, parseInt(val));
            setFromDate(result);
        }
    };

    const onMinuteChange = (val: string) => {
        if (currentTimespanStart) {
            const result = setMinutes(currentTimespanStart, parseInt(val));
            setFromDate(result);
        }
    };

    const onUnpickClick = () => {
        if (currentHasPreciseFromDate) {
            setHasPreciseFromDate?.(false);
            return;
        }
        setFromDate(undefined);
    };

    const toggleHasPreciseDate = () => {
        const next = !currentHasPreciseFromDate;
        setHasPreciseFromDate?.(next);
    };

    if (!currentTimespanStart) {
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
                    <IoPlaySkipForwardOutline/>
                    <b>{t("taskFilterFromDateFilterButtonEmpty")}: {format(currentTimespanStart, t("dateFormat"))}</b>
                </div>
            </Button>
            {currentHasPreciseFromDate ? (
                <TimePicker
                    id={`task-filter-from-date-time`}
                    minuteResolution={15}
                    onHourChange={onHourChange}
                    onMinuteChange={onMinuteChange}
                    defaultHours={`${getHours(currentTimespanStart)}`.padStart(2, "0")}
                    defaultMinutes={`${getMinutes(currentTimespanStart)}`.padStart(2, "0")}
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

export default FromDatePickerButton;
