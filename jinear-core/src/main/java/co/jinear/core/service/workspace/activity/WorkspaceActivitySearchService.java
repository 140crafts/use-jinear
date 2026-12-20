package co.jinear.core.service.workspace.activity;

import co.jinear.core.model.dto.workspace.WorkspaceActivityChangedDomainsDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityDomain;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.repository.WorkspaceActivitySearchRepository;
import co.jinear.core.system.util.DateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceActivitySearchService {

    private static final long CURSOR_NOT_READABLE = -1L;
    private static final int SECONDS_BEFORE_CURSOR_SEARCHED_AGAIN_FOR_LATE_COMMITS = 10;

    private final WorkspaceActivitySearchRepository workspaceActivitySearchRepository;

    public WorkspaceActivityChangedDomainsDto retrieveChangedDomainsAfterCursor(WorkspaceActivitySearchVo workspaceActivitySearchVo, String cursor) {
        log.debug("Retrieve changed domains after cursor has started. workspaceActivitySearchVo: {}, cursor: {}", workspaceActivitySearchVo, cursor);
        String cursorOfCurrentTime = initializeCursorOfCurrentTime();
        List<WorkspaceActivityDomain> changedDomains = retrieveDateOfCursor(cursor)
                .map(dateOfCursor -> searchChangedDomains(workspaceActivitySearchVo, dateOfCursor))
                .orElseGet(Collections::emptyList);
        return mapDto(cursorOfCurrentTime, changedDomains);
    }

    private String initializeCursorOfCurrentTime() {
        Date now = DateHelper.now();
        return String.valueOf(now.getTime());
    }

    private Optional<Date> retrieveDateOfCursor(String cursor) {
        long cursorInMillis = NumberUtils.toLong(cursor, CURSOR_NOT_READABLE);
        return Optional.of(cursorInMillis)
                .filter(millis -> millis >= 0)
                .map(Date::new);
    }

    private List<WorkspaceActivityDomain> searchChangedDomains(WorkspaceActivitySearchVo workspaceActivitySearchVo, Date dateOfCursor) {
        Date createdDateAfter = DateHelper.substractSeconds(dateOfCursor, SECONDS_BEFORE_CURSOR_SEARCHED_AGAIN_FOR_LATE_COMMITS);
        workspaceActivitySearchVo.setCreatedDateAfter(createdDateAfter);
        List<WorkspaceActivityType> changedTypes = workspaceActivitySearchRepository.searchDistinctTypes(workspaceActivitySearchVo);
        return changedTypes.stream()
                .map(WorkspaceActivityType::getDomain)
                .distinct()
                .sorted()
                .toList();
    }

    private WorkspaceActivityChangedDomainsDto mapDto(String cursor, List<WorkspaceActivityDomain> changedDomains) {
        WorkspaceActivityChangedDomainsDto workspaceActivityChangedDomainsDto = new WorkspaceActivityChangedDomainsDto();
        workspaceActivityChangedDomainsDto.setCursor(cursor);
        workspaceActivityChangedDomainsDto.setChangedDomains(changedDomains);
        return workspaceActivityChangedDomainsDto;
    }
}
