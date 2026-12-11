package app.template.extension.telegram;

import android.app.Activity;
import android.content.Intent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;

/**
 * Bridge between Telegram 13.4.6's native Settings row model and Morphe Settings.
 * Telegram's own row factory creates the item so the native recycler adapter can
 * render and dispatch it without a custom adapter/view-type patch.
 */
public final class MorpheSettingsEntry {
    private static final String SETTINGS_TITLE = "Morphe Settings";
    private static final int NATIVE_SETTINGS_ROW_ID = 0x4d505253;
    // Match the existing Account row's top/bottom styling in Telegram 13.4.6.
    private static final int ACCOUNT_ROW_TOP = -0xe35a13;
    private static final int ACCOUNT_ROW_BOTTOM = -0xeb771f;

    private MorpheSettingsEntry() {
    }

    /**
     * Appends one native Telegram settings row before the Account row.
     * Android and Web use different R8 row-factory owners (d7a / c8a), so
     * resolve the factory through the host app class loader at runtime.
     */
    public static void appendNativeSettingsRow(ArrayList rows) {
        if (rows == null) return;
        try {
            ClassLoader loader = MorpheSettingsEntry.class.getClassLoader();
            Class<?> factoryClass;
            try {
                factoryClass = Class.forName("d7a", true, loader);
            } catch (ClassNotFoundException androidFactoryMissing) {
                factoryClass = Class.forName("c8a", true, loader);
            }
            Method factory = factoryClass.getDeclaredMethod(
                    "i",
                    Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE,
                    CharSequence.class, CharSequence.class, CharSequence.class
            );
            factory.setAccessible(true);
            Class<?> rowClass = factory.getReturnType();
            Field idField = rowClass.getDeclaredField("d");
            idField.setAccessible(true);
            for (Object existing : rows) {
                if (existing != null && rowClass.isInstance(existing) &&
                        idField.getInt(existing) == NATIVE_SETTINGS_ROW_ID) {
                    return;
                }
            }
            Object row = factory.invoke(
                    null,
                    Integer.valueOf(NATIVE_SETTINGS_ROW_ID),
                    Integer.valueOf(ACCOUNT_ROW_TOP),
                    Integer.valueOf(ACCOUNT_ROW_BOTTOM),
                    Integer.valueOf(android.R.drawable.ic_menu_preferences),
                    SETTINGS_TITLE,
                    null,
                    null
            );
            if (row == null) {
                android.util.Log.e("MorpheSettingsEntry", "Telegram native row factory returned null");
                return;
            }
            rows.add(row);
            android.util.Log.i("MorpheSettingsEntry",
                    "Added Morphe Settings to Telegram native Settings list; rows=" + rows.size());
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry",
                    "Could not append Morphe Settings to Telegram's native Settings list", error);
        }
    }

    public static void openFromNative(Activity activity) {
        if (activity == null) {
            android.util.Log.e("MorpheSettingsEntry", "Cannot open Morphe Settings: host Activity is null");
            return;
        }
        android.util.Log.i("MorpheSettingsEntry", "Opening Morphe Settings from Telegram Settings page");
        Intent intent = new Intent(activity, MorpheSettingsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }
}
