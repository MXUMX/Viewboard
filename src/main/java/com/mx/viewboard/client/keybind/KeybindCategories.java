package com.mx.viewboard.client.keybind;

/** Bridge legacy translation-key categories and modern namespaced category records. */
public final class KeybindCategories {
    private KeybindCategories() {}

    public static String id(Object category) {
        if (category instanceof String text) return text;
        if (category == null) return "";
        try {
            return String.valueOf(category.getClass().getMethod("id").invoke(category));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Unsupported keybind category: " + category.getClass().getName(), exception);
        }
    }

    public static String translationKey(String id) {
        int separator = id.indexOf(':');
        return separator < 0 ? id : "key.category." + id.substring(0, separator) + "." + id.substring(separator + 1).replace('/', '.');
    }
}
