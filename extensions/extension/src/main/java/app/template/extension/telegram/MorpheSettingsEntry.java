package app.template.extension.telegram;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Builds the native Morphe Settings-list entry, with a legacy card fallback.
 *
 * The public factory name and return type intentionally remain unchanged so
 * the bytecode injection can call this stable extension API.
 */
public final class MorpheSettingsEntry {
    private static final int MORPHE_WHITE = 0xffffffff;

    private MorpheSettingsEntry() { }

    /** Legacy factory retained for earlier Telegram row-injection targets. */
    public static View createSettingsRow(Context context) {
        return createSettingsRow(null, context);
    }

    /** Current R8 factory: prefer the host Settings Activity theme, fall back to app context. */
    public static View createSettingsRow(Object parentFragment, Context fallbackContext) {
        Context context = resolveHostContext(parentFragment, fallbackContext);
        if (context == null) {
            throw new IllegalStateException("Telegram Settings Activity and application context are unavailable");
        }

        // A single Help-style card. No separate Morphe heading above it.
        LinearLayout section = new LinearLayout(context);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(context, 12), dp(context, 8),
                dp(context, 12), dp(context, 8));
        section.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(context, 22), dp(context, 12),
                dp(context, 18), dp(context, 12));
        card.setBackground(createCardBackground(context));
        section.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setMinimumHeight(dp(context, 76));
        item.setBackground(selectableBackground(context));
        item.setClickable(true);
        item.setFocusable(true);
        item.setContentDescription("Morphe Settings");
        card.addView(item, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        MorpheMarkView icon = new MorpheMarkView(context);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                dp(context, 56), dp(context, 56));
        item.addView(icon, iconParams);

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams labelsParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        labelsParams.leftMargin = dp(context, 18);
        item.addView(labels, labelsParams);

        TextView title = new TextView(context);
        title.setText("Morphe Settings");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.NORMAL));
        int telegramAccent = themeColor(context, android.R.attr.colorAccent, 0xff3390ec);
        title.setTextColor(telegramAccent);
        labels.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(context);
        subtitle.setText("Automatic forwarding and custom options");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        subtitle.setLineSpacing(0f, 1.0f);
        subtitle.setTextColor(telegramAccent);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(context, 3);
        labels.addView(subtitle, subtitleParams);

        TextView chevron = new TextView(context);
        chevron.setText("›");
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        chevron.setTextColor(telegramAccent);
        chevron.setGravity(Gravity.CENTER);
        item.addView(chevron, new LinearLayout.LayoutParams(
                dp(context, 24), dp(context, 48)));

        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                try {
                    Intent intent = new Intent(context, MorpheSettingsActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    if (!(context instanceof android.app.Activity)) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    }
                    context.startActivity(intent);
                } catch (Throwable launchError) {
                    String detail = launchError.getMessage();
                    Toast.makeText(context,
                            "Couldn't open Morphe Settings: " + (detail == null
                                    ? launchError.getClass().getSimpleName() : detail),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        return section;
    }

    /**
     * White app tile with a centred black Morphe "M" mark. Avoids font-dependent glyphs.
     */
    private static final class MorpheMarkView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mark = new Path();
        private final GradientDrawable tile = new GradientDrawable();

        MorpheMarkView(Context context) {
            super(context);
            tile.setColor(MORPHE_WHITE);
            tile.setCornerRadius(dp(context, 15));
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float side = Math.min(getWidth(), getHeight());
            float left = (getWidth() - side) * 0.5f;
            float top = (getHeight() - side) * 0.5f;
            canvas.save();
            canvas.translate(left, top);
            tile.setBounds(0, 0, (int) side, (int) side);
            tile.draw(canvas);

            // A compact, geometric M monogram drawn as a filled path.
            // It remains crisp at Telegram's standard 56dp settings-icon size.
            float unit = side / 56f;
            canvas.translate(0f, 0f);
            canvas.scale(unit, unit);
            mark.reset();
            mark.moveTo(13f, 39f);
            mark.lineTo(13f, 17f);
            mark.cubicTo(13f, 14.5f, 16f, 13.5f, 18f, 15.5f);
            mark.lineTo(28f, 27f);
            mark.lineTo(38f, 15.5f);
            mark.cubicTo(40f, 13.5f, 43f, 14.5f, 43f, 17f);
            mark.lineTo(43f, 39f);
            mark.lineTo(36.5f, 39f);
            mark.lineTo(36.5f, 25.5f);
            mark.lineTo(30.5f, 32.5f);
            mark.cubicTo(29f, 34.2f, 27f, 34.2f, 25.5f, 32.5f);
            mark.lineTo(19.5f, 25.5f);
            mark.lineTo(19.5f, 39f);
            mark.close();
            paint.setColor(Color.BLACK);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(mark, paint);
            canvas.restore();
        }
    }

    private static final String SETTINGS_TITLE = "Morphe Settings";
    private static final String SETTINGS_SUBTITLE = "Automatic forwarding and custom options";
    private static final int SETTINGS_ROW_ID = 0x4d4f5250;

    /**
     * Runs the Plus SecretMediaViewer close callback only for non-secret media.
     * Plus 13.4.0/13.4.3 stores the active MessageObject in w0 and the callback
     * in D0. Keeping this logic in Java avoids a labelled inline-smali block.
     */
    public static void runSecretMediaCloseCallback(Object viewer, Runnable callback) {
        if (callback == null) return;
        boolean secretMedia = false;
        try {
            if (viewer != null) {
                Field messageField = findField(viewer.getClass(), "w0");
                Object message = messageField == null ? null : messageField.get(viewer);
                if (message != null) {
                    Class<?> current = message.getClass();
                    Method classifier = null;
                    while (current != null && classifier == null) {
                        try {
                            classifier = current.getDeclaredMethod("k4");
                        } catch (NoSuchMethodException ignored) {
                            current = current.getSuperclass();
                        }
                    }
                    if (classifier != null) {
                        classifier.setAccessible(true);
                        secretMedia = Boolean.TRUE.equals(classifier.invoke(message));
                    }
                }
            }
        } catch (Throwable error) {
            // Fail open to preserve Telegram's original close behavior.
            android.util.Log.e("MorpheSettingsEntry", "Could not classify Plus SecretMediaViewer message", error);
        }
        if (!secretMedia) callback.run();
    }

    /**
     * Runs Telegram 13.4.4's SecretMediaViewer close callback only for expiring media.
     * Normal Android and Web store the active MessageObject in g0; MessageObject.n5()
     * identifies timed and view-once media using ttl/ttl_seconds.
     *
     * Keep this bridge to one invoke instruction: replaceInstruction() is a
     * single-instruction replacement API and cannot safely hold a multi-line block.
     */
    public static void runTelegramSecretMediaCloseCallback(Object viewer, Runnable callback) {
        if (callback == null) return;
        boolean secretMedia = false;
        try {
            if (viewer != null) {
                Field messageField = findField(viewer.getClass(), "g0");
                Object message = messageField == null ? null : messageField.get(viewer);
                if (message != null) {
                    Class<?> current = message.getClass();
                    Method classifier = null;
                    while (current != null && classifier == null) {
                        try {
                            classifier = current.getDeclaredMethod("n5");
                        } catch (NoSuchMethodException ignored) {
                            current = current.getSuperclass();
                        }
                    }
                    if (classifier != null) {
                        classifier.setAccessible(true);
                        secretMedia = Boolean.TRUE.equals(classifier.invoke(message));
                    }
                }
            }
        } catch (Throwable error) {
            // Fail open: preserve Telegram's original close behavior if classification fails.
            android.util.Log.e("MorpheSettingsEntry", "Could not classify Telegram SecretMediaViewer message", error);
        }
        if (!secretMedia) callback.run();
    }

    /** Appends a native settings row to Telegram 13.4.3/13.4.4 Android and Web row arrays. */
    public static Object appendAndroidSettingsItem(Object parentFragment, Object rows) {
        if (rows == null || !rows.getClass().isArray()) return rows;
        try {
            Class<?> rowType = rows.getClass().getComponentType();
            if (rowType == null) return rows;
            Field titleField = findField(rowType, "a");
            Field callbackField = findField(rowType, "b");
            Field rowTypeField = findField(rowType, "f");
            Field iconField = findField(rowType, "e");
            if (titleField == null || callbackField == null || rowTypeField == null || iconField == null)
                throw new NoSuchFieldException("Telegram Settings row model fields");
            int count = Array.getLength(rows);
            Object template = null;
            Object firstUsableRow = null;
            for (int i = 0; i < count; i++) {
                Object row = Array.get(rows, i);
                if (row == null) continue;
                Object title = titleField.get(row);
                if (title instanceof CharSequence && SETTINGS_TITLE.contentEquals((CharSequence) title)) {
                    android.util.Log.i("MorpheSettingsEntry", "Telegram Settings row already exists");
                    return rows;
                }
                if (!(title instanceof CharSequence) || ((CharSequence) title).length() == 0) continue;
                if (firstUsableRow == null) firstUsableRow = row;
                // Prefer a row with a Runnable callback, but don't reject the entire
                // Settings screen when this Telegram build stores callbacks differently.
                if (callbackField.get(row) instanceof Runnable) {
                    template = row;
                    break;
                }
            }
            if (template == null) template = firstUsableRow;
            if (template == null) {
                throw new IllegalStateException("Telegram Settings row array has no usable template (count=" + count + ")");
            }
            // Telegram 13.4.3/13.4.4 Android and Web builders pass an ActionBar theme
            // object, not a Fragment. Resolve Telegram's application Context as
            // the fallback so the native row is still appended and can launch the
            // registered MorpheSettingsActivity with FLAG_ACTIVITY_NEW_TASK.
            Context applicationContext = resolveTelegramApplicationContext(parentFragment);
            Context context = resolveHostContext(parentFragment, applicationContext);
            if (context == null) {
                // The row model itself does not need an Activity Context. Do not
                // drop the Settings entry just because Telegram has not published
                // its static Application Context yet; the click action resolves it
                // again when the user opens the row.
                android.util.Log.w("MorpheSettingsEntry",
                        "Settings row has no immediate Context; creating it with extension resources");
            }
            int rowKind = ((Number) rowTypeField.get(template)).intValue();
            int icon = resolveSettingsIconResource(context, ((Number) iconField.get(template)).intValue());
            Constructor<?> constructor = rowType.getDeclaredConstructor(int.class, String.class, String.class, int.class, Runnable.class);
            constructor.setAccessible(true);
            Object morpheRow = constructor.newInstance(rowKind, SETTINGS_TITLE, SETTINGS_SUBTITLE, icon,
                    new SettingsAction(parentFragment, context));
            // The adapter rebuild (Lkn8.J / Lln8.K / Lun8.K) assigns its native row position/ID after this array is returned.
            Object expanded = Array.newInstance(rowType, count + 1);
            System.arraycopy(rows, 0, expanded, 0, count);
            Array.set(expanded, count, morpheRow);
            android.util.Log.i("MorpheSettingsEntry",
                     "Appended Morphe Settings row to Telegram Settings model; rows " + count + " -> " + (count + 1));
            return expanded;
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry", "Could not append Telegram Settings row", error);
            return rows;
        }
    }

    /**
     * Synchronizes the source row array c with the visible adapter list w after the
     * Telegram 13.4.4 K() rebuild, while retaining the 13.4.3 legacy adapter fallback.
     * The inherited f()V dispatches the Observable update notification.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void appendAndroidSettingsAdapterItem(Object adapter) {
        if (adapter == null) return;
        try {
            Field rowsField = findField(adapter.getClass(), "w");
            Field sourceField = findField(adapter.getClass(), "c");
            Field contextField = findField(adapter.getClass(), "h");
            if (rowsField == null || !(rowsField.get(adapter) instanceof ArrayList)) {
                throw new IllegalStateException("Android Settings adapter display list Lkn8.w is unavailable");
            }
            ArrayList rows = (ArrayList) rowsField.get(adapter);
            Object source = sourceField == null ? null : sourceField.get(adapter);
            Object sourceMorpheRow = null;
            if (source != null && source.getClass().isArray()) {
                int sourceLength = Array.getLength(source);
                for (int i = 0; i < sourceLength; i++) {
                    Object sourceRow = Array.get(source, i);
                    if (sourceRow == null) continue;
                    Field sourceTitle = findField(sourceRow.getClass(), "a");
                    if (sourceTitle != null && sourceTitle.get(sourceRow) instanceof CharSequence &&
                            SETTINGS_TITLE.contentEquals((CharSequence) sourceTitle.get(sourceRow))) {
                        sourceMorpheRow = sourceRow;
                        break;
                    }
                }
            }

            // 13.4.4's K() rebuild hook runs after c has been populated and w rebuilt.
            // Reuse the exact row object from c instead of creating a second row.
            if (sourceMorpheRow != null) {
                for (Object row : rows) {
                    if (row == null) continue;
                    Field title = findField(row.getClass(), "a");
                    if (title != null && title.get(row) instanceof CharSequence &&
                            SETTINGS_TITLE.contentEquals((CharSequence) title.get(row))) {
                        android.util.Log.i("MorpheSettingsEntry",
                                "Morphe Settings already exists in Android adapter display list");
                        return;
                    }
                }
                if (rows.isEmpty()) {
                    android.util.Log.i("MorpheSettingsEntry",
                            "Settings adapter w is empty after rebuild; retaining complete source array c");
                    return;
                }
                int oldSize = rows.size();
                rows.add(sourceMorpheRow);
                try {
                    Method notifyObservers = adapter.getClass().getMethod("f");
                    if (notifyObservers.getParameterTypes().length != 0 ||
                            notifyObservers.getReturnType() != Void.TYPE) {
                        throw new NoSuchMethodException("Telegram Settings adapter observer method f()V changed");
                    }
                    notifyObservers.invoke(adapter);
                } catch (NoSuchMethodException ignored) {
                    // Some legacy adapter subclasses notify from their caller.
                }
                android.util.Log.i("MorpheSettingsEntry",
                        "Reused Morphe source row in rebuilt Android adapter list; rows " +
                                oldSize + " -> " + rows.size());
                return;
            }

            // A row-array hook may already have appended Morphe to source field c.
            // In that case do NOT append a second copy to adapter field w: Telegram's
            // b()I prefers a non-empty w list, so changing an empty w into a one-item
            // list collapses the entire Settings screen to a single row.
            if (source != null && source.getClass().isArray()) {
                int sourceLength = Array.getLength(source);
                for (int i = 0; i < sourceLength; i++) {
                    Object sourceRow = Array.get(source, i);
                    if (sourceRow == null) continue;
                    Field sourceTitle = findField(sourceRow.getClass(), "a");
                    if (sourceTitle != null && sourceTitle.get(sourceRow) instanceof CharSequence &&
                            SETTINGS_TITLE.contentEquals((CharSequence) sourceTitle.get(sourceRow))) {
                        android.util.Log.i("MorpheSettingsEntry",
                                "Morphe Settings already exists in source row array; skipping legacy adapter-list injection");
                        return;
                    }
                }
            }

            Object template = null;
            Object firstUsableRow = null;

            for (Object row : rows) {
                if (row == null) continue;
                Field title = findField(row.getClass(), "a");
                if (title != null && title.get(row) instanceof CharSequence &&
                        SETTINGS_TITLE.contentEquals((CharSequence) title.get(row))) {
                    android.util.Log.i("MorpheSettingsEntry", "Morphe Settings already exists in Android adapter list");
                    return;
                }
                Field callback = findField(row.getClass(), "b");
                Field titleField = findField(row.getClass(), "a");
                if (firstUsableRow == null && titleField != null &&
                        titleField.get(row) instanceof CharSequence &&
                        ((CharSequence) titleField.get(row)).length() > 0) {
                    firstUsableRow = row;
                }
                if (template == null && titleField != null && titleField.get(row) instanceof CharSequence &&
                        ((CharSequence) titleField.get(row)).length() > 0 &&
                        callback != null && callback.get(row) instanceof Runnable) {
                    template = row;
                }
            }

            if (source != null && source.getClass().isArray()) {
                int length = Array.getLength(source);
                for (int i = 0; i < length; i++) {
                    Object row = Array.get(source, i);
                    if (row == null) continue;
                    Field title = findField(row.getClass(), "a");
                    Field callback = findField(row.getClass(), "b");
                    if (firstUsableRow == null && title != null && title.get(row) instanceof CharSequence &&
                            ((CharSequence) title.get(row)).length() > 0) {
                        firstUsableRow = row;
                    }
                    if (template == null && title != null && title.get(row) instanceof CharSequence &&
                            ((CharSequence) title.get(row)).length() > 0 &&
                            callback != null && callback.get(row) instanceof Runnable) {
                        template = row;
                    }
                }
            }

            // The new Morphe row receives its own SettingsAction callback, so the
            // template only needs to supply Telegram's row kind/icon layout values.
            // Fall back to any populated native row when this build leaves its
            // existing Runnable callback field null or stores callbacks elsewhere.
            if (template == null) template = firstUsableRow;
            if (template == null) {
                throw new IllegalStateException("Android Settings adapter has no usable native row template");
            }
            Class<?> rowType = template.getClass();
            Field rowKindField = findField(rowType, "f");
            Field iconField = findField(rowType, "e");
            if (rowKindField == null || iconField == null) {
                throw new NoSuchFieldException("Android Settings row type/icon fields");
            }

            Context context = contextField != null && contextField.get(adapter) instanceof Context
                    ? (Context) contextField.get(adapter)
                    : resolveTelegramApplicationContext(adapter);
            if (context == null) {
                throw new IllegalStateException("Android Settings adapter has no Telegram Context");
            }

            int rowKind = ((Number) rowKindField.get(template)).intValue();
            int icon = resolveSettingsIconResource(context, ((Number) iconField.get(template)).intValue());
            Constructor<?> constructor = rowType.getDeclaredConstructor(
                    int.class, String.class, String.class, int.class, Runnable.class);
            constructor.setAccessible(true);
            Object morpheRow = constructor.newInstance(rowKind, SETTINGS_TITLE, SETTINGS_SUBTITLE,
                    icon, new SettingsAction(adapter, context));
            rows.add(morpheRow);
            // Telegram 13.4.4's obfuscated Settings adapter is not a
            // RecyclerView.Adapter: its inherited public f()V dispatches the
            // android.database.Observable change notification (Lg29.f on Android,
            // Lr29.f on Web). notifyDataSetChanged() does not exist on this class.
            // Calling f() is required after mutating w or the row can remain invisible.
            Method notifyObservers = adapter.getClass().getMethod("f");
            if (notifyObservers.getParameterTypes().length != 0 ||
                    notifyObservers.getReturnType() != Void.TYPE) {
                throw new NoSuchMethodException("Telegram Settings adapter observer method f()V changed");
            }
            notifyObservers.invoke(adapter);
            int itemCount = -1;
            try {
                Method getItemCount = adapter.getClass().getMethod("getItemCount");
                Object value = getItemCount.invoke(adapter);
                if (value instanceof Number) itemCount = ((Number) value).intValue();
            } catch (Throwable ignored) { }
            int sourceCount = source != null && source.getClass().isArray()
                    ? Array.getLength(source) : -1;
            android.util.Log.i("MorpheSettingsEntry",
                    "Appended Morphe Settings to Android adapter display list; adapter=" +
                            adapter.getClass().getName() + ", sourceRows=" + sourceCount +
                            ", rows " + (rows.size() - 1) + " -> " + rows.size() +
                            ", adapterItemCount=" + itemCount);
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry",
                    "Could not append Morphe Settings to Android adapter display list", error);
        }
    }

    /** Appends a native Lg2c row to Telegram 13.4.3 Web's Settings fragment list. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void appendWebSettingsRow(Object parentFragment, ArrayList rows) {
        if (rows == null) return;
        try {
            // Keep Web's Fragment Activity when available, but don't make row
            // visibility depend on getParentActivity() being present.
            Context context = resolveHostContext(parentFragment,
                    resolveTelegramApplicationContext(parentFragment));
            if (context == null) {
                android.util.Log.e("MorpheSettingsEntry", "No Telegram Context available for Web Settings row");
                return;
            }
            ClassLoader loader = parentFragment != null
                    ? parentFragment.getClass().getClassLoader() : context.getClassLoader();
            Class<?> rowType = Class.forName("g2c", false, loader);
            Class<?> factoryClass = Class.forName("f6a", false, loader);
            Field titleField = findField(rowType, "m");
            Field rendererTypeField = findField(rowType, "A");
            Field iconStyleField = findField(rowType, "k");
            Field colorField = findField(rowType, "C");
            if (titleField == null || rendererTypeField == null || iconStyleField == null || colorField == null)
                throw new NoSuchFieldException("Telegram 13.4.3 Web Settings row model fields");
            for (Object row : rows) {
                if (!rowType.isInstance(row)) continue;
                Object title = titleField.get(row);
                if (title instanceof CharSequence && SETTINGS_TITLE.contentEquals((CharSequence) title)) return;
            }

            Method factory = factoryClass.getDeclaredMethod("i", int.class, int.class, int.class, int.class,
                    CharSequence.class, CharSequence.class, CharSequence.class);
            factory.setAccessible(true);
            // Lf6a.i selects the native Lf6a renderer through Lg2c's renderer map.
            // The reserved d value is intercepted by the click hook; C/k are copied
            // from an existing row using the same renderer to preserve native styling.
            Object morpheRow = factory.invoke(null, SETTINGS_ROW_ID, 0, 0, 0,
                    SETTINGS_TITLE, SETTINGS_SUBTITLE, null);
            if (morpheRow == null || !rowType.isInstance(morpheRow))
                throw new IllegalStateException("Unexpected Web Settings row model");
            int rendererType = ((Number) rendererTypeField.get(morpheRow)).intValue();
            for (Object row : rows) {
                if (!rowType.isInstance(row)) continue;
                if (((Number) rendererTypeField.get(row)).intValue() != rendererType) continue;
                iconStyleField.setInt(morpheRow, iconStyleField.getInt(row));
                colorField.setLong(morpheRow, colorField.getLong(row));
                break;
            }
            rows.add(morpheRow);
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry", "Could not append Web Settings row", error);
        }
    }

    /** Opens Morphe Settings for the Web Settings-list click hook. */
    public static void openSettings(Object parentFragment) {
        Context context = resolveHostContext(parentFragment,
                resolveTelegramApplicationContext(parentFragment));
        if (context == null) {
            android.util.Log.e("MorpheSettingsEntry", "No Activity context for Morphe Settings");
            return;
        }
        launchSettings(context);
    }

    /** Returns the bundled Morphe mark resource for the Web row's ImageView. */
    public static int getSettingsIconResourceId(View imageView) {
        Context context = imageView == null ? null : imageView.getContext();
        return resolveSettingsIconResource(context, android.R.drawable.ic_menu_manage);
    }

    /**
     * Replaces only the icon for the Morphe Settings row. The Web binder's title
     * register is still live immediately after its native ImageView.setImageResource
     * call; using that CharSequence avoids rereading the row model from a register
     * Telegram has already reused as a CharSequence.
     */
    public static void applyWebSettingsIconIfMorphe(View imageView, CharSequence rowTitle) {
        if (!(imageView instanceof ImageView) || rowTitle == null ||
                !SETTINGS_TITLE.contentEquals(rowTitle)) return;
        ((ImageView) imageView).setImageResource(getSettingsIconResourceId(imageView));
    }

    private static int resolveSettingsIconResource(Context context, int fallback) {
        // Resolve the extension-owned drawable through its generated R class first.
        // Looking it up under Telegram's package name can return 0 when the extension
        // namespace differs, silently falling back to Telegram's original Settings icon.
        try {
            int resource = app.template.extension.R.drawable.morphe_settings_icon;
            if (resource != 0) return resource;
        } catch (Throwable ignored) { }
        if (context != null) {
            int resource = context.getResources().getIdentifier(
                    "morphe_settings_icon", "drawable", "app.template.extension");
            if (resource != 0) return resource;
        }
        return fallback != 0 ? fallback : android.R.drawable.ic_menu_manage;
    }

    private static void launchSettings(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(context, MorpheSettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable error) {
            android.util.Log.e("MorpheSettingsEntry", "Could not launch Morphe Settings", error);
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

    /** Marker for the Web row and Runnable callback for Android's native row model. */
    public static final class SettingsAction implements Runnable {
        private final Object parentFragment;
        private final Context fallbackContext;
        public SettingsAction(Object parentFragment, Context fallbackContext) {
            this.parentFragment = parentFragment;
            this.fallbackContext = fallbackContext;
        }
        @Override public void run() {
            launchSettings(resolveHostContext(parentFragment, fallbackContext));
        }
    }

    /**
     * Resolves the current Telegram application's Context without assuming that
     * the Settings row builder receives a Fragment. In 13.4.3 both APK variants
     * use Application class org.telegram.messenger.a with static Context field b;
     * the named ApplicationLoader field is retained only for older row builders.
     */
    private static Context resolveTelegramApplicationContext(Object anchor) {
        // Prefer the exact Application context passed to MorpheForwardingRuntime at
        // startup; fall back to Telegram's version-specific static ApplicationLoader field.
        Context runtimeContext = MorpheForwardingRuntime.getApplicationContext();
        if (runtimeContext != null) return runtimeContext;
        ClassLoader loader = anchor != null ? anchor.getClass().getClassLoader()
                : MorpheSettingsEntry.class.getClassLoader();
        String[][] candidates = new String[][] {
                {"org.telegram.messenger.a", "b"},
                {"org.telegram.messenger.ApplicationLoader", "applicationContext"}
        };
        for (String[] candidate : candidates) {
            try {
                Class<?> applicationClass = Class.forName(candidate[0], false, loader);
                Field contextField = findField(applicationClass, candidate[1]);
                if (contextField == null ||
                        !java.lang.reflect.Modifier.isStatic(contextField.getModifiers()) ||
                        !Context.class.isAssignableFrom(contextField.getType())) {
                    continue;
                }
                Object value = contextField.get(null);
                if (value instanceof Context) return (Context) value;
            } catch (Throwable ignored) { }
        }
        return null;
    }

    private static Context resolveHostContext(Object parentFragment, Context fallbackContext) {
        if (parentFragment instanceof Context) return (Context) parentFragment;
        if (parentFragment instanceof View) return ((View) parentFragment).getContext();
        if (parentFragment != null) {
            // Settings row builders can receive Telegram's ActionBar/theme object
            // rather than a Fragment. Try its Context accessor before the older
            // Fragment.getParentActivity() path.
            try {
                java.lang.reflect.Method getContext = parentFragment.getClass().getMethod("getContext");
                Object context = getContext.invoke(parentFragment);
                if (context instanceof Context) return (Context) context;
            } catch (Throwable ignored) { }
            try {
                java.lang.reflect.Method getParentActivity = parentFragment.getClass().getMethod("getParentActivity");
                Object activity = getParentActivity.invoke(parentFragment);
                if (activity instanceof Context) return (Context) activity;
            } catch (Throwable ignored) { }
        }
        return fallbackContext;
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static int themeColor(Context context, int attribute, int fallback) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attribute, value, true)) {
            if (value.resourceId != 0) {
                try { return context.getResources().getColor(value.resourceId); }
                catch (Throwable ignored) { }
            }
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
        }
        return fallback;
    }

    private static boolean isColorDark(int color) {
        double luminance = 0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color);
        return luminance < 145.0;
    }

    private static int blend(int from, int to, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return Color.rgb(
                Math.round(Color.red(from) * (1f - t) + Color.red(to) * t),
                Math.round(Color.green(from) * (1f - t) + Color.green(to) * t),
                Math.round(Color.blue(from) * (1f - t) + Color.blue(to) * t));
    }

    private static android.graphics.drawable.Drawable createCardBackground(Context context) {
        // Match Telegram's Help card: white rounded surface on the Settings page background.
        GradientDrawable shape = new GradientDrawable();
        int background = themeColor(context, android.R.attr.colorBackground, 0xfff1f1f3);
        boolean dark = isColorDark(background);
        shape.setColor(dark ? blend(background, Color.WHITE, 0.085f) : Color.WHITE);
        shape.setCornerRadius(dp(context, 24));
        return shape;
    }

    private static android.graphics.drawable.Drawable selectableBackground(Context context) {
        TypedArray array = context.obtainStyledAttributes(
                new int[]{android.R.attr.selectableItemBackground});
        try {
            int resource = array.getResourceId(0, 0);
            return resource != 0 ? context.getDrawable(resource) : new GradientDrawable();
        } catch (Throwable ignored) {
            return new GradientDrawable();
        } finally {
            array.recycle();
        }
    }
}
