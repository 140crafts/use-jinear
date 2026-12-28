import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import GradientLine from "@/components/gradientLine/GradientLine";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner";
import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {scopeOfTaskCustomField, useInitializeCustomFieldOptionMutation} from "@/store/api/taskCustomFieldApi";
import {idListsHaveSameIdsInAnyOrder} from "@/util/idListsHaveSameIdsInAnyOrder";
import {OPTION_COLOR_WHEN_NONE_IS_SET, pickColorOfNewOptionAtPosition} from "@/util/taskCustomFieldOptionColors";
import {MAX_OPTION_COUNT_OF_SELECT_FIELD} from "@/util/taskCustomFieldTypeRules";
import React, {type KeyboardEvent, useState} from "react";
import {LuCheck, LuCircleSlash, LuPlus} from "react-icons/lu";
import styles from "./TaskCustomFieldOptionPicker.module.css";

interface TaskCustomFieldOptionPickerProps {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    initiallyPickedOptionIds: string[];
    submitPickedOptionsAndClose: (pickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
    close: () => void;
}

const MAX_OPTION_LABEL_LENGTH = 255;

const lowerCaseTrimmedLabel = (label: string) => label.trim().toLowerCase();

const idsOfOptions = (options: TaskCustomFieldOptionDto[]) => options.map((option) => option.taskCustomFieldOptionId);

const TaskCustomFieldOptionPicker: React.FC<TaskCustomFieldOptionPickerProps> = ({
                                                                                     projectIdOfTask,
                                                                                     taskCustomField,
                                                                                     initiallyPickedOptionIds,
                                                                                     submitPickedOptionsAndClose,
                                                                                     close
                                                                                 }) => {
    const {t} = useTranslation();
    const activeOptions = taskCustomField.activeOptions ?? [];
    const multipleValuesAllowed = taskCustomField.allowMultipleValues;
    const [searchText, setSearchText] = useState("");
    const initiallyPickedActiveOptions = activeOptions.filter((option) => initiallyPickedOptionIds.includes(option.taskCustomFieldOptionId));
    const [pickedOptions, setPickedOptions] = useState<TaskCustomFieldOptionDto[]>(initiallyPickedActiveOptions);
    const [initializeCustomFieldOption, {isLoading: isOptionCreating}] = useInitializeCustomFieldOptionMutation();

    const accountIsWorkspaceAdminOrOwner = useWorkspaceRoleIsAdminOrOwner({workspaceId: taskCustomField.workspaceId});
    const accountIsWorkspaceAdminOrOwnerOrProjectAdmin = useWorkspaceOwnerOrAdminOrProjectAdmin({
        workspaceId: taskCustomField.workspaceId,
        projectId: projectIdOfTask
    });
    const accountCanChangeFieldDefinition = taskCustomField.projectId == null
        ? accountIsWorkspaceAdminOrOwner == true
        : accountIsWorkspaceAdminOrOwnerOrProjectAdmin;
    const accountCanAddOptions = taskCustomField.membersCanAddOptions || accountCanChangeFieldDefinition;

    const searchedLabel = lowerCaseTrimmedLabel(searchText);
    const optionsMatchingSearch = activeOptions.filter((option) => lowerCaseTrimmedLabel(option.label).includes(searchedLabel));
    const searchedLabelIsAnOptionLabel = activeOptions.some((option) => lowerCaseTrimmedLabel(option.label) == searchedLabel);
    const optionCanBeCreatedFromSearchText = accountCanAddOptions
        && searchedLabel.length != 0
        && !searchedLabelIsAnOptionLabel
        && activeOptions.length < MAX_OPTION_COUNT_OF_SELECT_FIELD;
    const pickedOptionIds = idsOfOptions(pickedOptions);
    const noValueRowIsVisible = !multipleValuesAllowed && !taskCustomField.required && searchedLabel.length == 0;

    const submitIfChangedAndClose = (nextPickedOptions: TaskCustomFieldOptionDto[]) => {
        if (idListsHaveSameIdsInAnyOrder(idsOfOptions(nextPickedOptions), idsOfOptions(initiallyPickedActiveOptions))) {
            close();
            return;
        }
        submitPickedOptionsAndClose([...nextPickedOptions].sort((first, second) => first.order - second.order));
    };

    const clearIfAnyPickedAndClose = () => {
        if (initiallyPickedOptionIds.length == 0) {
            close();
            return;
        }
        submitPickedOptionsAndClose([]);
    };

    const pickOption = (option: TaskCustomFieldOptionDto) => {
        if (!multipleValuesAllowed) {
            submitIfChangedAndClose([option]);
            return;
        }
        const optionIsPicked = pickedOptionIds.includes(option.taskCustomFieldOptionId);
        setPickedOptions(optionIsPicked
            ? pickedOptions.filter((pickedOption) => pickedOption.taskCustomFieldOptionId != option.taskCustomFieldOptionId)
            : [...pickedOptions, option]);
    };

    const createOptionFromSearchTextAndPickIt = async () => {
        const response = await initializeCustomFieldOption({
            taskCustomFieldScope: scopeOfTaskCustomField(taskCustomField),
            taskCustomFieldId: taskCustomField.taskCustomFieldId,
            taskCustomFieldOptionRequest: {
                label: searchText.trim(),
                color: pickColorOfNewOptionAtPosition(activeOptions.length)
            }
        });
        const createdOption = response.data?.data;
        if (createdOption == null) {
            return;
        }
        setSearchText("");
        if (multipleValuesAllowed) {
            setPickedOptions((currentPickedOptions) => [...currentPickedOptions, createdOption]);
            return;
        }
        submitIfChangedAndClose([createdOption]);
    };

    const onSearchInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key != "Enter" || isOptionCreating) {
            return;
        }
        e.preventDefault();
        if (optionsMatchingSearch.length == 1) {
            pickOption(optionsMatchingSearch[0]);
            return;
        }
        if (optionsMatchingSearch.length == 0 && optionCanBeCreatedFromSearchText) {
            createOptionFromSearchTextAndPickIt();
        }
    };

    return (
        <>
            <div className={styles.searchBar}>
                <input
                    type="text"
                    className={styles.searchInput}
                    autoFocus={true}
                    maxLength={MAX_OPTION_LABEL_LENGTH}
                    placeholder={accountCanAddOptions
                        ? t("taskCustomFieldOptionPickerSearchOrCreatePlaceholder")
                        : t("taskCustomFieldOptionPickerSearchPlaceholder")}
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                    onKeyDown={onSearchInputKeyDown}
                />
            </div>
            <div className={styles.line}>
                <GradientLine/>
            </div>

            <div className={styles.list}>
                {noValueRowIsVisible && (
                    <Button className={styles.row} disabled={isOptionCreating} onClick={clearIfAnyPickedAndClose}>
                        <span className={styles.rowIcon}><LuCircleSlash/></span>
                        <span className={styles.label}>{t("taskCustomFieldOptionPickerNoValue")}</span>
                        <span className={styles.state}>{initiallyPickedOptionIds.length == 0 && <LuCheck/>}</span>
                    </Button>
                )}

                {optionsMatchingSearch.map((option) => (
                    <Button
                        key={option.taskCustomFieldOptionId}
                        className={styles.row}
                        disabled={isOptionCreating}
                        onClick={() => pickOption(option)}
                    >
                        <span className={styles.rowIcon}>
                            <i
                                className={styles.colorDot}
                                style={{backgroundColor: `#${option.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}
                            />
                        </span>
                        <span className={styles.label}>{option.label}</span>
                        <span className={styles.state}>{pickedOptionIds.includes(option.taskCustomFieldOptionId) && <LuCheck/>}</span>
                    </Button>
                ))}

                {optionCanBeCreatedFromSearchText && (
                    <Button className={styles.row} loading={isOptionCreating} disabled={isOptionCreating} onClick={createOptionFromSearchTextAndPickIt}>
                        <span className={styles.rowIcon}><LuPlus/></span>
                        <span className={styles.label}>
                            {t("taskCustomFieldOptionPickerCreateOption").replace("${label}", searchText.trim())}
                        </span>
                    </Button>
                )}

                {optionsMatchingSearch.length == 0 && !optionCanBeCreatedFromSearchText && (
                    <div className={styles.messageContainer}>
                        {activeOptions.length == 0
                            ? t("taskCustomFieldOptionPickerFieldHasNoOptions")
                            : t("taskCustomFieldOptionPickerNoOptionMatches")}
                    </div>
                )}
            </div>

            {multipleValuesAllowed && (
                <div className={styles.footer}>
                    <GradientLine/>
                    <div className={styles.actionBar}>
                        <span className={styles.pickedCount}>
                            {t("taskCustomFieldOptionPickerPickedCount").replace("${count}", `${pickedOptions.length}`)}
                        </span>
                        <Button heightVariant={ButtonHeight.short} onClick={close}>
                            {t("taskCustomFieldOptionPickerCancelButton")}
                        </Button>
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.contrast}
                            className={styles.doneButton}
                            disabled={isOptionCreating || (taskCustomField.required && pickedOptions.length == 0)}
                            onClick={() => submitIfChangedAndClose(pickedOptions)}
                            shortcut="pickerConfirm"
                        >
                            {t("taskCustomFieldOptionPickerDoneButton")}
                        </Button>
                    </div>
                </div>
            )}
        </>
    );
};

export default TaskCustomFieldOptionPicker;
