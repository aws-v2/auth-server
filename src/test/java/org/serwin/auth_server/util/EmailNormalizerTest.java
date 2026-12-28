package org.serwin.auth_server.util;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class EmailNormalizerTest {

    @Test
    void trimsAndLowercasesUsingLocaleRoot() {
        Locale previousDefault = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(EmailNormalizer.normalize("  I@EXAMPLE.COM  "))
                    .isEqualTo("i@example.com");
        } finally {
            Locale.setDefault(previousDefault);
        }
    }
}
