import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CheckboxOptionRow from "@/components/checkboxOptionRow/CheckboxOptionRow";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import TaskCustomFieldIcon from "@/components/taskCustomFieldIcon/TaskCustomFieldIcon";
import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import type {
    AppIconEnumType,
    TaskCustomFieldDto,
    TaskCustomFieldInitializeRequest,
    TaskCustomFieldType,
    TaskCustomFieldUpdateRequest,
    ProjectDto,
    WorkspaceDto
} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {popIconAndColorPickerModal} from "@/store/slice/modalSlice";
import {
    scopeOfTaskCustomField,
    useInitializeProjectOwnCustomFieldMutation,
    useInitializeWorkspaceCustomFieldMutation,
    useUpdateCustomFieldNameAndSettingsMutation
} from "@/store/api/taskCustomFieldApi";
import {
    fieldTypeAllowsMultipleValues,
    fieldTypeCanBeRequired,
    fieldTypeHasDecimalPlaces,
    fieldTypeHasOptions,
    MAX_DECIMAL_PLACES_OF_NUMBER_FIELD
} from "@/util/taskCustomFieldTypeRules";
import {retrieveTaskCustomFieldTypeIcon} from "@/util/taskCustomFieldTypeIcon";
import React, {type FormEvent, useState} from "react";
import SavedOptionsOfExistingFieldEditor from "../savedOptionsOfExistingFieldEditor/SavedOptionsOfExistingFieldEditor";
import TaskCustomFieldOptionListEditor from "../taskCustomFieldOptionListEditor/TaskCustomFieldOptionListEditor";
import TaskCustomFieldTypePicker from "../taskCustomFieldTypePicker/TaskCustomFieldTypePicker";
import {useDraftOptionsOfNewField} from "../useDraftOptionsOfNewField";
import styles from "./TaskCustomFieldEditorForm.module.css";

interface TaskCustomFieldEditorFormProps {
    workspace: WorkspaceDto;
    projectOfNewProjectFieldOrUndefinedForWorkspaceField?: ProjectDto;
    taskCustomFieldToEdit?: TaskCustomFieldDto;
    close: () => void;
}

interface TaskCustomFieldEditorFormValues {
    name: string;
    description: string;
    fieldType: TaskCustomFieldType;
    allowMultipleValues: boolean;
    membersCanAddOptions: boolean;
    maxDecimalPlaces: number;
    required: boolean;
    showOnCard: boolean;
    icon: AppIconEnumType | null;
    iconColor: string | null;
}

const DECIMAL_PLACE_SEGMENTS = Array.from({length: MAX_DECIMAL_PLACES_OF_NUMBER_FIELD + 1}, (_, decimalPlaces) => ({
    label: `${decimalPlaces}`,
    value: `${decimalPlaces}`
}));

const mapFieldToFormValues = (taskCustomField?: TaskCustomFieldDto): TaskCustomFieldEditorFormValues => ({
    name: taskCustomField?.name ?? "",
    description: taskCustomField?.description ?? "",
    fieldType: taskCustomField?.fieldType ?? "TEXT",
    allowMultipleValues: taskCustomField?.allowMultipleValues ?? false,
    membersCanAddOptions: taskCustomField?.membersCanAddOptions ?? false,
    maxDecimalPlaces: taskCustomField?.maxDecimalPlaces ?? 0,
    required: taskCustomField?.required ?? false,
    showOnCard: taskCustomField?.showOnCard ?? false,
    icon: taskCustomField?.icon ?? null,
    iconColor: taskCustomField?.iconColor ?? null
});

const mapFormValuesToUpdateRequest = (formValues: TaskCustomFieldEditorFormValues): TaskCustomFieldUpdateRequest => {
    const fieldType = formValues.fieldType;
    return {
        name: formValues.name.trim(),
        description: formValues.description.trim() || null,
        membersCanAddOptions: fieldTypeHasOptions(fieldType) ? formValues.membersCanAddOptions : null,
        maxDecimalPlaces: fieldTypeHasDecimalPlaces(fieldType) ? formValues.maxDecimalPlaces : null,
        required: fieldTypeCanBeRequired(fieldType) ? formValues.required : null,
        showOnCard: formValues.showOnCard,
        icon: formValues.icon,
        iconColor: formValues.iconColor
    };
};

const TaskCustomFieldEditorForm: React.FC<TaskCustomFieldEditorFormProps> = ({
                                                                                 workspace,
                                                                                 projectOfNewProjectFieldOrUndefinedForWorkspaceField,
                                                                                 taskCustomFieldToEdit,
                                                                                 close
                                                                             }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const isEditOfExistingField = taskCustomFieldToEdit != null;
    const [formValues, setFormValues] = useState<TaskCustomFieldEditorFormValues>(() => mapFieldToFormValues(taskCustomFieldToEdit));
    const {
        draftOptions,
        addDraftOption,
        changeDraftOptionLabel,
        changeDraftOptionColor,
        removeDraftOption,
        placeDraftOptionsInOrder
    } = useDraftOptionsOfNewField();

    const [initializeWorkspaceCustomField, {isLoading: isInitializeWorkspaceFieldLoading}] = useInitializeWorkspaceCustomFieldMutation();
    const [initializeProjectOwnCustomField, {isLoading: isInitializeProjectFieldLoading}] = useInitializeProjectOwnCustomFieldMutation();
    const [updateCustomFieldNameAndSettings, {isLoading: isUpdateLoading}] = useUpdateCustomFieldNameAndSettingsMutation();

    const isInitializeLoading = isInitializeWorkspaceFieldLoading || isInitializeProjectFieldLoading;
    const fieldType = formValues.fieldType;
    const nameIsFilled = formValues.name.trim().length != 0;

    const update = (changedValues: Partial<TaskCustomFieldEditorFormValues>) => {
        setFormValues((currentFormValues) => ({...currentFormValues, ...changedValues}));
    };

    const putPickedIconAndColorInForm = (pickedIconAndColor: PickedIconAndColor) => {
        update({icon: pickedIconAndColor.icon, iconColor: pickedIconAndColor.hexColorWithoutHash});
    };

    const popIconAndColorPicker = () => {
        dispatch(
            popIconAndColorPickerModal({
                visible: true,
                initiallyPickedIcon: formValues.icon,
                initiallyPickedHexColorWithoutHash: formValues.iconColor,
                iconShownWhenNoIconIsPicked: retrieveTaskCustomFieldTypeIcon(fieldType),
                onSubmitPickedIconAndColor: putPickedIconAndColorInForm
            })
        );
    };

    const mapFormValuesToInitializeRequest = (): TaskCustomFieldInitializeRequest => ({
        ...mapFormValuesToUpdateRequest(formValues),
        fieldType,
        allowMultipleValues: fieldTypeAllowsMultipleValues(fieldType) ? formValues.allowMultipleValues : null,
        initialOptions: fieldTypeHasOptions(fieldType)
            ? draftOptions.map((draftOption) => ({label: draftOption.label, color: draftOption.color}))
            : null
    });

    const submit = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        if (!nameIsFilled) {
            return;
        }
        const response = await submitUpdateOrInitialize();
        if (response.data) {
            close();
        }
    };

    const submitUpdateOrInitialize = () => {
        if (taskCustomFieldToEdit) {
            return updateCustomFieldNameAndSettings({
                taskCustomFieldScope: scopeOfTaskCustomField(taskCustomFieldToEdit),
                taskCustomFieldId: taskCustomFieldToEdit.taskCustomFieldId,
                taskCustomFieldUpdateRequest: mapFormValuesToUpdateRequest(formValues)
            });
        }
        if (projectOfNewProjectFieldOrUndefinedForWorkspaceField) {
            return initializeProjectOwnCustomField({
                projectId: projectOfNewProjectFieldOrUndefinedForWorkspaceField.projectId,
                taskCustomFieldInitializeRequest: mapFormValuesToInitializeRequest()
            });
        }
        return initializeWorkspaceCustomField({
            workspaceId: workspace.workspaceId,
            taskCustomFieldInitializeRequest: mapFormValuesToInitializeRequest()
        });
    };

    return (
        <form autoComplete="off" className={styles.form} onSubmit={submit}>
            <div className={styles.formContent}>
                <div className={styles.label}>
                    <label htmlFor="task-custom-field-name">
                        <b>{t("taskCustomFieldEditorNameLabel")}</b>
                    </label>
                    <div className={styles.iconButtonAndNameInput}>
                        <Button
                            className={styles.iconButton}
                            variant={ButtonVariants.filled}
                            data-tooltip-right={t("taskCustomFieldEditorChangeIconAndColorTooltip")}
                            aria-label={t("taskCustomFieldEditorChangeIconAndColorTooltip")}
                            onClick={popIconAndColorPicker}
                        >
                            <TaskCustomFieldIcon
                                taskCustomField={{fieldType, icon: formValues.icon, iconColor: formValues.iconColor}}
                                size={16}
                            />
                        </Button>
                        <input
                            id="task-custom-field-name"
                            type="text"
                            className={styles.nameInput}
                            maxLength={255}
                            value={formValues.name}
                            onChange={(e) => update({name: e.target.value})}
                        />
                    </div>
                </div>
                <label className={styles.label} htmlFor="task-custom-field-description">
                    <span className={styles.labelWithHint}>
                        <b>{t("taskCustomFieldEditorDescriptionLabel")}</b>
                        <span className={styles.hint}>{t("taskCustomFieldEditorOptionalHint")}</span>
                    </span>
                    <input
                        id="task-custom-field-description"
                        type="text"
                        maxLength={1024}
                        value={formValues.description}
                        onChange={(e) => update({description: e.target.value})}
                    />
                </label>

                <TaskCustomFieldTypePicker
                    pickedFieldType={fieldType}
                    fieldTypeIsLocked={isEditOfExistingField}
                    pickFieldType={(pickedFieldType) => update({fieldType: pickedFieldType})}
                />

                <div className={styles.typeSettings}>
                    {fieldTypeHasOptions(fieldType) && (
                        <div className={styles.optionsSection}>
                            <span className={styles.labelWithHint}>
                                <b>{t("taskCustomFieldEditorOptionsLabel")}</b>
                                {taskCustomFieldToEdit && (
                                    <span className={styles.hint}>{t("taskCustomFieldEditorOptionsSaveAtOnceHint")}</span>
                                )}
                            </span>
                            {taskCustomFieldToEdit ? (
                                <SavedOptionsOfExistingFieldEditor taskCustomField={taskCustomFieldToEdit}/>
                            ) : (
                                <TaskCustomFieldOptionListEditor
                                    options={draftOptions}
                                    disabled={isInitializeLoading}
                                    addOption={addDraftOption}
                                    changeOptionLabel={changeDraftOptionLabel}
                                    changeOptionColor={changeDraftOptionColor}
                                    removeOption={removeDraftOption}
                                    submitOrderedOptionKeys={placeDraftOptionsInOrder}
                                />
                            )}
                        </div>
                    )}

                    {fieldTypeHasDecimalPlaces(fieldType) && (
                        <div className={styles.decimalPlacesSection}>
                            <b>{t("taskCustomFieldEditorDecimalPlacesLabel")}</b>
                            <SegmentedControl
                                id="task-custom-field-decimal-places"
                                name="task-custom-field-decimal-places"
                                segments={DECIMAL_PLACE_SEGMENTS}
                                defaultIndex={formValues.maxDecimalPlaces}
                                callback={(decimalPlaces) => update({maxDecimalPlaces: Number(decimalPlaces)})}
                            />
                        </div>
                    )}

                    {fieldTypeAllowsMultipleValues(fieldType) && !isEditOfExistingField && (
                        <CheckboxOptionRow
                            id="task-custom-field-allow-multiple-values"
                            label={t("taskCustomFieldEditorAllowMultipleValuesLabel")}
                            detail={fieldType == "MEMBER"
                                ? t("taskCustomFieldEditorAllowMultipleMembersDetail")
                                : t("taskCustomFieldEditorAllowMultipleOptionsDetail")}
                            checked={formValues.allowMultipleValues}
                            onChange={(allowMultipleValues) => update({allowMultipleValues})}
                        />
                    )}
                    {fieldTypeAllowsMultipleValues(fieldType) && isEditOfExistingField && (
                        <span className={styles.hint}>
                            {formValues.allowMultipleValues
                                ? t("taskCustomFieldEditorAllowsMultipleValuesLocked")
                                : t("taskCustomFieldEditorAllowsSingleValueLocked")}
                        </span>
                    )}

                    {fieldTypeHasOptions(fieldType) && (
                        <CheckboxOptionRow
                            id="task-custom-field-members-can-add-options"
                            label={t("taskCustomFieldEditorMembersCanAddOptionsLabel")}
                            detail={t("taskCustomFieldEditorMembersCanAddOptionsDetail")}
                            checked={formValues.membersCanAddOptions}
                            onChange={(membersCanAddOptions) => update({membersCanAddOptions})}
                        />
                    )}

                    {!fieldTypeHasOptions(fieldType) && !fieldTypeHasDecimalPlaces(fieldType) && !fieldTypeAllowsMultipleValues(fieldType) && (
                        <span className={styles.hint}>{t("taskCustomFieldEditorNoTypeSettings")}</span>
                    )}
                </div>

                <div className={styles.commonSettings}>
                    {fieldTypeCanBeRequired(fieldType) && (
                        <CheckboxOptionRow
                            id="task-custom-field-required"
                            label={t("taskCustomFieldEditorRequiredLabel")}
                            detail={t("taskCustomFieldEditorRequiredDetail")}
                            checked={formValues.required}
                            onChange={(required) => update({required})}
                        />
                    )}
                    <CheckboxOptionRow
                        id="task-custom-field-show-on-card"
                        label={t("taskCustomFieldEditorShowOnTaskRowLabel")}
                        detail={t("taskCustomFieldEditorShowOnTaskRowDetail")}
                        checked={formValues.showOnCard}
                        onChange={(showOnCard) => update({showOnCard})}
                    />
                </div>
            </div>

            <div className={styles.footer}>
                <Button variant={ButtonVariants.filled} heightVariant={ButtonHeight.short} onClick={close}>
                    {t("taskCustomFieldEditorCancelButton")}
                </Button>
                <Button
                    type="submit"
                    variant={ButtonVariants.contrast}
                    heightVariant={ButtonHeight.short}
                    disabled={!nameIsFilled || isInitializeLoading || isUpdateLoading}
                    loading={isInitializeLoading || isUpdateLoading}
                >
                    {isEditOfExistingField ? t("taskCustomFieldEditorSaveButton") : t("taskCustomFieldEditorCreateButton")}
                </Button>
            </div>
        </form>
    );
};

export default TaskCustomFieldEditorForm;
