package com.darkdensity.setting;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Every shipped locale must provide non-empty text for every UI string.
 */
class LocalizationTest {

    @Test
    void allLocalesDefineEveryString() throws Exception {
        List<Class<? extends NLS>> locales = List.of(NLS.class, NLS_zh.class,
                NLS_fr.class, NLS_es.class);
        List<Field> fields = stringFields(NLS.class);
        assertFalse(fields.isEmpty());
        for (Class<? extends NLS> locale : locales) {
            NLS nls = locale.getDeclaredConstructor().newInstance();
            for (Field field : fields) {
                Object value = field.get(nls);
                assertNotNull(value, locale.getSimpleName() + "." + field.getName());
                assertFalse(value.toString().trim().isEmpty(),
                        locale.getSimpleName() + "." + field.getName());
            }
        }
    }

    private List<Field> stringFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Field field : type.getFields()) {
            if (field.getType() == String.class
                    && !Modifier.isStatic(field.getModifiers())) {
                fields.add(field);
            }
        }
        return fields;
    }
}
