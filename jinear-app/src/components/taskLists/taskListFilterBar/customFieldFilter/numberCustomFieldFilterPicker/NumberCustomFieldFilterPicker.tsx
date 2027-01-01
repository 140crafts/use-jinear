import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Modal from "@/components/modal/modal/Modal";
import {
    convertNumberTextToNumberOrNull,
    useNumberTextRules
} from "@/components/taskCustomFieldValueEditor/taskCustomFieldNumberEditor/useNumberTextRules";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import React, {type ChangeEvent, type FormEvent, useState} from "react";
import {useCustomFieldFiltersOfFilterBar} from "../useCustomFieldFiltersOfFilterBar";
import styles from "./NumberCustomFieldFilterPicker.module.css";

interface NumberCustomFieldFilterPickerProps {
    taskCustomField: TaskCustomFieldDto;
    requestClose: () => void;
}

const toEditText = (numberOrNull?: number | null) => numberOrNull == null ? "" : `${numberOrNull}`;

const NumberCustomFieldFilterPicker: React.FC<NumberCustomFieldFilterPickerProps> = ({taskCustomField, requestClose}) => {
    const {t} = useTranslation();
    const {retrieveFilterOfField, setFilterOfField, removeFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {taskCustomFieldId, name} = taskCustomField;
    const selectedFilter = retrieveFilterOfField(taskCustomFieldId);
    const [fromText, setFromText] = useState(toEditText(selectedFilter?.numberFrom));
    const [toText, setToText] = useState(toEditText(selectedFilter?.numberTo));
    const [errorOrNull, setErrorOrNull] = useState<string | null>(null);
    const {isTypedTextAccepted, validateAndReturnErrorOrNull} = useNumberTextRules({
        allowedDecimalPlaces: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD
    });

    const changeIfAccepted = (setText: (text: string) => void) => (event: ChangeEvent<HTMLInputElement>) => {
        if (isTypedTextAccepted(event.target.value)) {
            setText(event.target.value);
            setErrorOrNull(null);
        }
    };

    const submit = (event: FormEvent) => {
        event.preventDefault();
        const invalidNumberError = validateAndReturnErrorOrNull(fromText) ?? validateAndReturnErrorOrNull(toText);
        if (invalidNumberError) {
            setErrorOrNull(invalidNumberError);
            return;
        }
        const numberFrom = convertNumberTextToNumberOrNull(fromText);
        const numberTo = convertNumberTextToNumberOrNull(toText);
        if (numberFrom != null && numberTo != null && numberFrom > numberTo) {
            setErrorOrNull(t("customFieldFilterNumberFromLargerThanTo"));
            return;
        }
        numberFrom == null && numberTo == null ?
            removeFilterOfField(taskCustomFieldId) :
            setFilterOfField({taskCustomFieldId, numberFrom, numberTo});
        requestClose();
    };

    return (
        <Modal visible={true} title={name} hasTitleCloseButton={true} requestClose={requestClose}>
            <form className={styles.form} onSubmit={submit}>
                <div className={styles.inputs}>
                    <label className={styles.inputWithLabel}>
                        {t("customFieldFilterNumberFrom")}
                        <input
                            type="text"
                            inputMode="decimal"
                            autoFocus={true}
                            className={styles.input}
                            value={fromText}
                            onChange={changeIfAccepted(setFromText)}
                        />
                    </label>
                    <label className={styles.inputWithLabel}>
                        {t("customFieldFilterNumberTo")}
                        <input
                            type="text"
                            inputMode="decimal"
                            className={styles.input}
                            value={toText}
                            onChange={changeIfAccepted(setToText)}
                        />
                    </label>
                </div>
                {errorOrNull && <span className={styles.error}>{errorOrNull}</span>}
                <div className={styles.actionBar}>
                    <Button type="button" heightVariant={ButtonHeight.short} onClick={requestClose}>
                        {t("genericPickerModalCancelButton")}
                    </Button>
                    <Button
                        type="submit"
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.contrast}
                        className={styles.selectButton}
                    >
                        {t("genericPickerModalSelectButton")}
                    </Button>
                </div>
            </form>
        </Modal>
    );
};

export default NumberCustomFieldFilterPicker;
