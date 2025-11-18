package com.dev.hobby.inbound.global.util;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Collection;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;

/**
 * Record 클래스로부터 커스텀 JSON Schema 추출 유틸리티
 * <p>
 * Request DTO(Record)를 분석하여 HATEOAS ActionDto 에 포함할 수 있는
 * 커스텀 JSON Schema 형식의 스키마 정보를 자동 생성합니다.
 * </p>
 *
 */
@Slf4j
public class SchemaExtractor {
    private static final int MAX_RECURSION_DEPTH = 5;

    private static final class JsonType {
        static final String OBJECT = "object";
        static final String ARRAY = "array";
        static final String STRING = "string";
        static final String NUMBER = "number";
        static final String INTEGER = "integer";
        static final String BOOLEAN = "boolean";

        private JsonType() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    private static final class SchemaField {
        static final String TYPE = "type";
        static final String PROPERTIES = "properties";
        static final String REQUIRED = "required";
        static final String NESTED = "nested";
        static final String ITEMS = "items";

        private SchemaField() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    private SchemaExtractor() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Map<String, Object> extractRequestSchema(Class<?> recordClass) {
        log.debug("Extracting schema for Record: {}", recordClass.getName());
        return extractRequestSchema(recordClass, 0);
    }

    private static Map<String, Object> extractRequestSchema(Class<?> recordClass, int depth) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put(SchemaField.TYPE, JsonType.OBJECT);

        if (!recordClass.isRecord()) {
            log.warn("Class {} is not a Record, returning empty schema", recordClass.getName());
            schema.put(SchemaField.PROPERTIES, List.of());
            schema.put(SchemaField.REQUIRED, List.of());
            return schema;
        }

        if (depth >= MAX_RECURSION_DEPTH) {
            log.warn("Max recursion depth {} reached for {}, stopping",
                     MAX_RECURSION_DEPTH, recordClass.getName());
            schema.put(SchemaField.PROPERTIES, List.of());
            schema.put(SchemaField.REQUIRED, List.of());
            return schema;
        }

        RecordComponent[] components = recordClass.getRecordComponents();
        List<String> properties = new ArrayList<>();
        List<String> required = new ArrayList<>();
        Map<String, Object> nested = new LinkedHashMap<>();

        for (RecordComponent component : components) {
            String fieldName = component.getName();
            Class<?> fieldType = component.getType();
            Type genericType = component.getGenericType();

            properties.add(fieldName);

            if (isRequiredField(component)) {
                required.add(fieldName);
            }

            processNestedStructure(component, fieldType, genericType, depth, nested, fieldName);
        }

        schema.put(SchemaField.PROPERTIES, properties);
        schema.put(SchemaField.REQUIRED, required);

        if (!nested.isEmpty()) {
            schema.put(SchemaField.NESTED, nested);
        }

        log.debug("Schema extracted for {}: {} properties, {} required",
                  recordClass.getSimpleName(), properties.size(), required.size());

        return schema;
    }

    private static void processNestedStructure(
            @Nullable RecordComponent component,
            Class<?> fieldType,
            Type genericType,
            int depth,
            Map<String, Object> nested,
            String fieldName) {

        if (Collection.class.isAssignableFrom(fieldType)) {
            Class<?> itemType = extractGenericType(genericType);

            if (itemType != null && itemType.isRecord()) {
                Map<String, Object> arraySchema = new LinkedHashMap<>();
                arraySchema.put(SchemaField.TYPE, JsonType.ARRAY);

                Map<String, Object> itemsSchema = extractRequestSchema(itemType, depth + 1);
                arraySchema.put(SchemaField.ITEMS, itemsSchema);

                nested.put(fieldName, arraySchema);
                log.debug("Nested array of Record detected: {} (itemType: {})",
                          fieldName, itemType.getSimpleName());
            } else if (itemType != null && !isPrimitiveOrWrapper(itemType)) {
                Map<String, Object> arraySchema = new LinkedHashMap<>();
                arraySchema.put(SchemaField.TYPE, JsonType.ARRAY);

                Map<String, Object> itemsSchema = new LinkedHashMap<>();
                itemsSchema.put(SchemaField.TYPE, getJsonType(itemType));
                arraySchema.put(SchemaField.ITEMS, itemsSchema);

                nested.put(fieldName, arraySchema);
            }
        } else if (fieldType.isRecord()) {
            Map<String, Object> nestedSchema = extractRequestSchema(fieldType, depth + 1);
            nested.put(fieldName, nestedSchema);
            log.debug("Nested Record detected: {}", fieldName);
        }
    }

    /**
     * 필수 필드 판단 로직
     *
     * <p>Record의 경우 어노테이션이 accessor method에 있을 수 있으므로,
     * RecordComponent와 accessor method 양쪽에서 확인합니다.</p>
     */
    private static boolean isRequiredField(RecordComponent component) {
        String fieldName = component.getName();
        log.debug("=== Checking field: {} ===", fieldName);

        // 1. @Nullable 체크
        if (hasAnnotation(component, Nullable.class)) {
            log.debug("Field '{}' is OPTIONAL (@Nullable)", fieldName);
            return false;
        }

        // 2. @Schema 어노테이션 확인
        Schema schemaAnnotation = getAnnotation(component, Schema.class);
        log.debug("@Schema: {}", schemaAnnotation != null);

        if (schemaAnnotation != null) {
            log.debug("  - nullable: {}", schemaAnnotation.nullable());
            log.debug("  - requiredMode: {}", schemaAnnotation.requiredMode());

            if (schemaAnnotation.nullable()) {
                log.debug("Field '{}' is OPTIONAL (@Schema.nullable = true)", fieldName);
                return false;
            }

            if (schemaAnnotation.requiredMode() == Schema.RequiredMode.REQUIRED) {
                log.debug("Field '{}' is REQUIRED (@Schema.requiredMode = REQUIRED)", fieldName);
                return true;
            }
        }

        // 3. Validation 어노테이션 확인
        boolean hasNotNull = hasAnnotation(component, NotNull.class);
        boolean hasNotBlank = hasAnnotation(component, NotBlank.class);
        boolean hasNotEmpty = hasAnnotation(component, NotEmpty.class);

        log.debug("@NotNull: {}, @NotBlank: {}, @NotEmpty: {}",
                  hasNotNull, hasNotBlank, hasNotEmpty);

        if (hasNotNull) {
            log.debug("Field '{}' is REQUIRED (@NotNull)", fieldName);
            return true;
        }

        if (hasNotBlank) {
            log.debug("Field '{}' is REQUIRED (@NotBlank)", fieldName);
            return true;
        }

        if (hasNotEmpty) {
            log.debug("Field '{}' is REQUIRED (@NotEmpty)", fieldName);
            return true;
        }

        // 4. 기본값: 선택적
        log.debug("Field '{}' is OPTIONAL (no required annotations)", fieldName);
        return false;
    }

    /**
     * RecordComponent 또는 Accessor Method에서 어노테이션 조회
     *
     * @param component       Record 컴포넌트
     * @param annotationClass 찾을 어노테이션 클래스
     * @return 어노테이션 인스턴스 (없으면 null)
     */
    @Nullable
    private static <T extends java.lang.annotation.Annotation> T getAnnotation(
            RecordComponent component,
            Class<T> annotationClass) {

        // 1. RecordComponent에서 직접 조회
        T annotation = component.getAnnotation(annotationClass);
        if (annotation != null) {
            log.trace("Found {} on RecordComponent", annotationClass.getSimpleName());
            return annotation;
        }

        // 2. Accessor Method에서 조회
        try {
            Method accessor = component.getAccessor();
            annotation = accessor.getAnnotation(annotationClass);
            if (annotation != null) {
                log.trace("Found {} on Accessor Method", annotationClass.getSimpleName());
                return annotation;
            }
        } catch (Exception e) {
            log.warn("Failed to get accessor method for field {}: {}",
                     component.getName(), e.getMessage());
        }

        return null;
    }

    /**
     * RecordComponent 또는 Accessor Method에 어노테이션 존재 여부 확인
     */
    private static boolean hasAnnotation(
            RecordComponent component,
            Class<? extends java.lang.annotation.Annotation> annotationClass) {
        return getAnnotation(component, annotationClass) != null;
    }

    private static boolean isPrimitiveOrWrapper(Class<?> clazz) {
        return clazz.isPrimitive() ||
               clazz == String.class ||
               clazz == Integer.class ||
               clazz == Long.class ||
               clazz == Double.class ||
               clazz == Float.class ||
               clazz == Boolean.class ||
               clazz == Short.class ||
               clazz == Byte.class ||
               clazz == Character.class;
    }

    private static String getJsonType(@Nullable Class<?> javaType) {
        if (javaType == null) {
            return JsonType.STRING;
        }

        if (javaType == String.class) {
            return JsonType.STRING;
        }

        if (javaType == Integer.class || javaType == int.class ||
            javaType == Long.class || javaType == long.class ||
            javaType == Short.class || javaType == short.class ||
            javaType == Byte.class || javaType == byte.class) {
            return JsonType.INTEGER;
        }

        if (javaType == Double.class || javaType == double.class ||
            javaType == Float.class || javaType == float.class) {
            return JsonType.NUMBER;
        }

        if (javaType == Boolean.class || javaType == boolean.class) {
            return JsonType.BOOLEAN;
        }

        if (Collection.class.isAssignableFrom(javaType) || javaType.isArray()) {
            return JsonType.ARRAY;
        }

        if (javaType.isRecord() || !javaType.isPrimitive()) {
            return JsonType.OBJECT;
        }

        return JsonType.STRING;
    }

    @Nullable
    private static Class<?> extractGenericType(Type genericType) {
        if (genericType instanceof ParameterizedType paramType) {
            Type[] typeArgs = paramType.getActualTypeArguments();
            if (typeArgs.length > 0 && typeArgs[0] instanceof Class<?> clazz) {
                return clazz;
            }
        }
        return null;
    }
}
