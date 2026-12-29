import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import MiniMonthCalendar from "@/components/miniMonthCalendar/MiniMonthCalendar";
import Modal from "@/components/modal/modal/Modal";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import {format, parseISO} from "date-fns";
import React, {useState} from "react";
import {useCustomFieldFiltersOfFilterBar} from "../useCustomFieldFiltersOfFilterBar";
import styles from "./DateCustomFieldFilterPicker.module.css";

interface DateCustomFieldFilterPickerProps {
    taskCustomField: TaskCustomFieldDto;
    requestClose: () => void;
}

type EndOfDateRange = "from" | "to";

const LOCAL_DATE_FORMAT = "yyyy-MM-dd";

const toDate = (localDate?: string | null) => localDate ? parseISO(localDate) : undefined;

const toLocalDate = (date?: Date) => date ? format(date, LOCAL_DATE_FORMAT) : undefined;

const DateCustomFieldFilterPicker: React.FC<DateCustomFieldFilterPickerProps> = ({taskCustomField, requestClose}) => {
    const {t} = useTranslation();
    const {retrieveFilterOfField, setFilterOfField, removeFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {taskCustomFieldId, name} = taskCustomField;
    const selectedFilter = retrieveFilterOfField(taskCustomFieldId);
    const [from, setFrom] = useState(toDate(selectedFilter?.dateFrom));
    const [to, setTo] = useState(toDate(selectedFilter?.dateTo));
    const [pickedEnd, setPickedEnd] = useState<EndOfDateRange>("from");
    const isPickingFrom = pickedEnd == "from";
    const dateOfPickedEnd = isPickingFrom ? from : to;

    const pickDate = (date?: Date) => {
        if (isPickingFrom) {
            setFrom(date);
            setPickedEnd("to");
            return;
        }
        setTo(date);
    };

    const unpickDate = () => isPickingFrom ? setFrom(undefined) : setTo(undefined);

    const submit = () => {
        from == null && to == null ?
            removeFilterOfField(taskCustomFieldId) :
            setFilterOfField({taskCustomFieldId, dateFrom: toLocalDate(from), dateTo: toLocalDate(to)});
        requestClose();
    };

    const renderEndButton = (end: EndOfDateRange, label: string, date?: Date) => (
        <Button
            heightVariant={ButtonHeight.short}
            variant={pickedEnd == end ? ButtonVariants.filled2 : ButtonVariants.filled}
            className={styles.endButton}
            aria-pressed={pickedEnd == end}
            onClick={() => setPickedEnd(end)}
        >
            {label}
            {date && <b>{format(date, t("dateFormat"))}</b>}
        </Button>
    );

    return (
        <Modal visible={true} title={name} bodyClass={styles.container} hasTitleCloseButton={true} requestClose={requestClose}>
            <div className={styles.ends}>
                {renderEndButton("from", t("customFieldFilterDateFrom"), from)}
                {renderEndButton("to", t("customFieldFilterDateTo"), to)}
            </div>
            <MiniMonthCalendar
                key={pickedEnd}
                withShortcuts
                value={dateOfPickedEnd ?? from ?? to}
                setValue={pickDate}
                dateSpanStart={from}
                dateSpanEnd={to}
                disabledBefore={isPickingFrom ? undefined : from}
                disabledAfter={isPickingFrom ? to : undefined}
            />
            <div className={styles.actionBar}>
                {dateOfPickedEnd && (
                    <Button heightVariant={ButtonHeight.short} className={styles.unpickButton} onClick={unpickDate}>
                        {t("datePickerModalUnpickButtonLabel")}
                    </Button>
                )}
                <Button heightVariant={ButtonHeight.short} onClick={requestClose}>
                    {t("genericPickerModalCancelButton")}
                </Button>
                <Button
                    heightVariant={ButtonHeight.short}
                    variant={ButtonVariants.contrast}
                    className={styles.selectButton}
                    onClick={submit}
                    shortcut="pickerConfirm"
                >
                    {t("genericPickerModalSelectButton")}
                </Button>
            </div>
        </Modal>
    );
};

export default DateCustomFieldFilterPicker;
