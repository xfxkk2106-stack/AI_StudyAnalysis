package com.studyanalysis.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

/**
 * Boolean到Integer的反序列化器
 * 前端传boolean时自动转为0/1
 */
public class BooleanToIntegerDeserializer extends JsonDeserializer<Integer> {

    @Override
    public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        if (p.currentToken().isBoolean()) {
            return p.getBooleanValue() ? 1 : 0;
        }
        return p.getIntValue();
    }
}
