package co.jinear.core.service.task.customfield;

import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.repository.task.TaskCustomFieldRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldRetrieveService {

    private final TaskCustomFieldRepository taskCustomFieldRepository;
    private final TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    private final TaskCustomFieldDtoConverter taskCustomFieldDtoConverter;

    public TaskCustomField retrieveActiveKnownTypeEntity(String taskCustomFieldId) {
        log.info("Retrieve task custom field entity has started. taskCustomFieldId: {}", taskCustomFieldId);
        return taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull(taskCustomFieldId)
                .filter(this::hasKnownType)
                .orElseThrow(NotFoundException::new);
    }

    public TaskCustomFieldDto retrieveActiveKnownTypeFieldWithActiveOptions(String taskCustomFieldId) {
        TaskCustomField taskCustomField = retrieveActiveKnownTypeEntity(taskCustomFieldId);
        List<TaskCustomFieldDto> mappedFieldInAList = mapKnownTypeFieldsWithActiveOptions(List.of(taskCustomField));
        return mappedFieldInAList.getFirst();
    }

    public List<TaskCustomFieldDto> retrieveCustomFieldsWorkspaceFieldsOnly(String workspaceId) {
        log.info("Retrieve task custom fields, workspace fields only, has started. workspaceId: {}", workspaceId);
        List<TaskCustomField> workspaceFields = taskCustomFieldRepository.findAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderAsc(workspaceId);
        return mapKnownTypeFieldsWithActiveOptions(workspaceFields);
    }

    public List<TaskCustomFieldDto> retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(String workspaceId, String teamId) {
        log.info("Retrieve task custom fields, workspace and project fields combined, has started. workspaceId: {}, teamId: {}", workspaceId, teamId);
        List<TaskCustomField> workspaceFields = taskCustomFieldRepository.findAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderAsc(workspaceId);
        List<TaskCustomField> projectOwnFields = taskCustomFieldRepository.findAllByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderAsc(workspaceId, teamId);
        List<TaskCustomField> workspaceAndProjectFieldsCombined = Stream.concat(workspaceFields.stream(), projectOwnFields.stream()).toList();
        return mapKnownTypeFieldsWithActiveOptions(workspaceAndProjectFieldsCombined);
    }

    public long countActiveFieldsOfWorkspaceOrProjectScope(String workspaceId, String teamIdOrNullForWorkspaceFields) {
        return Objects.isNull(teamIdOrNullForWorkspaceFields)
                ? taskCustomFieldRepository.countAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNull(workspaceId)
                : taskCustomFieldRepository.countAllByWorkspaceIdAndTeamIdAndPassiveIdIsNull(workspaceId, teamIdOrNullForWorkspaceFields);
    }

    public int retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(String workspaceId, String teamIdOrNullForWorkspaceFields) {
        Optional<TaskCustomField> lastFieldOfScope = Objects.isNull(teamIdOrNullForWorkspaceFields)
                ? taskCustomFieldRepository.findFirstByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderDesc(workspaceId)
                : taskCustomFieldRepository.findFirstByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderDesc(workspaceId, teamIdOrNullForWorkspaceFields);
        return lastFieldOfScope
                .map(TaskCustomField::getOrder)
                .map(order -> order + 1)
                .orElse(0);
    }

    public boolean isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(String workspaceId, String teamIdOrNullForWorkspaceFields, String name, String excludedTaskCustomFieldId) {
        List<String> idsOfFieldsWithTheSameName = Objects.isNull(teamIdOrNullForWorkspaceFields)
                ? taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(workspaceId, name)
                : taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(workspaceId, teamIdOrNullForWorkspaceFields, name);
        return idsOfFieldsWithTheSameName.stream()
                .anyMatch(taskCustomFieldId -> !Objects.equals(taskCustomFieldId, excludedTaskCustomFieldId));
    }

    private List<TaskCustomFieldDto> mapKnownTypeFieldsWithActiveOptions(List<TaskCustomField> taskCustomFields) {
        List<TaskCustomField> knownTypeFields = taskCustomFields.stream()
                .filter(this::hasKnownType)
                .toList();
        List<String> knownTypeFieldIds = knownTypeFields.stream()
                .map(TaskCustomField::getTaskCustomFieldId)
                .toList();
        Map<String, List<TaskCustomFieldOptionDto>> activeOptionsByFieldId = taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(knownTypeFieldIds);
        return knownTypeFields.stream()
                .map(taskCustomFieldDtoConverter::map)
                .map(taskCustomFieldDto -> fillActiveOptions(taskCustomFieldDto, activeOptionsByFieldId))
                .toList();
    }

    private TaskCustomFieldDto fillActiveOptions(TaskCustomFieldDto taskCustomFieldDto, Map<String, List<TaskCustomFieldOptionDto>> activeOptionsByFieldId) {
        List<TaskCustomFieldOptionDto> activeOptions = activeOptionsByFieldId.getOrDefault(taskCustomFieldDto.getTaskCustomFieldId(), List.of());
        taskCustomFieldDto.setActiveOptions(activeOptions);
        return taskCustomFieldDto;
    }

    private boolean hasKnownType(TaskCustomField taskCustomField) {
        return Objects.nonNull(taskCustomField.getFieldType());
    }
}
