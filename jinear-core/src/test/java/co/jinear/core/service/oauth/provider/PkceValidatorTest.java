package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PkceValidatorTest extends BaseTest {

    private static final String RFC_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String RFC_CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";

    private final PkceValidator pkceValidator = new PkceValidator();

    @Test
    void should_support_only_s256() {
        boolean s256Supported = pkceValidator.isSupportedMethod("S256");
        boolean plainSupported = pkceValidator.isSupportedMethod("plain");
        boolean lowerCaseS256Supported = pkceValidator.isSupportedMethod("s256");
        boolean nullMethodSupported = pkceValidator.isSupportedMethod(null);

        assertThat(s256Supported).isTrue();
        assertThat(plainSupported).isFalse();
        assertThat(lowerCaseS256Supported).isFalse();
        assertThat(nullMethodSupported).isFalse();
    }

    @Test
    void should_verify_a_matching_verifier() {
        String verifier = "a".repeat(64);
        String challenge = pkceValidator.derive(verifier);

        boolean verified = pkceValidator.verify(verifier, challenge);

        assertThat(verified).isTrue();
    }

    @Test
    void should_reject_a_mismatched_verifier() {
        String verifier = "a".repeat(64);
        String otherChallenge = pkceValidator.derive("b".repeat(64));

        boolean verified = pkceValidator.verify(verifier, otherChallenge);

        assertThat(verified).isFalse();
    }

    @Test
    void should_reject_a_verifier_that_is_the_challenge_itself() {
        boolean verified = pkceValidator.verify(RFC_CHALLENGE, RFC_CHALLENGE);

        assertThat(verified).isFalse();
    }

    @Test
    void should_accept_a_verifier_at_both_length_bounds() {
        String shortest = "a".repeat(43);
        String longest = "a".repeat(128);

        boolean shortestVerified = pkceValidator.verify(shortest, pkceValidator.derive(shortest));
        boolean longestVerified = pkceValidator.verify(longest, pkceValidator.derive(longest));

        assertThat(shortestVerified).isTrue();
        assertThat(longestVerified).isTrue();
    }

    @Test
    void should_reject_a_verifier_outside_the_length_bounds() {
        String tooShort = "a".repeat(42);
        String tooLong = "a".repeat(129);

        boolean tooShortVerified = pkceValidator.verify(tooShort, pkceValidator.derive(tooShort));
        boolean tooLongVerified = pkceValidator.verify(tooLong, pkceValidator.derive(tooLong));

        assertThat(tooShortVerified).isFalse();
        assertThat(tooLongVerified).isFalse();
    }

    @Test
    void should_derive_the_challenge_from_the_rfc_example() {
        String challenge = pkceValidator.derive(RFC_VERIFIER);

        assertThat(challenge).isEqualTo(RFC_CHALLENGE);
    }

    @Test
    void should_reject_null_inputs() {
        boolean nullVerifierVerified = pkceValidator.verify(null, "challenge");

        assertThat(nullVerifierVerified).isFalse();

        String verifierOfValidLength = "a".repeat(64);
        boolean nullChallengeVerified = pkceValidator.verify(verifierOfValidLength, null);

        assertThat(nullChallengeVerified).isFalse();
    }
}
