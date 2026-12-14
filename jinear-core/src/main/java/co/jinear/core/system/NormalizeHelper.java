package co.jinear.core.system;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

@UtilityClass
public class NormalizeHelper {

    private static final String LOCALE_EN = "en-EN";
    public static final String EMPTY_STRING = "";
    public static final String SPACE_STRING = " ";
    public static final String COMMA_SEPARATOR = ", ";
    public static final String HYPHEN = "-";
    public static final String MASK_CHAR = "*";
    public static final String NEW_LINE = "\n";
    private static final String ACCENT_REGEX = "\\p{M}";
    private static final String ALPHANUMERIC_REGEX = "[^A-Za-z0-9]";
    private static final String USERNAME_REGEX = "[^A-Za-z0-9-_[.]]";
    private static final String ASCII_REGEX = "[^\\x00-\\x7F]";

    public static String removeAccent(String str) {
        return Normalizer.normalize(str.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll(ACCENT_REGEX, EMPTY_STRING)
                .toLowerCase(new Locale(LOCALE_EN));
    }

    public static String removeNonAlphaNumeric(String str) {
        return Normalizer.normalize(str.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll(ALPHANUMERIC_REGEX, EMPTY_STRING)
                .toLowerCase(new Locale(LOCALE_EN));
    }

    public static String removeNonAscii(String str) {
        return Normalizer.normalize(str.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll(ASCII_REGEX, EMPTY_STRING)
                .toLowerCase(new Locale(LOCALE_EN));
    }

    public static String removeUsernameNotAllowed(String str) {
        return Normalizer.normalize(str.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll(USERNAME_REGEX, EMPTY_STRING)
                .toLowerCase(new Locale(LOCALE_EN));
    }

    public static String normalizeStrictly(String str) {
        return removeNonAlphaNumeric(removeNonAscii(removeAccent(str)));
    }

    public static String normalizeUsername(String str) {
        return removeUsernameNotAllowed(removeNonAscii(removeAccent(str)));
    }

    public static String normalizeUsernameReplaceSpaces(String str) {
        String replacedWithHyphen = str.replaceAll(SPACE_STRING, "-");
        return normalizeUsername(replacedWithHyphen);
    }

    public static String normalizeEmail(String email) {
        return Optional.ofNullable(email)
                .map(String::trim)
                .map(NormalizeHelper::toLowerCaseWithoutLanguageRules)
                .orElse(null);
    }

    public static String maskString(String str) {
        return maskBetweenChars(str, 0, str.length());
    }

    public static String maskBetweenChars(String str, int maskStart, int maskEnd) {
        String maskedPart = MASK_CHAR.repeat(maskEnd - maskStart);
        String preMaskedPart = str.substring(0, maskStart);
        String postMaskedPart = str.substring(maskEnd);
        return preMaskedPart + maskedPart + postMaskedPart;

    }

    public static String listToString(Iterable<String> list) {
        return StringUtils.join(list, COMMA_SEPARATOR);
    }

    private static String toLowerCaseWithoutLanguageRules(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
