package com.shift2.recomp;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The look that every screen shares, after the game's menus and measured from them: night black, smoked glass with a thin
 * light edge, tall narrow letters, and a flat amber bar with black letters for what is chosen. Nothing here is the game's art.
 */
final class Ui {
    /** What is chosen, and the darker field at its left end. */
    static final int AMBER = 0xFFFECD28;
    static final int AMBER_DEEP = 0xFFD9A511;
    /** Letters on amber. */
    static final int INK = 0xFF0A0B0C;
    /** The rear lights of a car. */
    static final int RED = 0xFFFF5A44;
    static final int WHITE = 0xFFFFFFFF;
    static final int TEXT = 0xFFDFE3E5;
    static final int QUIET = 0xFFA9B0B4;
    static final int WARNING = 0xFFFF9A7A;
    /** The thin light edge of a pane. */
    static final int EDGE = 0xFF4C555B;

    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private Ui() {
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, CharSequence what, float size, int color) {
        TextView view = new TextView(context);
        view.setText(what);
        // The letters are narrow, so they may stand a little taller.
        view.setTextSize(size * 1.1f);
        view.setTextColor(color);
        view.setTypeface(words(context));
        // Saira has much air above and below its letters.
        view.setIncludeFontPadding(false);
        view.setLineSpacing(0, 0.88f);
        return view;
    }

    /** A small amber line over a group or a step. */
    static TextView label(Context context, CharSequence what) {
        TextView view = text(context, what, 13, AMBER);
        view.setTypeface(narrow(context));
        view.setLetterSpacing(0.05f);
        view.setAllCaps(true);
        return view;
    }

    static TextView heading(Context context, CharSequence what) {
        TextView view = text(context, what, 34, WHITE);
        view.setTypeface(tall(context));
        view.setAllCaps(true);
        view.setLetterSpacing(0.02f);
        view.setAccessibilityHeading(true);
        return view;
    }

    static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    static LinearLayout row(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    /** A row of words of which one is chosen, by its place. Returns what shows again which one that is. */
    static Runnable choices(Context context, LinearLayout row, String[] names, java.util.function.IntSupplier current, java.util.function.IntConsumer choose) {
        Button[] buttons = new Button[names.length];
        Runnable mark = () -> {
            for (int i = 0; i < buttons.length; i++) {
                boolean chosen = i == current.getAsInt();
                buttons[i].setText((chosen ? "✓ " : "") + names[i]);
                choose(buttons[i], chosen);
            }
        };
        for (int i = 0; i < buttons.length; i++) {
            int at = i;
            buttons[i] = secondary(context, "", () -> {
                choose.accept(at);
                mark.run();
            });
            LinearLayout.LayoutParams part = new LinearLayout.LayoutParams(0, WRAP, 1);
            part.setMarginStart(i == 0 ? 0 : dp(context, 8));
            row.addView(buttons[i], part);
        }
        mark.run();
        return mark;
    }

    static LinearLayout.LayoutParams wide(Context context, float top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        params.topMargin = dp(context, top);
        return params;
    }

    /** One answer to a question: its words and what it does, or null for nothing. */
    static final class Answer {
        private final String words;
        private final Runnable action;

        Answer(String words, Runnable action) {
            this.words = words;
            this.action = action;
        }
    }

    /** Asks over the darkened screen, on smoked glass. The first answer is the one to expect. Back is the last one, which should do nothing. */
    static Dialog ask(Activity activity, String title, String sentence, Answer... answers) {
        return ask(activity, title, sentence, null, answers);
    }

    /** Asks for a few words. */
    static void askWords(Activity activity, String title, String sentence, String now, String take, java.util.function.Consumer<String> then) {
        android.widget.EditText line = new android.widget.EditText(activity);
        line.setText(now);
        line.setSelectAllOnFocus(true);
        line.setSingleLine(true);
        line.setTextColor(WHITE);
        line.setTextSize(18);
        line.setBackgroundTintList(ColorStateList.valueOf(AMBER));
        line.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        line.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        line.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(30)});
        line.setContentDescription(title);
        Dialog dialog = ask(activity, title, sentence, line, new Answer(take, () -> then.accept(line.getText().toString())), new Answer("Cancel", null));
        line.requestFocus();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }

    private static Dialog ask(Activity activity, String title, String sentence, View extra, Answer... answers) {
        Dialog dialog = new Dialog(activity, R.style.Question);
        LinearLayout page = column(activity);
        int side = dp(activity, 24);
        page.setPadding(side, dp(activity, 18), side, side);
        page.setBackground(new Pane(activity, 0, 0, AMBER, 0xFA1B2329, 0xFA0A1013, 0xFA070B0D));
        TextView head = heading(activity, title);
        head.setTextSize(30);
        page.addView(head);
        page.addView(text(activity, sentence, 15, TEXT), wide(activity, 8));
        if (extra != null) {
            page.addView(extra, wide(activity, 8));
        }
        Button first = null;
        for (Answer answer : answers) {
            Runnable press = () -> {
                dialog.dismiss();
                if (answer.action != null) {
                    answer.action.run();
                }
            };
            Button button = secondary(activity, answer.words, press);
            button.setPadding(dp(activity, 40), dp(activity, 4), dp(activity, 14), dp(activity, 4));
            button.setMinHeight(dp(activity, 42));
            button.setBackground(states(new Pane(activity, 0, 0, 0xFF333B41, 0xD91A2126, 0xD90B0F12), new Pane(activity, 28, AMBER_DEEP, 0xFFFFE48A, AMBER),
                    new Pane(activity, 28, 0xFFB98A08, AMBER, AMBER_DEEP)));
            page.addView(button, wide(activity, first == null ? 16 : 5));
            first = first == null ? button : first;
        }
        ScrollView scroll = new ScrollView(activity);
        scroll.setFocusable(false);
        scroll.addView(page);
        dialog.setContentView(scroll);
        dialog.setTitle(title);
        Window window = dialog.getWindow();
        window.setLayout(Math.min(dp(activity, 520), activity.getResources().getDisplayMetrics().widthPixels * 9 / 10), WRAP);
        window.setDimAmount(0.7f);
        // The bars stay hidden: a window that takes the focus would bring them back.
        window.setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        dialog.show();
        WindowInsetsController bars = window.getInsetsController();
        if (bars != null) {
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            bars.hide(WindowInsets.Type.systemBars());
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        if (first != null) {
            first.requestFocus();
        }
        return dialog;
    }

    /** A page with the bar at its foot that says what the buttons do. */
    static Backdrop showPage(Activity activity, View content) {
        LinearLayout screen = column(activity);
        screen.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1));
        LinearLayout bar = row(activity);
        int side = dp(activity, 32);
        bar.setPadding(side, 0, side, 0);
        bar.setBackground(new Pane(activity, 0, 0, 0xFF6A7075, 0xFF24282C, 0xFF111417, 0xFF030405));
        bar.addView(new View(activity), new LinearLayout.LayoutParams(0, 1, 1));
        bar.addView(hint(activity, "B", "Back", activity::onBackPressed));
        bar.addView(hint(activity, "A", "Select", null));
        screen.addView(bar, new LinearLayout.LayoutParams(MATCH, dp(activity, 34)));
        Backdrop backdrop = new Backdrop(activity, false);
        backdrop.addView(screen, MATCH, MATCH);
        backdrop.foot = bar;
        show(activity, backdrop);
        return backdrop;
    }

    /** A controller's button and what it does. One with an action can be touched too, and is nothing for the controller's cross. */
    static View hint(Context context, String button, String does, Runnable action) {
        LinearLayout row = row(context);
        row.setPadding(dp(context, 18), 0, 0, 0);
        TextView letter = text(context, button, 12, INK);
        letter.setTypeface(wordsBold(context));
        letter.setGravity(Gravity.CENTER);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(button.equals("A") ? AMBER : 0xFFC9CED1);
        letter.setBackground(dot);
        row.addView(letter, new LinearLayout.LayoutParams(dp(context, 20), dp(context, 20)));
        TextView words = text(context, does, 17, WHITE);
        words.setAllCaps(true);
        words.setTypeface(narrow(context));
        words.setPadding(dp(context, 7), 0, 0, 0);
        row.addView(words, new LinearLayout.LayoutParams(WRAP, WRAP));
        if (action != null) {
            row.setMinimumHeight(dp(context, 34));
            row.setOnClickListener(view -> action.run());
            row.setFocusable(false);
        }
        return row;
    }

    /** The letters are Saira in its narrow cuts, near to those of the game's menus and free to use. */
    static Typeface words(Context context) {
        return context.getResources().getFont(R.font.words);
    }

    static Typeface wordsBold(Context context) {
        return context.getResources().getFont(R.font.words_bold);
    }

    static Typeface narrow(Context context) {
        return context.getResources().getFont(R.font.narrow);
    }

    static Typeface tall(Context context) {
        return context.getResources().getFont(R.font.tall);
    }

    /** The one large button of a screen: amber at its end always, amber as a whole when it is chosen. */
    static Button primary(Context context, CharSequence what, Runnable action) {
        Button button = button(context, what, action);
        button.setTextColor(on(AMBER));
        button.setTextSize(30);
        button.setTypeface(tall(context));
        button.setLetterSpacing(0.03f);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setPadding(dp(context, 76), 0, dp(context, 14), 0);
        button.setMinHeight(dp(context, 62));
        button.setBackground(states(new Pane(context, 58, AMBER, EDGE, 0xF02A3036, 0xF00D1114), new Pane(context, 58, AMBER_DEEP, 0xFFFFE48A, AMBER),
                new Pane(context, 58, 0xFFB98A08, AMBER, AMBER_DEEP)));
        return button;
    }

    /** Another way on. */
    static Button secondary(Context context, CharSequence what, Runnable action) {
        Button button = button(context, what, action);
        button.setTextColor(on(WHITE));
        button.setTextSize(18);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setPadding(dp(context, 76), dp(context, 6), dp(context, 14), dp(context, 6));
        button.setMinHeight(dp(context, 46));
        button.setBackground(states(new Pane(context, 0, 0, 0xFF333B41, 0xD91A2126, 0xD90B0F12), new Pane(context, 58, AMBER_DEEP, 0xFFFFE48A, AMBER),
                new Pane(context, 58, 0xFFB98A08, AMBER, AMBER_DEEP)));
        return button;
    }

    /** Shows whether this button of several is the one that counts: amber letters and a line below, as on the game's tabs. */
    static void choose(Button button, boolean chosen) {
        Context context = button.getContext();
        button.setTextColor(on(chosen ? AMBER : TEXT));
        button.setTypeface(chosen ? wordsBold(context) : words(context));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 12), dp(context, 6), dp(context, 12), dp(context, 6));
        Pane plain = new Pane(context, 0, 0, chosen ? 0xFF7A848A : 0xFF333B41, chosen ? 0xF030383E : 0xD91A2126, chosen ? 0xF0161C20 : 0xD90B0F12);
        plain.foot = chosen ? AMBER : 0;
        button.setBackground(states(plain, new Pane(context, 0, 0, 0xFFFFE48A, AMBER), new Pane(context, 0, 0, AMBER, AMBER_DEEP)));
    }

    /** One line of the menu. The chosen one is amber. */
    static Button entry(Context context, CharSequence what, Runnable action) {
        Button button = button(context, what, action);
        button.setTextColor(on(WHITE));
        button.setTextSize(18);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setPadding(dp(context, 36), 0, dp(context, 10), 0);
        button.setMinHeight(dp(context, 34));
        button.setBackground(states(new Pane(context, 0, 0, 0, 0x8C0A0E11), new Pane(context, 26, AMBER_DEEP, 0xFFFFE48A, AMBER), new Pane(context, 26, 0xFFB98A08, AMBER, AMBER_DEEP)));
        return button;
    }

    /** Behind one line of the game's menu: amber for the chosen one. */
    static Drawable line(Context context) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, new Pane(context, 0, 0, AMBER, AMBER_DEEP));
        states.addState(new int[] {android.R.attr.state_selected}, new Pane(context, 0, 0, 0xFFFFE48A, AMBER));
        states.addState(new int[] {}, new Pane(context, 0, 0, 0, 0x5C0A0E11));
        return states;
    }

    /** Smoked glass. */
    static Drawable card(Context context) {
        return new Pane(context, 0, 0, EDGE, 0xE61B2329, 0xE60A1013, 0xE6070B0D);
    }

    private static ColorStateList on(int plain) {
        int[][] when = {{android.R.attr.state_pressed}, {android.R.attr.state_focused}, {}};
        return new ColorStateList(when, new int[] {INK, INK, plain});
    }

    /** A flat pane with a thin light upper edge. It may have a field with an arrow at its left end, and a line at its foot. */
    private static final class Pane extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrow = new Path();
        private final float field;
        private final float thin;
        private final int fieldColor;
        private final int edge;
        private final int[] colors;
        private Shader shader;
        private int foot;

        Pane(Context context, float field, int fieldColor, int edge, int... colors) {
            this.field = dp(context, field);
            this.thin = Math.max(1, dp(context, 1));
            this.fieldColor = fieldColor;
            this.edge = edge;
            this.colors = colors;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            shader = colors.length < 2 ? null : new LinearGradient(0, bounds.top, 0, bounds.bottom, colors, null, Shader.TileMode.CLAMP);
            float x = bounds.left + field / 2;
            float y = bounds.exactCenterY();
            float size = Math.min(field, bounds.height()) * 0.21f;
            arrow.reset();
            arrow.moveTo(x - size * 0.75f, y - size);
            arrow.lineTo(x + size, y);
            arrow.lineTo(x - size * 0.75f, y + size);
            arrow.close();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect at = getBounds();
            paint.setColor(colors.length < 2 ? colors[0] : 0xFF000000);
            paint.setShader(shader);
            canvas.drawRect(at, paint);
            paint.setShader(null);
            if (field > 0) {
                paint.setColor(fieldColor);
                canvas.drawRect(at.left, at.top, at.left + field, at.bottom, paint);
                paint.setColor(INK);
                canvas.drawPath(arrow, paint);
            }
            if (edge != 0) {
                paint.setColor(edge);
                canvas.drawRect(at.left, at.top, at.right, at.top + thin, paint);
            }
            if (foot != 0) {
                paint.setColor(foot);
                canvas.drawRect(at.left, at.bottom - 3 * thin, at.right, at.bottom, paint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static Button button(Context context, CharSequence what, Runnable action) {
        Button button = new Button(context);
        button.setText(what);
        button.setTypeface(wordsBold(context));
        button.setIncludeFontPadding(false);
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        // The app's own click instead of the system's.
        button.setSoundEffectsEnabled(false);
        button.setOnClickListener(view -> {
            Clicks.press(context);
            action.run();
        });
        return button;
    }

    private static Drawable states(Drawable plain, Drawable focused, Drawable pressed) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, pressed);
        states.addState(new int[] {android.R.attr.state_focused}, focused);
        states.addState(new int[] {}, plain);
        return states;
    }

    /** The whole screen, with the bars hidden and nothing under a camera hole. */
    static void show(Activity activity, View content) {
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets cut = insets.getInsets(WindowInsets.Type.displayCutout());
            view.setPadding(cut.left, cut.top, cut.right, cut.bottom);
            return insets;
        });
        activity.setContentView(content);
        Clicks.prepare(activity);
        content.getViewTreeObserver().addOnGlobalFocusChangeListener((from, to) -> {
            if (from != null && to != null && !content.isInTouchMode() && from.isAttachedToWindow()) {
                Clicks.tick(activity);
            }
        });
        activity.getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController bars = activity.getWindow().getInsetsController();
        if (bars != null) {
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            bars.hide(WindowInsets.Type.systemBars());
        }
    }

    static android.widget.Switch toggle(Context context, String name, boolean on) {
        android.widget.Switch view = new android.widget.Switch(context);
        view.setText(name);
        view.setTextSize(18);
        view.setTextColor(WHITE);
        view.setMinHeight(dp(context, 44));
        int[][] states = {{android.R.attr.state_checked}, {}};
        view.setThumbTintList(new android.content.res.ColorStateList(states, new int[] {AMBER, 0xFFB9BDC4}));
        view.setTrackTintList(new android.content.res.ColorStateList(states, new int[] {0xFF8A6B0C, 0xFF3A4046}));
        view.setChecked(on);
        return view;
    }
}
