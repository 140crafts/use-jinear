import ProfilePhoto from "@/components/profilePhoto";
import TaskCustomFieldIcon from "@/components/taskCustomFieldIcon/TaskCustomFieldIcon";
import TaskCustomFieldOptionLabelsWithColorDots from "@/components/taskCustomFieldOptionLabelsWithColorDots/TaskCustomFieldOptionLabelsWithColorDots";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto, TaskCustomFieldFilterRequest} from "@/model/be/jinear-core";
import React from "react";
import {useMembersOfFilterBar} from "../../memberFilter/useMembersOfFilterBar";
import RemovableFilterButton from "../../removableFilterButton/RemovableFilterButton";
import styles from "./CustomFieldFilterButton.module.css";
import {useDescribeRangeOfCustomFieldFilter} from "./useDescribeRangeOfCustomFieldFilter";

interface CustomFieldFilterButtonProps {
    taskCustomField: TaskCustomFieldDto;
    customFieldFilter: TaskCustomFieldFilterRequest;
    popPicker: () => void;
    removeFilter: () => void;
}

const CustomFieldFilterButton: React.FC<CustomFieldFilterButtonProps> = ({
                                                                             taskCustomField,
                                                                             customFieldFilter,
                                                                             popPicker,
                                                                             removeFilter
                                                                         }) => {
    const {t} = useTranslation();
    const {retrieveSelectedAccounts} = useMembersOfFilterBar();
    const {describeNumberRange, describeDateRange} = useDescribeRangeOfCustomFieldFilter();
    const optionIds = customFieldFilter.optionIds ?? [];
    const accountIds = customFieldFilter.accountIds ?? [];
    const selectedOptions = taskCustomField.activeOptions?.filter((option) => optionIds.includes(option.taskCustomFieldOptionId)) ?? [];
    const selectedAccounts = retrieveSelectedAccounts(accountIds);

    const renderSelectedOptions = () => {
        if (optionIds.length != 1) {
            return t("customFieldFilterOptionCount").replace("${count}", `${optionIds.length}`);
        }
        return selectedOptions.length == 1 ?
            <TaskCustomFieldOptionLabelsWithColorDots options={selectedOptions}/> :
            t("taskCustomFieldValueOptionDeleted");
    };

    const renderSelectedAccounts = () => accountIds.length == 1 && selectedAccounts.length == 1 ? (
        <>
            <ProfilePhoto
                boringAvatarKey={selectedAccounts[0].accountId}
                url={selectedAccounts[0].profilePicture?.url}
                wrapperClassName={styles.profilePic}
            />
            {selectedAccounts[0].username}
        </>
    ) : t("customFieldFilterMemberCount").replace("${count}", `${accountIds.length}`);

    const renderSelectedValue = () => {
        switch (taskCustomField.fieldType) {
            case "SELECT":
                return <span className={"single-line"}>{renderSelectedOptions()}</span>;
            case "MEMBER":
                return renderSelectedAccounts();
            case "CHECKBOX":
                return customFieldFilter.booleanValue ? t("taskCustomFieldValueChecked") : t("taskCustomFieldValueUnchecked");
            case "NUMBER":
                return describeNumberRange(customFieldFilter);
            case "DATE":
                return describeDateRange(customFieldFilter);
            default:
                return null;
        }
    };

    return (
        <RemovableFilterButton popPicker={popPicker} removeFilter={removeFilter}>
            <b className={styles.content}>
                <TaskCustomFieldIcon taskCustomField={taskCustomField} size={12}/>
                <span className={"single-line"}>{taskCustomField.name}:</span>
                {renderSelectedValue()}
            </b>
        </RemovableFilterButton>
    );
};

export default CustomFieldFilterButton;
