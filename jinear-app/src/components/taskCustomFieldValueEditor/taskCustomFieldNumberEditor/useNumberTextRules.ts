import useTranslation from "@/locales/useTranslation";
import {MAX_DIGITS_OF_NUMBER_VALUE} from "@/util/taskCustomFieldTypeRules";

const NUMBER_WITH_POINT_AS_DECIMAL_SEPARATOR = /^-?\d+(\.\d+)?$/;

interface NumberTextRulesArguments {
    allowedDecimalPlaces: number;
    initialText?: string;
    isRequired?: boolean;
}

const replaceCommaWithPointAndTrim = (numberText: string) => numberText.trim().replace(",", ".");

export const convertNumberTextToNumberOrNull = (numberText: string) => {
    const numberTextWithPoint = replaceCommaWithPointAndTrim(numberText);
    return numberTextWithPoint.length == 0 ? null : Number(numberTextWithPoint);
};

const countDecimalPlaces = (numberTextWithPoint: string) => numberTextWithPoint.split(".")[1]?.length ?? 0;

const countDigitsWithoutLeadingZerosAndTrailingDecimalZeros = (numberTextWithPoint: string) => {
    const [integerPart, decimalPart = ""] = numberTextWithPoint.replace("-", "").split(".");
    return integerPart.replace(/^0+/, "").length + decimalPart.replace(/0+$/, "").length;
};

const patternOfTextThatCanBecomeANumberWhileTyping = (allowedDecimalPlaces: number) =>
    allowedDecimalPlaces == 0 ? /^-?\d*$/ : new RegExp(`^-?\\d*([.,]\\d{0,${allowedDecimalPlaces}})?$`);

export const useNumberTextRules = ({allowedDecimalPlaces, initialText = "", isRequired = false}: NumberTextRulesArguments) => {
    const {t} = useTranslation();
    const decimalPlacesAcceptedWhileTyping = Math.max(allowedDecimalPlaces, countDecimalPlaces(initialText));
    const textThatCanBecomeANumberWhileTyping = patternOfTextThatCanBecomeANumberWhileTyping(decimalPlacesAcceptedWhileTyping);

    const isTypedTextAccepted = (typedText: string) => textThatCanBecomeANumberWhileTyping.test(typedText);

    const validateAndReturnErrorOrNull = (numberText: string) => {
        const numberTextWithPoint = replaceCommaWithPointAndTrim(numberText);
        if (numberTextWithPoint.length == 0) {
            return isRequired ? t("taskCustomFieldValueRequiredCannotBeEmpty") : null;
        }
        if (!NUMBER_WITH_POINT_AS_DECIMAL_SEPARATOR.test(numberTextWithPoint)) {
            return t("taskCustomFieldValueNotANumber");
        }
        if (countDecimalPlaces(numberTextWithPoint) > allowedDecimalPlaces) {
            return allowedDecimalPlaces == 0
                ? t("taskCustomFieldValueWholeNumberOnly")
                : t("taskCustomFieldValueTooManyDecimalPlaces").replace("${count}", `${allowedDecimalPlaces}`);
        }
        if (countDigitsWithoutLeadingZerosAndTrailingDecimalZeros(numberTextWithPoint) > MAX_DIGITS_OF_NUMBER_VALUE) {
            return t("taskCustomFieldValueTooManyDigits").replace("${count}", `${MAX_DIGITS_OF_NUMBER_VALUE}`);
        }
        return null;
    };

    return {isTypedTextAccepted, validateAndReturnErrorOrNull};
};
