package com.cazka.session.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.cazka.session.common.util.CsvSanitizer;
import com.cazka.session.common.util.UidHashMasker;
import org.junit.jupiter.api.Test;

class CsvSanitizerAndMaskerTest {

    @Test
    void csvSanitizerPreventsFormulaInjectionAndQuotesCommas() {
        assertThat(CsvSanitizer.escape("=CMD()")).isEqualTo("'=CMD()");
        assertThat(CsvSanitizer.escape("+1+1")).isEqualTo("'+1+1");
        assertThat(CsvSanitizer.escape("-10")).isEqualTo("'-10");
        assertThat(CsvSanitizer.escape("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(CsvSanitizer.escape("a,b\"c")).isEqualTo("\"a,b\"\"c\"");
        assertThat(CsvSanitizer.escape(null)).isEmpty();
    }

    @Test
    void uidHashMaskerMasksSha256Safely() {
        String hash = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90";
        assertThat(UidHashMasker.mask(hash)).isEqualTo("a1b2c3...8f90");
        assertThat(UidHashMasker.mask("short")).isEqualTo("****");
        assertThat(UidHashMasker.mask(null)).isNull();
    }
}
