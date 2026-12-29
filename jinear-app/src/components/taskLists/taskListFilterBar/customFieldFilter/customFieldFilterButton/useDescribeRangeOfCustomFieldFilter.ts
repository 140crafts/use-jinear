import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldFilterRequest} from "@/model/be/jinear-core";
import {MAX_DECIMAL_PLACES_OF_NUMBER_FIELD} from "@/util/taskCustomFieldTypeRules";
import {format, parseISO} from "date-fns";

export const useDescribeRangeOfCustomFieldFilter = () => {
    const {t, language} = useTranslation();

    const formatNumber = (number: number) => number.toLocaleString(language, {maximumFractionDigits: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD});

    const formatDate = (localDate: string) => format(parseISO(localDate), t("dateFormat"));

    const describeNumberRange = ({numberFrom, numberTo}: TaskCustomFieldFilterRequest) => {
        if (numberFrom != null && numberTo != null) {
            return numberFrom == numberTo ? formatNumber(numberFrom) : `${formatNumber(numberFrom)} - ${formatNumber(numberTo)}`;
        }
        return numberFrom != null ?
            t("customFieldFilterNumberOrMore").replace("${number}", formatNumber(numberFrom)) :
            t("customFieldFilterNumberOrLess").replace("${number}", formatNumber(numberTo ?? 0));
    };

    const describeDateRange = ({dateFrom, dateTo}: TaskCustomFieldFilterRequest) => {
        if (dateFrom && dateTo) {
            return dateFrom == dateTo ? formatDate(dateFrom) : `${formatDate(dateFrom)} - ${formatDate(dateTo)}`;
        }
        return dateFrom ?
            t("customFieldFilterDateOrLater").replace("${date}", formatDate(dateFrom)) :
            t("customFieldFilterDateOrEarlier").replace("${date}", dateTo ? formatDate(dateTo) : "");
    };

    return {describeNumberRange, describeDateRange};
};
