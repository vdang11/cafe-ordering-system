package com.mycafe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

@JsonTest
@Import(JacksonConfig.class)
class JacksonConfigTests {

    @Autowired
    JsonMapper mapper;

    record Line(int quantity) {}

    @Test
    void writesMoneyAsStringKeepingScale() {
        String json = mapper.writeValueAsString(Map.of("price", new BigDecimal("6.50")));
        assertThat(json).isEqualTo("{\"price\":\"6.50\"}");
    }

    @Test
    void rejectsFloatForIntegerField() {
        assertThatThrownBy(() -> mapper.readValue("{\"quantity\":1.5}", Line.class))
                .isInstanceOf(MismatchedInputException.class);
    }
}