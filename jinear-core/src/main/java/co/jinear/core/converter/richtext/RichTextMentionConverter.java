package co.jinear.core.converter.richtext;

import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RichTextMentionConverter {

    private static final String ACCOUNT_ID_ATTRIBUTE = "data-account-id";
    private static final String MENTION = "span[data-type=mention][" + ACCOUNT_ID_ATTRIBUTE + "]";

    public Set<String> retrieveAccountIdsMentionedMoreTimesThanBefore(String htmlBefore, String htmlAfter) {
        Map<String, Long> mentionCountsBefore = countMentionsByAccountId(htmlBefore);
        Map<String, Long> mentionCountsAfter = countMentionsByAccountId(htmlAfter);
        return mentionCountsAfter.entrySet()
                .stream()
                .filter(accountIdAndCount -> accountIdAndCount.getValue() > mentionCountsBefore.getOrDefault(accountIdAndCount.getKey(), 0L))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private Map<String, Long> countMentionsByAccountId(String html) {
        if (StringUtils.isBlank(html)) {
            return Map.of();
        }
        Document document = Jsoup.parse(html);
        return document.select(MENTION)
                .stream()
                .map(this::retrieveAccountId)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private String retrieveAccountId(Element mention) {
        return mention.attr(ACCOUNT_ID_ATTRIBUTE);
    }
}
