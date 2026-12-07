const OPTION_COLORS_IN_ORDER_OF_USE = ["d9453b", "e08a2c", "3a9a4f", "2863d9", "8a4fc4", "8a8f93"];

export const OPTION_COLOR_WHEN_NONE_IS_SET = "8a8f93";

export const pickColorOfNewOptionAtPosition = (optionPosition: number) =>
    OPTION_COLORS_IN_ORDER_OF_USE[optionPosition % OPTION_COLORS_IN_ORDER_OF_USE.length];
