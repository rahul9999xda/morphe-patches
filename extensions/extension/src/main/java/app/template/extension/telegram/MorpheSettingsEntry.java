package app.template.extension.telegram;

import android.app.Activity;
import android.content.Intent;

/**
 * Minimal bridge between Telegram 13.4.6's native ProfileActivity Settings row
 * and the Morphe settings screen. The host row itself is created and bound by
 * Telegram; this class only stores its position and handles the click.
 */
public final class MorpheSettingsEntry {
    private static final String SETTINGS_TITLE = "Morphe Settings";

    private static final java.util.Map<Object, Integer> NATIVE_PROFILE_SETTINGS_ROW_INDICES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Object, Integer>());

    private MorpheSettingsEntry() {
    }

    /** Tracks the injected ProfileActivity row position without adding host fields. */
    public static void setNativeProfileSettingsRowIndex(Object profileActivity, int index) {
        if (profileActivity == null) return;
        if (index < 0) NATIVE_PROFILE_SETTINGS_ROW_INDICES.remove(profileActivity);
        else {
            NATIVE_PROFILE_SETTINGS_ROW_INDICES.put(profileActivity, Integer.valueOf(index));
            android.util.Log.i("MorpheSettingsEntry", "Registered native Settings row at position " + index);
        }
    }

    /** Returns -1 when the current ProfileActivity does not contain the Morphe row. */
    public static int nativeProfileSettingsRowIndex(Object profileActivity) {
        if (profileActivity == null) return -1;
        Integer index = NATIVE_PROFILE_SETTINGS_ROW_INDICES.get(profileActivity);
        return index == null ? -1 : index.intValue();
    }

    /** Android Preferences glyph used by Telegram 13.4.6's native Settings cell. */
    public static int nativeSettingsIconResourceId() {
        android.util.Log.d("MorpheSettingsEntry", "Binding native Settings preferences icon");
        return android.R.drawable.ic_menu_preferences;
    }

    public static String nativeSettingsTitle() {
        android.util.Log.i("MorpheSettingsEntry", "Binding native Settings row title: " + SETTINGS_TITLE);
        return SETTINGS_TITLE;
    }

    /** Open the in-app settings screen from Telegram's native ProfileActivity. */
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
