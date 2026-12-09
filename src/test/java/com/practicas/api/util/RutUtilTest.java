package com.practicas.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RutUtilTest {
    @Test
    void normalizaValidaYFormateaRuts() {
        assertEquals("6000000K", RutUtil.normalizar(" 6.000.000-k "));
        assertTrue(RutUtil.esValido("12.345.678-5"));
        assertTrue(RutUtil.esValido("123456785"));
        assertTrue(RutUtil.esValido("11.111.111-1"));
        assertTrue(RutUtil.esValido("76.123.456-0"));
        assertTrue(RutUtil.esValido("6000000k"));
        assertTrue(RutUtil.esValido("6.000.000-K"));
        assertFalse(RutUtil.esValido("12.345.678-9"));
        assertFalse(RutUtil.esValido("12A.345.678-5"));
        assertFalse(RutUtil.esValido("1234567"));
        assertEquals("12.345.678-5", RutUtil.formatear("123456785"));
        assertEquals("6.000.000-K", RutUtil.formatear("6000000k"));
        assertThrows(IllegalArgumentException.class, () -> RutUtil.formatear("12.345.678-9"));
    }
}
