import type {StringKeys} from "@/locales/useTranslation";
import type {ThemeTextSize} from "@/theme/themeTypes";

export const DEFAULT_TEXT_SIZE_ID = "default";

export const THEME_TEXT_SIZES: ThemeTextSize[] = [
    {id: "largest", rootFontSizePercentage: 130},
    {id: "larger", rootFontSizePercentage: 120},
    {id: "large", rootFontSizePercentage: 110},
    {id: DEFAULT_TEXT_SIZE_ID, rootFontSizePercentage: 100},
    {id: "small", rootFontSizePercentage: 90},
];

export const TEXT_SIZE_LABEL_KEYS: Record<string, StringKeys> = {
    [THEME_TEXT_SIZES[0].id]: "themePickerTextSizeLargerText",
    [DEFAULT_TEXT_SIZE_ID]: "themePickerTextSizeDefault",
    [THEME_TEXT_SIZES[THEME_TEXT_SIZES.length - 1].id]: "themePickerTextSizeMoreSpace",
};

export const findTextSize = (textSizeId?: string | null): ThemeTextSize =>
    THEME_TEXT_SIZES.find(textSize => textSize.id == textSizeId) ??
    THEME_TEXT_SIZES.find(textSize => textSize.id == DEFAULT_TEXT_SIZE_ID)!;
