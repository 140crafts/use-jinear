import type {TaskCustomFieldWithValuesDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import {format, parseISO} from "date-fns";

export const useDescribeTaskCustomFieldValues = () => {
    const {t, language} = useTranslation();

    return ({taskCustomField, values}: TaskCustomFieldWithValuesDto): string => {
        const firstValue = values[0];
        switch (taskCustomField.fieldType) {
            case "NUMBER":
                return firstValue?.numberValue?.toLocaleString(language, {maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD}) ?? "";
            case "DATE":
                return firstValue?.dateValue ? format(parseISO(firstValue.dateValue), t("dateFormat")) : "";
            case "CHECKBOX":
                return firstValue?.booleanValue ? t("taskCustomFieldValueChecked") : t("taskCustomFieldValueUnchecked");
            case "SELECT":
                return values.map((value) => value.option?.label).filter((label) => label != null).join(", ");
            case "MEMBER":
                return values.map((value) => value.account?.username).filter((username) => username != null).join(", ");
            default:
                return firstValue?.textValue ?? "";
        }
    };
};
