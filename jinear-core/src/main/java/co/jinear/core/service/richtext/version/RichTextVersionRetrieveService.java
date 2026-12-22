package co.jinear.core.service.richtext.version;

import co.jinear.core.converter.richtext.RichTextVersionDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import co.jinear.core.repository.richtext.RichTextVersionRepository;
import co.jinear.core.service.session.SessionClientNameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class RichTextVersionRetrieveService {

    private static final int PAGE_SIZE = 50;

    private final RichTextVersionRepository richTextVersionRepository;
    private final RichTextVersionDtoConverter richTextVersionDtoConverter;
    private final SessionClientNameService sessionClientNameService;

    public Page<RichTextVersionDto> retrieveVersions(String richTextId, int page) {
        log.info("Retrieve rich text versions has started. richTextId: {}, page: {}", richTextId, page);
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE);
        Page<RichTextVersion> richTextVersions = richTextVersionRepository.findAllByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(richTextId, pageRequest);
        List<String> sessionInfoIds = richTextVersions.stream()
                .map(RichTextVersion::getSessionInfoId)
                .toList();
        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(sessionInfoIds);
        return richTextVersions.map(richTextVersion -> mapVersion(richTextVersion, clientNames));
    }

    public RichTextVersionDetailDto retrieve(String richTextId, String richTextVersionId) {
        log.info("Retrieve rich text version has started. richTextId: {}, richTextVersionId: {}", richTextId, richTextVersionId);
        return richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull(richTextVersionId, richTextId)
                .map(this::mapVersionDetail)
                .orElseThrow(NotFoundException::new);
    }

    private RichTextVersionDto mapVersion(RichTextVersion richTextVersion, Map<String, String> clientNames) {
        RichTextVersionDto richTextVersionDto = richTextVersionDtoConverter.convert(richTextVersion);
        setClientName(richTextVersion, richTextVersionDto, clientNames);
        return richTextVersionDto;
    }

    private RichTextVersionDetailDto mapVersionDetail(RichTextVersion richTextVersion) {
        List<String> sessionInfoIds = Stream.ofNullable(richTextVersion.getSessionInfoId()).toList();
        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(sessionInfoIds);
        RichTextVersionDetailDto richTextVersionDetailDto = richTextVersionDtoConverter.convertDetail(richTextVersion);
        setClientName(richTextVersion, richTextVersionDetailDto, clientNames);
        return richTextVersionDetailDto;
    }

    private void setClientName(RichTextVersion richTextVersion, RichTextVersionDto richTextVersionDto, Map<String, String> clientNames) {
        Optional.ofNullable(richTextVersion.getSessionInfoId())
                .map(clientNames::get)
                .ifPresent(richTextVersionDto::setViaClientName);
    }
}
