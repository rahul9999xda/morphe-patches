package app.template.extension.telegram;

import android.app.Activity;
import android.content.Intent;
import android.widget.ImageView;
import android.view.View;
import java.lang.reflect.Field;
import java.util.ArrayList;

/** Native Telegram Settings row metadata and click bridge for Telegram 13.5.0. */
public final class MorpheSettingsEntry {
    private static final int SETTINGS_ROW_ID = 0x4d4f5250;
    private static final String SETTINGS_TITLE = "Morphe Settings";
    private static final String SETTINGS_SUBTITLE = "Automatic forwarding and custom options";

    private MorpheSettingsEntry() {
    }

    public static int nativeSettingsRowId() {
        return SETTINGS_ROW_ID;
    }

    public static int nativeSettingsIconResourceId() {
        return android.R.drawable.ic_menu_preferences;
    }

    public static String nativeSettingsTitle() {
        return SETTINGS_TITLE;
    }

    public static String nativeSettingsSubtitle() {
        return SETTINGS_SUBTITLE;
    }

    /** Insert the row immediately before Telegram's native Account row (ID 1). */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void insertBeforeAccountSettingsRow(ArrayList rows, Object morpheRow) {
        if (rows == null || morpheRow == null) return;
        try {
            Field idField = findField(morpheRow.getClass(), "d");
            if (idField == null || idField.getType() != Integer.TYPE) {
                throw new NoSuchFieldException("Telegram Settings row ID field d:I");
            }
            idField.setAccessible(true);
            for (Object existing : rows) {
                if (existing != null && morpheRow.getClass().isInstance(existing) &&
                        idField.getInt(existing) == SETTINGS_ROW_ID) {
                    return;
                }
            }
            for (int i = 0; i < rows.size(); i++) {
                Object row = rows.get(i);
                if (row == null || !morpheRow.getClass().isInstance(row)) continue;
                if (idField.getInt(row) == 1) {
                    rows.add(i, morpheRow);
                    android.util.Log.i("MorpheSettingsEntry",
                            "Inserted Morphe Settings before Telegram Account row at index " + i);
                    MorpheDiagnostics.record("settings-entry", "row-insert", "OK", "insertedBeforeAccount=true");
                    return;
                }
            }
            rows.add(0, morpheRow);
            android.util.Log.w("MorpheSettingsEntry",
                    "Telegram Account row ID 1 not found; inserted Morphe Settings at index 0");
            MorpheDiagnostics.warning("settings-entry", "row-insert", "Account row missing; inserted Morphe row at index zero");
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry",
                    "Could not insert Morphe Settings into Telegram native Settings list", error);
            MorpheDiagnostics.failure("settings-entry", "row-insert", error);
            throw new IllegalStateException("Could not insert Morphe Settings row", error);
        }
    }

    /** Clear Telegram's themed icon tint only for the reserved Morphe row. */
    public static void applyNativeSettingsIconAfterColors(View rowView, Object rowModel) {
        if (rowView == null || rowModel == null) return;
        try {
            Field idField = findField(rowModel.getClass(), "d");
            if (idField == null || idField.getType() != Integer.TYPE) return;
            idField.setAccessible(true);
            if (idField.getInt(rowModel) != SETTINGS_ROW_ID) return;
            Field iconField = findField(rowView.getClass(), "d");
            if (iconField == null || !ImageView.class.isAssignableFrom(iconField.getType())) {
                throw new NoSuchFieldException("Telegram Settings row icon field d:ImageView");
            }
            iconField.setAccessible(true);
            Object value = iconField.get(rowView);
            if (!(value instanceof ImageView)) {
                throw new IllegalStateException("Morphe Settings row icon ImageView is unavailable");
            }
            ImageView icon = (ImageView) value;
            icon.setImageResource(nativeSettingsIconResourceId());
            icon.setImageTintList(null);
            icon.clearColorFilter();
            android.util.Log.i("MorpheSettingsEntry",
                    "Applied untinted Android Preferences icon to native Morphe Settings row");
            MorpheDiagnostics.record("settings-entry", "icon-bind", "OK", "nativeIconApplied=true");
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry",
                    "Could not clear Telegram tint for Morphe Settings icon", error);
            MorpheDiagnostics.failure("settings-entry", "icon-bind", error);
        }
    }

    public static void openFromNative(Activity activity) {
        if (activity == null) {
            android.util.Log.e("MorpheSettingsEntry", "Cannot open Morphe Settings: host Activity is null");
            MorpheDiagnostics.warning("settings-entry", "open-activity", "Host Activity was null");
            return;
        }
        android.util.Log.i("MorpheSettingsEntry", "Opening Morphe Settings from Telegram native Settings");
        Intent intent = new Intent(activity, MorpheSettingsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            activity.startActivity(intent);
            MorpheDiagnostics.record("settings-entry", "open-activity", "OK", "Morphe Settings Activity launched");
        } catch (Throwable error) {
            MorpheDiagnostics.failure("settings-entry", "open-activity", error);
            if (error instanceof RuntimeException) throw (RuntimeException) error;
            if (error instanceof Error) throw (Error) error;
            throw new IllegalStateException("Could not open Morphe Settings Activity", error);
        }
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}
