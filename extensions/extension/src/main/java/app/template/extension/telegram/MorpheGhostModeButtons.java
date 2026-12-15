package app.template.extension.telegram;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Optional Telegram chat-list action-bar controls for Ghost Mode.
 *
 * The Kotlin patch calls only the attach method corresponding to the selected Manager button
 * patch. No Morphe Settings classes, preferences, or lifecycle hooks are used here.
 */
public final class MorpheGhostModeButtons {
    private static final String GHOST_TAG = "morphe.ghost.button";
    private static final String READS_TAG = "morphe.reads.button";
    private static final int BUTTON_WIDTH_DP = 48;

    private MorpheGhostModeButtons() { }

    public static void attachGhost(View bar) {
        attach(bar, true);
    }

    public static void attachReads(View bar) {
        attach(bar, false);
    }

    private static void attach(View bar, boolean ghost) {
        if (!(bar instanceof ViewGroup)) return;
        try {
            bar.post(() -> place((ViewGroup) bar, ghost));
        } catch (Throwable ignored) {
            // A toolbar recreation must never interfere with Telegram's own action bar.
        }
    }

    private static void place(ViewGroup bar, boolean ghost) {
        try {
            LinearLayout menu = findMenu(bar);
            if (menu == null) return;
            String tag = ghost ? GHOST_TAG : READS_TAG;
            if (findButton(menu, tag) != null) return;

            int first = firstButton(menu);
            TextView preceding = findButton(menu, ghost ? READS_TAG : GHOST_TAG);
            int index = ghost ? first : (preceding == null ? first : menu.indexOfChild(preceding) + 1);
            View neighbor = index < menu.getChildCount() ? menu.getChildAt(index) : null;
            int width = neighbor != null && neighbor.getLayoutParams() != null &&
                    neighbor.getLayoutParams().width > 0
                    ? neighbor.getLayoutParams().width : dp(menu.getContext(), BUTTON_WIDTH_DP);

            TextView button = createButton(menu.getContext(), ghost);
            button.setTag(tag);
            menu.addView(button, index,
                    new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT));
            watchVisibility(button, menu, ghost);
        } catch (Throwable ignored) {
            // Fail closed: keep Telegram's toolbar intact if its internal hierarchy changes.
        }
    }

    private static LinearLayout findMenu(ViewGroup bar) {
        LinearLayout found = null;
        for (int i = 0; i < bar.getChildCount(); i++) {
            View child = bar.getChildAt(i);
            if (!(child instanceof LinearLayout) ||
                    child.getClass().getSuperclass() != LinearLayout.class) continue;
            if (found != null) return null;
            found = (LinearLayout) child;
        }
        return found;
    }

    private static TextView findButton(ViewGroup menu, String tag) {
        for (int i = 0; i < menu.getChildCount(); i++) {
            View child = menu.getChildAt(i);
            if (child instanceof TextView && tag.equals(child.getTag())) return (TextView) child;
        }
        return null;
    }

    private static int firstButton(LinearLayout menu) {
        int index = 0;
        while (index < menu.getChildCount()) {
            View child = menu.getChildAt(index);
            ViewGroup.LayoutParams params = child.getLayoutParams();
            if (!(params instanceof LinearLayout.LayoutParams) ||
                    ((LinearLayout.LayoutParams) params).weight <= 0f) break;
            index++;
        }
        return index;
    }

    private static TextView createButton(Context context, boolean ghost) {
        TextView button = new TextView(context);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, ghost ? 21f : 19f);
        button.setTextColor(resolveActionBarTextColor(context));
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x26808080), null, null));
        button.setContentDescription(ghost ? "Ghost Mode" : "Send read receipts");
        button.setFocusable(true);
        button.setClickable(true);
        button.setOnClickListener(view -> {
            if (ghost) {
                boolean enabled = !MorpheGhostModeRuntime.isGhostModeEnabled();
                if (!MorpheGhostModeRuntime.setGhostModeEnabled(enabled)) {
                    Toast.makeText(context, "Could not save Ghost Mode state", Toast.LENGTH_SHORT).show();
                    return;
                }
                button.setText(enabled ? "👻" : "◌");
                button.setContentDescription(enabled ? "Ghost Mode on" : "Ghost Mode off");
                Toast.makeText(context, enabled ? "Ghost Mode on" : "Ghost Mode off",
                        Toast.LENGTH_SHORT).show();
            } else {
                int result = MorpheGhostModeRuntime.releaseHeldReadReceipts();
                String message = result < 0 ? "Could not send all held read receipts"
                        : result == 0 ? "No read receipts waiting" : "Read receipts sent";
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
            }
        });
        if (ghost) {
            button.setText(MorpheGhostModeRuntime.isGhostModeEnabled() ? "👻" : "◌");
        } else {
            button.setText("✓✓");
        }
        button.setOnLongClickListener(view -> {
            Toast.makeText(context, ghost ? "Toggle Ghost Mode" : "Send held read receipts",
                    Toast.LENGTH_SHORT).show();
            return true;
        });
        return button;
    }

    private static void watchVisibility(TextView button, LinearLayout menu, boolean ghost) {
        final ViewTreeObserver.OnPreDrawListener listener = () -> {
            boolean shown = !isSearching(menu) &&
                    (ghost || MorpheGhostModeRuntime.isGhostModeEnabled());
            int visibility = shown ? View.VISIBLE : View.GONE;
            if (button.getVisibility() != visibility) button.setVisibility(visibility);
            return true;
        };
        button.getViewTreeObserver().addOnPreDrawListener(listener);
        button.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                ViewTreeObserver observer = button.getViewTreeObserver();
                if (observer.isAlive()) observer.addOnPreDrawListener(listener);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                ViewTreeObserver observer = button.getViewTreeObserver();
                if (observer.isAlive()) observer.removeOnPreDrawListener(listener);
            }
        });
    }

    private static boolean isSearching(ViewGroup menu) {
        if (menu == null) return false;
        for (int i = 0; i < menu.getChildCount(); i++) {
            View child = menu.getChildAt(i);
            ViewGroup.LayoutParams params = child.getLayoutParams();
            if (params instanceof LinearLayout.LayoutParams &&
                    ((LinearLayout.LayoutParams) params).weight > 0f &&
                    child.getVisibility() == View.VISIBLE) return true;
        }
        return false;
    }

    private static int resolveActionBarTextColor(Context context) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.textColorPrimary, value, true)) {
            if (value.resourceId != 0) {
                try {
                    return context.getResources().getColor(value.resourceId);
                } catch (Throwable ignored) { }
            }
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
                    value.type <= TypedValue.TYPE_LAST_COLOR_INT) return value.data;
        }
        return Color.WHITE;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
