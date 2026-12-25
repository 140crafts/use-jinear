package co.jinear.core.service.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTaskCustomFieldInitializedActivity(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldDto.getTaskCustomFieldId());
        vo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED);
        vo.setNewState(taskCustomFieldDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskCustomFieldNameAndSettingsChangedActivities(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDtoBeforeUpdate, TaskCustomFieldDto taskCustomFieldDtoAfterUpdate) {
        String nameBeforeUpdate = taskCustomFieldDtoBeforeUpdate.getName();
        String nameAfterUpdate = taskCustomFieldDtoAfterUpdate.getName();
        String descriptionBeforeUpdate = taskCustomFieldDtoBeforeUpdate.getDescription();
        String descriptionAfterUpdate = taskCustomFieldDtoAfterUpdate.getDescription();
        String membersCanAddOptionsBeforeUpdate = toStateOrNull(taskCustomFieldDtoBeforeUpdate.getMembersCanAddOptions());
        String membersCanAddOptionsAfterUpdate = toStateOrNull(taskCustomFieldDtoAfterUpdate.getMembersCanAddOptions());
        String maxDecimalPlacesBeforeUpdate = toStateOrNull(taskCustomFieldDtoBeforeUpdate.getMaxDecimalPlaces());
        String maxDecimalPlacesAfterUpdate = toStateOrNull(taskCustomFieldDtoAfterUpdate.getMaxDecimalPlaces());
        String requiredBeforeUpdate = toStateOrNull(taskCustomFieldDtoBeforeUpdate.getRequired());
        String requiredAfterUpdate = toStateOrNull(taskCustomFieldDtoAfterUpdate.getRequired());
        String showOnCardBeforeUpdate = toStateOrNull(taskCustomFieldDtoBeforeUpdate.getShowOnCard());
        String showOnCardAfterUpdate = toStateOrNull(taskCustomFieldDtoAfterUpdate.getShowOnCard());
        String iconBeforeUpdate = toIconNameOrNull(taskCustomFieldDtoBeforeUpdate);
        String iconAfterUpdate = toIconNameOrNull(taskCustomFieldDtoAfterUpdate);
        String iconColorBeforeUpdate = taskCustomFieldDtoBeforeUpdate.getIconColor();
        String iconColorAfterUpdate = taskCustomFieldDtoAfterUpdate.getIconColor();
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_NAME_CHANGED, nameBeforeUpdate, nameAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_DESCRIPTION_CHANGED, descriptionBeforeUpdate, descriptionAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_MEMBERS_CAN_ADD_OPTIONS_CHANGED, membersCanAddOptionsBeforeUpdate, membersCanAddOptionsAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_MAX_DECIMAL_PLACES_CHANGED, maxDecimalPlacesBeforeUpdate, maxDecimalPlacesAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_REQUIRED_CHANGED, requiredBeforeUpdate, requiredAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_SHOW_ON_CARD_CHANGED, showOnCardBeforeUpdate, showOnCardAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_CHANGED, iconBeforeUpdate, iconAfterUpdate);
        createFieldActivityIfStateChanged(performedBy, performedBySessionId, taskCustomFieldDtoAfterUpdate, WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_COLOR_CHANGED, iconColorBeforeUpdate, iconColorAfterUpdate);
    }

    public void initializeTaskCustomFieldOrderChangedActivity(String performedBy, String performedBySessionId, String workspaceId, String projectIdOrNullForWorkspaceFields) {
        String workspaceIdOrProjectIdOfReorderedFields = Optional.ofNullable(projectIdOrNullForWorkspaceFields).orElse(workspaceId);
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .projectId(projectIdOrNullForWorkspaceFields)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(workspaceIdOrProjectIdOfReorderedFields)
                .type(WorkspaceActivityType.TASK_CUSTOM_FIELD_ORDER_CHANGED)
                .build();
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskCustomFieldRemovedActivity(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDtoBeforeRemove, taskCustomFieldDtoBeforeRemove.getTaskCustomFieldId());
        vo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_REMOVED);
        vo.setOldState(taskCustomFieldDtoBeforeRemove.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskCustomFieldOptionInitializedActivity(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldOptionDto taskCustomFieldOptionDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldOptionDto.getTaskCustomFieldOptionId());
        vo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_INITIALIZED);
        vo.setNewState(taskCustomFieldOptionDto.getLabel());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskCustomFieldOptionLabelAndColorChangedActivities(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeUpdate, TaskCustomFieldOptionDto taskCustomFieldOptionDtoAfterUpdate) {
        WorkspaceActivityCreateVo labelChangedVo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldOptionDtoAfterUpdate.getTaskCustomFieldOptionId());
        labelChangedVo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_LABEL_CHANGED);
        labelChangedVo.setOldState(taskCustomFieldOptionDtoBeforeUpdate.getLabel());
        labelChangedVo.setNewState(taskCustomFieldOptionDtoAfterUpdate.getLabel());
        createWorkspaceActivityIfStateChanged(labelChangedVo);
        WorkspaceActivityCreateVo colorChangedVo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldOptionDtoAfterUpdate.getTaskCustomFieldOptionId());
        colorChangedVo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_COLOR_CHANGED);
        colorChangedVo.setOldState(taskCustomFieldOptionDtoBeforeUpdate.getColor());
        colorChangedVo.setNewState(taskCustomFieldOptionDtoAfterUpdate.getColor());
        createWorkspaceActivityIfStateChanged(colorChangedVo);
    }

    public void initializeTaskCustomFieldOptionOrderChangedActivity(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldDto.getTaskCustomFieldId());
        vo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_ORDER_CHANGED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskCustomFieldOptionRemovedActivity(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldOptionDtoBeforeRemove.getTaskCustomFieldOptionId());
        vo.setType(WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_REMOVED);
        vo.setOldState(taskCustomFieldOptionDtoBeforeRemove.getLabel());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void createFieldActivityIfStateChanged(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto, WorkspaceActivityType type, String oldState, String newState) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskCustomFieldDto, taskCustomFieldDto.getTaskCustomFieldId());
        vo.setType(type);
        vo.setOldState(oldState);
        vo.setNewState(newState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private String toStateOrNull(Object value) {
        return Optional.ofNullable(value).map(String::valueOf).orElse(null);
    }

    private String toIconNameOrNull(TaskCustomFieldDto taskCustomFieldDto) {
        return Optional.of(taskCustomFieldDto).map(TaskCustomFieldDto::getIcon).map(AppIconEnumType::name).orElse(null);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TaskCustomFieldDto taskCustomFieldDto, String relatedObjectId) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskCustomFieldDto.getWorkspaceId())
                .projectId(taskCustomFieldDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(relatedObjectId)
                .build();
    }
}
