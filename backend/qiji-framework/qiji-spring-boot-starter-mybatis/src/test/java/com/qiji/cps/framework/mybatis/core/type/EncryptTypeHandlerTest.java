package com.qiji.cps.framework.mybatis.core.type;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.symmetric.AES;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EncryptTypeHandlerTest {

    private final EncryptTypeHandler handler = new EncryptTypeHandler();

    @BeforeEach
    void setUp() {
        AES aes = SecureUtil.aes("XDV71a+xqStEA3WH".getBytes(StandardCharsets.UTF_8));
        ReflectUtil.setFieldValue(EncryptTypeHandler.class, "aes", aes);
    }

    @AfterEach
    void tearDown() {
        ReflectUtil.setFieldValue(EncryptTypeHandler.class, "aes", null);
    }

    private static ResultSet resultSetWith(Map<String, String> values) {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    if ("getString".equals(method.getName()) && args != null && args.length == 1 && args[0] instanceof String col) {
                        return values.get(col);
                    }
                    throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    @Test
    void encryptAndDecryptRoundTrip() throws Exception {
        String raw = "087c0123456789abcdef012345678965";
        String encrypted = EncryptTypeHandler.encrypt(raw);
        assertNotNull(encrypted);
        assertNotEquals(raw, encrypted);

        ResultSet rs = resultSetWith(Map.of("secret_value", encrypted));
        assertEquals(raw, handler.getNullableResult(rs, "secret_value"));
    }

    @Test
    void decryptHandlesNullAndEmptySafely() throws Exception {
        ResultSet rs = resultSetWith(Map.of("empty_col", ""));
        assertNull(handler.getNullableResult(rs, "null_col"));
        assertEquals("", handler.getNullableResult(rs, "empty_col"));
    }

    @Test
    void decryptFallsBackToRawValueWhenStoredAsPlaintextHex() throws Exception {
        String plaintextHex = "087c0123456789abcdef012345678965";
        ResultSet rs = resultSetWith(Map.of("secret_value", plaintextHex));

        String result = assertDoesNotThrow(() -> handler.getNullableResult(rs, "secret_value"));
        assertEquals(plaintextHex, result);
    }

    @Test
    void decryptFallsBackToRawValueWhenStoredAsPlaintextText() throws Exception {
        String plaintext = "plain-api-key-without-encryption";
        ResultSet rs = resultSetWith(Map.of("secret_value", plaintext));

        String result = assertDoesNotThrow(() -> handler.getNullableResult(rs, "secret_value"));
        assertEquals(plaintext, result);
    }

}
