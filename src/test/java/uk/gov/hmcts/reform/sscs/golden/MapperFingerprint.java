package uk.gov.hmcts.reform.sscs.golden;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;

@UtilityClass
public final class MapperFingerprint {

    public static List<String> discoverableModules() {
        return ObjectMapper.findModules().stream()
            .map(Module::getClass)
            .map(Class::getName)
            .sorted()
            .toList();
    }

    public static Map<String, Object> of(ObjectMapper mapper) {
        Map<String, Object> fp = new LinkedHashMap<>();
        fp.put("registeredModuleIds", mapper.getRegisteredModuleIds().stream()
            .map(Objects::toString).sorted().toList());
        fp.put("serializationInclusion",
               String.valueOf(mapper.getSerializationConfig().getDefaultPropertyInclusion().getValueInclusion()));
        fp.put("propertyNamingStrategy", mapper.getPropertyNamingStrategy() == null
            ? "none" : mapper.getPropertyNamingStrategy().getClass().getName());
        Map<String, Boolean> deser = new LinkedHashMap<>();
        for (DeserializationFeature f : List.of(
            DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
            DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES,
            DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY,
            DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL,
            DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE,
            DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE,
            DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)) {
            deser.put(f.name(), mapper.isEnabled(f));
        }
        fp.put("deserialization", deser);
        Map<String, Boolean> ser = new LinkedHashMap<>();
        for (SerializationFeature f : List.of(
            SerializationFeature.WRITE_DATES_AS_TIMESTAMPS,
            SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS,
            SerializationFeature.WRITE_ENUMS_USING_TO_STRING,
            SerializationFeature.FAIL_ON_EMPTY_BEANS)) {
            ser.put(f.name(), mapper.isEnabled(f));
        }
        fp.put("serialization", ser);
        Map<String, Boolean> mapperFeatures = new LinkedHashMap<>();
        for (MapperFeature f : List.of(
            MapperFeature.DEFAULT_VIEW_INCLUSION,
            MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES,
            MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS,
            MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)) {
            mapperFeatures.put(f.name(), mapper.isEnabled(f));
        }
        fp.put("mapper", mapperFeatures);
        return fp;
    }
}
