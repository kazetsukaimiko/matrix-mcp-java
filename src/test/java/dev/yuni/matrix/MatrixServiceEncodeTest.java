package dev.yuni.matrix;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MatrixServiceEncodeTest {

    @Test
    void encodesHashInAlias() {
        String enc = MatrixService.encodeAlias("#test:matrix.org");
        assertTrue(enc.startsWith("%23"), enc);
        assertTrue(enc.contains("matrix.org"), enc);
    }
}
