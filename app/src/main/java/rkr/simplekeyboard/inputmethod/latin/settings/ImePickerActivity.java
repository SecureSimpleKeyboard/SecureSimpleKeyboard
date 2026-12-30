package rkr.simplekeyboard.inputmethod.latin.settings;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import rkr.simplekeyboard.inputmethod.latin.LatinIME;

public class ImePickerActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable finishWhenDefault = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) return;
            if (isInputMethodDefault()) {
                finish();
                return;
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        showPicker();
        handler.postDelayed(finishWhenDefault, 500);
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(16));
        card.setBackground(bg);
        card.setPadding(0, dp(8), 0, dp(8));

        card.addView(divider(true));
        int pos = getImePosition();
        if (pos == 0) {
            card.addView(line("⚠️", "Simple Keyboard", true));
            card.addView(divider(true));
            card.addView(line("❌", "..............", false));
            card.addView(divider(true));
            card.addView(line("❌", "..............", false));
        } else if (pos == 1) {
            card.addView(line("❌", "..............", false));
            card.addView(divider(true));
            card.addView(line("⚠️", "Simple Keyboard", true));
            card.addView(divider(true));
            card.addView(line("❌", "..............", false));
        } else {
            card.addView(line("❌", "..............", false));
            card.addView(divider(true));
            card.addView(line("❌", "..............", false));
            card.addView(divider(true));
            card.addView(line("⚠️", "Simple Keyboard", true));
        }
        card.addView(divider(true));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);

        column.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        okLp.topMargin = dp(16);
        column.addView(okButton(), okLp);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        lp.setMargins(dp(24), 0, dp(24), 0);
        root.addView(column, lp);

        setContentView(root);
    }

    private int getImePosition() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) return 0;

        List<InputMethodInfo> list = new ArrayList<>(imm.getEnabledInputMethodList());
        if (list.size() <= 1) return 0;

        PackageManager pm = getPackageManager();
        Collections.sort(list, (a, b) -> {
            int res = String.CASE_INSENSITIVE_ORDER.compare(
                    a.loadLabel(pm).toString(),
                    b.loadLabel(pm).toString()
            );
            return res != 0 ? res : a.getId().compareTo(b.getId());
        });

        ComponentName ime = new ComponentName(this, LatinIME.class);
        int index = -1;
        for (int i = 0; i < list.size(); i++) {
            if (ime.equals(list.get(i).getComponent())) {
                index = i;
                break;
            }
        }

        if (index <= 0) return 0;
        if (index == list.size() - 1) return 2;
        return 1;
    }

    private View line(String mark, String title, boolean bold) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(20), dp(17), dp(20), dp(17));

        TextView m = new TextView(this);
        m.setText(mark);
        m.setTextSize(18);
        r.addView(m);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(17);
        t.setTextColor(bold ? Color.BLACK : 0xFF999999);
        t.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setPadding(dp(12), 0, 0, 0);
        r.addView(t);

        r.setClickable(true);
        r.setOnClickListener(v -> showPicker());

        return r;
    }

    private View okButton() {
        Button ok = new Button(this);
        ok.setText("ОК ✅");
        ok.setTextSize(18);
        ok.setAllCaps(false);
        ok.setTypeface(null, Typeface.BOLD);
        ok.setTextColor(Color.BLACK);
        ok.setPadding(dp(48), dp(12), dp(48), dp(12));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(dp(24));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.BLACK);
        mask.setCornerRadius(dp(24));
        ok.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), shape, mask));
        ok.setStateListAnimator(null);
        ok.setOnClickListener(v -> showPicker());
        return ok;
    }

    private View divider(boolean full) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);

        View v = new View(this);
        v.setBackgroundColor(0x33000000);
        int w = full ? ViewGroup.LayoutParams.MATCH_PARENT : getResources().getDisplayMetrics().widthPixels / 3;
        wrap.addView(v, new LinearLayout.LayoutParams(w, dp(1)));
        wrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    private void showPicker() {
        if (isInputMethodDefault()) {
            finish();
            return;
        }        
        new Handler(Looper.getMainLooper()).postDelayed(() -> {        
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        }, 300);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    private boolean isInputMethodDefault() {
        final String defaultIme = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (defaultIme == null) return false;
        final ComponentName c = ComponentName.unflattenFromString(defaultIme);
        return c != null && c.equals(new ComponentName(this, LatinIME.class));
    }
}
