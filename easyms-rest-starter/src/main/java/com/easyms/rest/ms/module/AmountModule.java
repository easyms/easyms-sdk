package com.easyms.rest.ms.module;

import com.easyms.rest.ms.utils.AmountUtils;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

import java.math.BigDecimal;

/**
 * @author khames.
 */
public class AmountModule extends SimpleModule {

    public AmountModule() {
        super();
        this.addSerializer(BigDecimal.class, new BigDecimalJsonSerializer());
        this.addDeserializer(BigDecimal.class, new BigDecimalJsonDeserializer());
    }

    public class BigDecimalJsonSerializer extends ValueSerializer<BigDecimal> {

        @Override
        public void serialize(BigDecimal value, JsonGenerator jsonGenerator, SerializationContext serializerProvider) {
            jsonGenerator.writeString(AmountUtils.rounded(value).toString());
        }
    }

    public class BigDecimalJsonDeserializer extends ValueDeserializer<BigDecimal> {

        @Override
        public BigDecimal deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
            return AmountUtils.rounded(jsonParser.getValueAsString());

        }
    }

}
