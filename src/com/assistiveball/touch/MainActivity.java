package com.assistiveball.touch;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int BG_COLOR = Color.rgb(15, 17, 21);
    private static final int CARD_COLOR = Color.rgb(25, 29, 36);
    private static final int CHIP_BG = Color.rgb(34, 40, 50);
    private static final int ACCENT_COLOR = Color.rgb(79, 140, 255);
    private static final int SUCCESS_COLOR = Color.rgb(52, 211, 153);
    private static final int WARN_COLOR = Color.rgb(251, 191, 36);
    private static final int TEXT_PRIMARY = Color.rgb(240, 243, 248);
    private static final int TEXT_SECONDARY = Color.rgb(154, 164, 178);

    private static final int[] STYLE_IDS = new int[] {
            Prefs.STYLE_CLASSIC,
            Prefs.STYLE_IPHONE,
            Prefs.STYLE_ANDROID,
            Prefs.STYLE_NEON,
            Prefs.STYLE_MINIMAL
    };

    private static final String[] STYLE_LABELS = new String[] {
            "Classic",
            "iPhone",
            "Android",
            "Neon",
            "Minimal"
    };

    private TextView statusTitle;
    private TextView statusSubtitle;
    private Button enableButton;
    private TextView opacityValueText;
    private TextView sizeValueText;
    private AssistiveBallView previewBall;

    private final List<View> styleChips = new ArrayList<>();
    private final List<View> emojiChips = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildContentView());
        updateSelectionHighlights();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshServiceStatus();
    }

    private View buildContentView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG_COLOR);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(28), pad, dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Title
        TextView title = new TextView(this);
        title.setText("Assistive Ball");
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(26);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Tap: Back   •   Double tap: Recents   •   Long press: Home");
        subtitle.setTextColor(TEXT_SECONDARY);
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams subLp = matchWrap();
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(20);
        root.addView(subtitle, subLp);

        // Status card
        LinearLayout statusCard = createCard();
        statusTitle = new TextView(this);
        statusTitle.setTextSize(16);
        statusTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        statusCard.addView(statusTitle);

        statusSubtitle = new TextView(this);
        statusSubtitle.setTextColor(TEXT_SECONDARY);
        statusSubtitle.setTextSize(13);
        LinearLayout.LayoutParams statusSubLp = matchWrap();
        statusSubLp.topMargin = dp(4);
        statusSubLp.bottomMargin = dp(14);
        statusCard.addView(statusSubtitle, statusSubLp);

        enableButton = createAccentButton("Enable Accessibility Service");
        enableButton.setOnClickListener(v -> openAccessibilitySettings());
        statusCard.addView(enableButton, matchWrap());

        addCardToRoot(root, statusCard);

        // Live preview card
        LinearLayout previewCard = createCard();
        previewCard.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView previewLabel = new TextView(this);
        previewLabel.setText("Live Preview");
        previewLabel.setTextColor(TEXT_SECONDARY);
        previewLabel.setTextSize(12);
        previewCard.addView(previewLabel);

        LinearLayout previewBox = new LinearLayout(this);
        previewBox.setGravity(Gravity.CENTER);
        previewBall = new AssistiveBallView(this);
        int initialSizePx = dp(Prefs.getSizeDp(this));
        previewBall.setStyle(Prefs.getStyle(this));
        previewBall.setEmoji(Prefs.getEmoji(this));
        previewBall.setIdleOpacityPercent(Prefs.getOpacity(this));
        previewBox.addView(previewBall, new LinearLayout.LayoutParams(initialSizePx, initialSizePx));
        LinearLayout.LayoutParams boxLp = matchWrap();
        boxLp.height = dp(112);
        previewCard.addView(previewBox, boxLp);

        addCardToRoot(root, previewCard);

        // Style picker card
        LinearLayout styleCard = createCard();

        TextView styleHeading = new TextView(this);
        styleHeading.setText("Ball Style");
        styleHeading.setTextColor(TEXT_PRIMARY);
        styleHeading.setTextSize(15);
        styleHeading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        styleCard.addView(styleHeading);

        HorizontalScrollView styleScroll = new HorizontalScrollView(this);
        styleScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setPadding(0, dp(12), 0, dp(6));

        for (int i = 0; i < STYLE_IDS.length; i++) {
            final int styleId = STYLE_IDS[i];
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), dp(10), dp(10), dp(8));

            AssistiveBallView mini = new AssistiveBallView(this);
            mini.setStyle(styleId);
            mini.setIdleOpacityPercent(95);
            int miniSize = dp(42);
            chip.addView(mini, new LinearLayout.LayoutParams(miniSize, miniSize));

            TextView label = new TextView(this);
            label.setText(STYLE_LABELS[i]);
            label.setTextColor(TEXT_PRIMARY);
            label.setTextSize(11);
            LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lblLp.topMargin = dp(6);
            chip.addView(label, lblLp);

            chip.setOnClickListener(v -> {
                Prefs.setStyle(this, styleId);
                previewBall.setStyle(styleId);
                updateSelectionHighlights();
            });

            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    dp(72), ViewGroup.LayoutParams.WRAP_CONTENT
            );
            chipLp.rightMargin = dp(8);
            styleRow.addView(chip, chipLp);
            styleChips.add(chip);
        }
        styleScroll.addView(styleRow);
        styleCard.addView(styleScroll, matchWrap());

        // Emoji picker row
        TextView emojiHeading = new TextView(this);
        emojiHeading.setText("Emoji Balls");
        emojiHeading.setTextColor(TEXT_SECONDARY);
        emojiHeading.setTextSize(12);
        LinearLayout.LayoutParams emHeadLp = matchWrap();
        emHeadLp.topMargin = dp(10);
        styleCard.addView(emojiHeading, emHeadLp);

        HorizontalScrollView emojiScroll = new HorizontalScrollView(this);
        emojiScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout emojiRow = new LinearLayout(this);
        emojiRow.setOrientation(LinearLayout.HORIZONTAL);
        emojiRow.setPadding(0, dp(8), 0, dp(2));

        for (final String emoji : Prefs.EMOJI_OPTIONS) {
            TextView chip = new TextView(this);
            chip.setText(emoji);
            chip.setTextSize(22);
            chip.setGravity(Gravity.CENTER);
            chip.setOnClickListener(v -> {
                Prefs.setEmoji(this, emoji);
                previewBall.setEmoji(emoji);
                previewBall.setStyle(Prefs.STYLE_EMOJI);
                updateSelectionHighlights();
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(dp(48), dp(48));
            chipLp.rightMargin = dp(8);
            emojiRow.addView(chip, chipLp);
            emojiChips.add(chip);
        }
        emojiScroll.addView(emojiRow);
        styleCard.addView(emojiScroll, matchWrap());

        addCardToRoot(root, styleCard);

        // Controls card
        LinearLayout controlsCard = createCard();

        // Opacity / Intensity slider
        int currentOpacity = Prefs.getOpacity(this);
        opacityValueText = new TextView(this);
        controlsCard.addView(createSliderHeader("Bubble Intensity (Opacity)", opacityValueText, currentOpacity + "%"));

        SeekBar opacitySeek = new SeekBar(this);
        opacitySeek.setMax(Prefs.MAX_OPACITY - Prefs.MIN_OPACITY);
        opacitySeek.setProgress(currentOpacity - Prefs.MIN_OPACITY);
        opacitySeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = progress + Prefs.MIN_OPACITY;
                opacityValueText.setText(value + "%");
                previewBall.setIdleOpacityPercent(value);
                Prefs.setOpacity(MainActivity.this, value);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        LinearLayout.LayoutParams seekLp1 = matchWrap();
        seekLp1.topMargin = dp(6);
        seekLp1.bottomMargin = dp(18);
        controlsCard.addView(opacitySeek, seekLp1);

        // Size slider
        int currentSize = Prefs.getSizeDp(this);
        sizeValueText = new TextView(this);
        controlsCard.addView(createSliderHeader("Bubble Size", sizeValueText, currentSize + " dp"));

        SeekBar sizeSeek = new SeekBar(this);
        sizeSeek.setMax(Prefs.MAX_SIZE_DP - Prefs.MIN_SIZE_DP);
        sizeSeek.setProgress(currentSize - Prefs.MIN_SIZE_DP);
        sizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int dpVal = progress + Prefs.MIN_SIZE_DP;
                sizeValueText.setText(dpVal + " dp");
                int px = dp(dpVal);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px, px);
                previewBall.setLayoutParams(lp);
                Prefs.setSizeDp(MainActivity.this, dpVal);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        LinearLayout.LayoutParams seekLp2 = matchWrap();
        seekLp2.topMargin = dp(6);
        seekLp2.bottomMargin = dp(18);
        controlsCard.addView(sizeSeek, seekLp2);

        // Toggles
        Switch snapSwitch = createSwitchRow("Snap to screen edge", Prefs.isSnapToEdge(this));
        snapSwitch.setOnCheckedChangeListener((btn, checked) -> Prefs.setSnapToEdge(this, checked));
        controlsCard.addView(snapSwitch, matchWrap());

        Switch hapticSwitch = createSwitchRow("Haptic feedback", Prefs.isHapticEnabled(this));
        hapticSwitch.setOnCheckedChangeListener((btn, checked) -> Prefs.setHapticEnabled(this, checked));
        LinearLayout.LayoutParams hapLp = matchWrap();
        hapLp.topMargin = dp(10);
        controlsCard.addView(hapticSwitch, hapLp);

        addCardToRoot(root, controlsCard);

        // Utility buttons card
        LinearLayout actionsCard = createCard();

        Button resetBtn = createOutlineButton("Reset Bubble Position");
        resetBtn.setOnClickListener(v -> {
            Prefs.resetPosition(this);
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int screenH = getResources().getDisplayMetrics().heightPixels;
            int ballPx = dp(Prefs.getSizeDp(this));
            Prefs.savePosition(this, screenW - ballPx - dp(8), screenH / 2 - ballPx / 2);
            Toast.makeText(this, "Position reset", Toast.LENGTH_SHORT).show();
        });
        actionsCard.addView(resetBtn, matchWrap());

        Button batteryBtn = createOutlineButton("Allow Auto-Start / Ignore Battery Limits");
        batteryBtn.setOnClickListener(v -> openBatterySettings());
        LinearLayout.LayoutParams batLp = matchWrap();
        batLp.topMargin = dp(10);
        actionsCard.addView(batteryBtn, batLp);

        addCardToRoot(root, actionsCard);

        TextView footNote = new TextView(this);
        footNote.setText("Runs automatically after restart using Android Accessibility with zero background polling and no screen-reading permissions.");
        footNote.setTextColor(TEXT_SECONDARY);
        footNote.setTextSize(12);
        footNote.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footLp = matchWrap();
        footLp.topMargin = dp(6);
        root.addView(footNote, footLp);

        return scroll;
    }

    private void updateSelectionHighlights() {
        int currentStyle = Prefs.getStyle(this);
        String currentEmoji = Prefs.getEmoji(this);

        for (int i = 0; i < styleChips.size(); i++) {
            boolean selected = (STYLE_IDS[i] == currentStyle);
            styleChips.get(i).setBackground(createChipBackground(selected, dp(12)));
        }
        for (int i = 0; i < emojiChips.size(); i++) {
            boolean selected = (currentStyle == Prefs.STYLE_EMOJI && Prefs.EMOJI_OPTIONS[i].equals(currentEmoji));
            emojiChips.get(i).setBackground(createChipBackground(selected, dp(12)));
        }
    }

    private GradientDrawable createChipBackground(boolean selected, int radiusPx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(selected ? Color.rgb(34, 46, 68) : CHIP_BG);
        bg.setCornerRadius(radiusPx);
        if (selected) {
            bg.setStroke(dp(2), ACCENT_COLOR);
        }
        return bg;
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        card.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD_COLOR);
        bg.setCornerRadius(dp(16));
        card.setBackground(bg);
        return card;
    }

    private void addCardToRoot(LinearLayout root, View card) {
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = dp(14);
        root.addView(card, lp);
    }

    private LinearLayout createSliderHeader(String label, TextView valueView, String initialValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextColor(TEXT_PRIMARY);
        labelView.setTextSize(14);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        row.addView(labelView, labelLp);

        valueView.setText(initialValue);
        valueView.setTextColor(ACCENT_COLOR);
        valueView.setTextSize(14);
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(valueView);

        return row;
    }

    private Switch createSwitchRow(String label, boolean checked) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(TEXT_PRIMARY);
        sw.setTextSize(14);
        sw.setChecked(checked);
        return sw;
    }

    private Button createAccentButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT_COLOR);
        bg.setCornerRadius(dp(12));
        btn.setBackground(bg);
        btn.setPadding(dp(14), dp(12), dp(14), dp(12));
        return btn;
    }

    private Button createOutlineButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(TEXT_PRIMARY);
        btn.setTextSize(14);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.TRANSPARENT);
        bg.setStroke(dp(1), Color.rgb(58, 66, 80));
        bg.setCornerRadius(dp(12));
        btn.setBackground(bg);
        btn.setPadding(dp(14), dp(10), dp(14), dp(10));
        return btn;
    }

    private void refreshServiceStatus() {
        boolean enabled = isAccessibilityServiceEnabled();
        if (enabled) {
            statusTitle.setText("Active");
            statusTitle.setTextColor(SUCCESS_COLOR);
            statusSubtitle.setText("Assistive Ball is running and will restart automatically after reboot.");
            enableButton.setText("Open Accessibility Settings");
        } else {
            statusTitle.setText("Not Enabled");
            statusTitle.setTextColor(WARN_COLOR);
            statusSubtitle.setText("Enable \"Assistive Ball\" in Accessibility settings to show the floating circle.");
            enableButton.setText("Enable Accessibility Service");
        }
    }

    private boolean isAccessibilityServiceEnabled() {
        if (AssistiveBallService.isRunning()) {
            return true;
        }
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am != null) {
            List<AccessibilityServiceInfo> services =
                    am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            String pkg = getPackageName();
            for (AccessibilityServiceInfo info : services) {
                if (info.getResolveInfo() != null
                        && info.getResolveInfo().serviceInfo != null
                        && pkg.equals(info.getResolveInfo().serviceInfo.packageName)) {
                    return true;
                }
            }
        }
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(enabled)) {
            return false;
        }
        ComponentName expected = new ComponentName(this, AssistiveBallService.class);
        return enabled.contains(expected.flattenToString())
                || enabled.contains(expected.flattenToShortString());
    }

    private void openAccessibilitySettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Open Settings → Accessibility → Assistive Ball", Toast.LENGTH_LONG).show();
        }
    }

    private void openBatterySettings() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                    return;
                }
            }
            Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            startActivity(intent);
        } catch (Exception e) {
            try {
                Intent appDetails = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                appDetails.setData(Uri.parse("package:" + getPackageName()));
                startActivity(appDetails);
            } catch (Exception ignored) {
                Toast.makeText(this, "Check App Info → Battery → Unrestricted", Toast.LENGTH_LONG).show();
            }
        }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
