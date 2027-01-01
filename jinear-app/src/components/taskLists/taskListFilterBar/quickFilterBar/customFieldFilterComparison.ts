import type {TaskCustomFieldFilterRequest} from "@/model/be/jinear-core";

const toComparableText = ({
                              taskCustomFieldId,
                              optionIds,
                              accountIds,
                              booleanValue,
                              numberFrom,
                              numberTo,
                              dateFrom,
                              dateTo
                          }: TaskCustomFieldFilterRequest) => JSON.stringify([
    taskCustomFieldId,
    [...(optionIds ?? [])].sort(),
    [...(accountIds ?? [])].sort(),
    booleanValue ?? null,
    numberFrom ?? null,
    numberTo ?? null,
    dateFrom ?? null,
    dateTo ?? null
]);

export const areCustomFieldFiltersEqual = (left: TaskCustomFieldFilterRequest, right: TaskCustomFieldFilterRequest) =>
    toComparableText(left) == toComparableText(right);
