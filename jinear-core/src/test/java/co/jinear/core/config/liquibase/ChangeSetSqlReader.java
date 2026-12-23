package co.jinear.core.config.liquibase;

import org.springframework.core.io.ClassPathResource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

final class ChangeSetSqlReader {

    private static final String LIQUIBASE_NAMESPACE = "http://www.liquibase.org/xml/ns/dbchangelog";

    private ChangeSetSqlReader() {
    }

    static List<String> readStatements(String changelogPath, String changeSetId) throws Exception {
        Document changelog = parseChangelog(changelogPath);
        NodeList changeSets = changelog.getElementsByTagNameNS(LIQUIBASE_NAMESPACE, "changeSet");
        Element changeSet = IntStream.range(0, changeSets.getLength())
                .mapToObj(changeSets::item)
                .map(Element.class::cast)
                .filter(element -> changeSetId.equals(element.getAttribute("id")))
                .findFirst()
                .orElseThrow();
        String sql = changeSet.getElementsByTagNameNS(LIQUIBASE_NAMESPACE, "sql").item(0).getTextContent();
        return Arrays.stream(sql.split(";"))
                .map(String::trim)
                .filter(Predicate.not(String::isBlank))
                .toList();
    }

    private static Document parseChangelog(String changelogPath) throws Exception {
        DocumentBuilderFactory documentBuilderFactory = DocumentBuilderFactory.newInstance();
        documentBuilderFactory.setNamespaceAware(true);
        try (InputStream changelogStream = new ClassPathResource(changelogPath).getInputStream()) {
            return documentBuilderFactory.newDocumentBuilder().parse(changelogStream);
        }
    }
}
