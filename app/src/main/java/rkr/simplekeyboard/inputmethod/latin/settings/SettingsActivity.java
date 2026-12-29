/*
 * Copyright (C) 2012 The Android Open Source Project
 * Copyright (C) 2025 Raimondas Rimkus
 * Copyright (C) 2021 wittmane
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package rkr.simplekeyboard.inputmethod.latin.settings;

import android.app.ActionBar;
import android.app.AlertDialog;
import android.widget.Toast;
import android.app.KeyguardManager;
import android.provider.Settings; 
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceActivity;
import android.os.Looper;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.NumberPicker;

import java.io.File;
import java.util.Locale;

import rkr.simplekeyboard.inputmethod.R;
import rkr.simplekeyboard.inputmethod.latin.LatinIME;
import rkr.simplekeyboard.inputmethod.latin.MyDeviceAdminReceiver;
import rkr.simplekeyboard.inputmethod.latin.utils.FragmentUtils;

public class SettingsActivity extends PreferenceActivity {
   
	private static final String RU_TITLE = "Что делать, если через эту клавиатуру введён неверный пароль, длина которого отличается от длины для сброса?"; 
	
	private static final String RU_LIMIT_10 = "Задать фиксированный лимит в 10 попыток";
	private static final String RU_INFO_10 = "При таком лимите система может отображать уведомление об оставшихся попытках после 5 неверных.\nЕсли же у вас система отображает его при каждом открытии поля ввода, то вместо этого выберите вариант пониже.";
	private static final String RU_LEVEL_10 = "Уровень защиты от брутфорса: средний.";	
    
	private static final String RU_LIMIT_2 = "Каждый раз задавать лимит на 2 попытки от неверных до потолка в 10";
    private static final String RU_INFO_2 = "При таком лимите система может отображать уведомление об оставшихся попытках после каждого неверного ввода пароля.\nЕсли же у вас система отображает его при каждом открытии поля ввода, то вам нечего терять и это лучший вариант.\nДаже при падении процесса во время увеличения лимита достаточно 2 попыток, чтобы стереть данные.";
	private static final String RU_LEVEL_2 = "Уровень защиты от брутфорса: высокий.";
		
	private static final String RU_LIMIT_7 = "Бесконечно увеличивать лимит на 7 попыток от неверных";
	private static final String RU_INFO_7 = "Полная скрытность, но в некоторых прошивках система по-прежнему может отображать лимит при каждом открытии поля ввода. Это касается лимита в 1 попытку, который ставится при завершении ввода, и если это происходит, то вместо этого лучше выбрать вариант повыше.";
	private static final String RU_LEVEL_7 = "Уровень защиты от брутфорса: нету.";  
	
	private static final String RU_NOTE = "Если когда-то захотите вернуться к этой настройке, просто переустановите приложение.";
		
	private static final String EN_TITLE = "What to do if a wrong password with a length different from the length for reset is entered via this keyboard?";
	
	private static final String EN_LIMIT_10 = "Set a fixed limit of 10 attempts";
    private static final String EN_INFO_10 = "With this limit, the system may show a notice about the remaining attempts after 5 failed ones.\nIf your system shows it every time the input field opens, choose the option below instead.";    
	private static final String EN_LEVEL_10 = "Brute-force protection level: medium.";
    
	private static final String EN_LIMIT_2 = "Every time, set the limit to 2 attempts above the failed count, up to a cap of 10";
	private static final String EN_INFO_2 = "With this limit, the system may show a notice about the remaining attempts after every wrong password.\nIf your system shows it every time the input field opens, you have nothing to lose and this is the best option.\nEven if the process crashes while the limit is raised, 2 attempts are enough to erase the data.";
    private static final String EN_LEVEL_2 = "Brute-force protection level: high.";
    
	private static final String EN_LIMIT_7 = "Endlessly raise the limit by 7 attempts above the failed count";    
	private static final String EN_INFO_7 = "Full stealth, but on some firmware the system may still show the limit every time the input field opens. This is about the limit of 1 attempt, which is set when input ends. If that happens, it is better to choose an option above instead.";
    private static final String EN_LEVEL_7 = "Brute-force protection level: none.";
    
	private static final String EN_NOTE = "If you ever want to return to this setting, just reinstall the app.";
    
    private static final String DEFAULT_FRAGMENT = SettingsFragment.class.getName();
    private static final String TAG = SettingsActivity.class.getSimpleName();
    private static final int REQUEST_CONFIRM_CREDENTIAL = 1337;
	
    private AlertDialog setupDialog;
    private AlertDialog setupAdminDialog;
    private AlertDialog welcomeDialog;
    private AlertDialog accessibilityWarnDialog;
    private AlertDialog duressDialog;
    private NumberPicker duressPicker;
    private AlertDialog wrongPasswordDialog;
    private AlertDialog infoDialog;

    private volatile boolean disallowedToChange = false;
    private boolean adminFlowStarted = false;   

    private void centerSecure(AlertDialog dialog) {
        Window w = dialog.getWindow();
        if (w != null) {
            w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.gravity = Gravity.CENTER;
            lp.x = 0;
            lp.y = 0;
            w.setAttributes(lp);
        }
    }

    private void showAddAdminDialog() {
    if (setupAdminDialog != null && setupAdminDialog.isShowing()) return;

    AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
    dialogBuilder.setMessage(R.string.please_grant_admin);
    dialogBuilder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface dialog, int id) {            
            launchAdminRequest(adminComponent());
        }
    });
    dialogBuilder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface dialog, int id) {
            finish();
        }
    });
    dialogBuilder.setCancelable(false);
    setupAdminDialog = dialogBuilder.create();
    setupAdminDialog.show();
    centerSecure(setupAdminDialog);
    }

    private void showAccessibilityWarningDialog() {
        if (accessibilityWarnDialog != null && accessibilityWarnDialog.isShowing()) return;

		String step1 = getString(R.string.step1);
			
		String step2 = "";
		
		if (android.os.Build.VERSION.SDK_INT >= 33) {
			step2 = getString(R.string.step2);
		}  
		
        final String message = step1 + "\n\n" + step2;
		
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
        dialogBuilder.setMessage(message);
        dialogBuilder.setPositiveButton(R.string.set_pass, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                disallowedToChange = true;                
                startActivity(new Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD).putExtra(DevicePolicyManager.EXTRA_PASSWORD_COMPLEXITY, DevicePolicyManager.PASSWORD_COMPLEXITY_HIGH)); 
			}
        });
		if (android.os.Build.VERSION.SDK_INT >= 33) {        
			dialogBuilder.setNegativeButton(R.string.enable_access, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                disallowedToChange = true; 
				try {
					new java.io.File(createDeviceProtectedStorageContext().getFilesDir(), "allow_continue_setup").createNewFile();
				} catch (Exception ignored) {}
				startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));            
            }});
		}
        dialogBuilder.setCancelable(false);
        accessibilityWarnDialog = dialogBuilder.create();
        accessibilityWarnDialog.show();
        centerSecure(accessibilityWarnDialog);
    }

    private void showWelcomeDialog() {
        if (welcomeDialog != null && welcomeDialog.isShowing()) return;
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setMessage(R.string.admin_message);
        b.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                dpPrefs().edit().putBoolean("welcome_shown", true).commit();  
				runSetupFlow();
            }
        });
        b.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                finish();
            }
        });
        b.setCancelable(false);
        welcomeDialog = b.create();
        welcomeDialog.show();
        centerSecure(welcomeDialog);
    }

    private void keyboardAdd() {
        if (setupDialog != null && setupDialog.isShowing()) return;
            AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
            dialogBuilder.setMessage(R.string.setup_message);
            dialogBuilder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int id) {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                    dialog.dismiss();
                }
            });
            dialogBuilder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int id) {
                    finish();
                }
            });
            dialogBuilder.setCancelable(false);
            setupDialog = dialogBuilder.create();
            setupDialog.show();
            centerSecure(setupDialog);        
    }

    private void showDuressLengthDialog() {
        if (duressDialog != null && duressDialog.isShowing()) return;
            
        duressPicker = new NumberPicker(this);
        duressPicker.setValue(4);
        duressPicker.setMinValue(4);
        duressPicker.setMaxValue(30);       

        duressDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.dp_title)
                .setMessage(R.string.dp_message)
                .setView(duressPicker)
                .setCancelable(false)
                .setPositiveButton("ОК", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int selectedLength = duressPicker.getValue();
                        dpPrefs().edit().putInt("dp_len", selectedLength).commit();
                        showWrongPasswordDialog();						
                    }
                })
                .create();

        duressDialog.show();
        centerSecure(duressDialog);
    }

    private void showWrongPasswordDialog() {
        if (isFinishing() || (wrongPasswordDialog != null && wrongPasswordDialog.isShowing())) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        final Context ctx = builder.getContext();
        final int pad = dp(20);

        final int[] values = {10, 2, 7};
        final String[] labels = {tr(RU_LIMIT_10, EN_LIMIT_10), tr(RU_LIMIT_2, EN_LIMIT_2), tr(RU_LIMIT_7, EN_LIMIT_7)};
        final String[] infos = {tr(RU_INFO_10, EN_INFO_10), tr(RU_INFO_2, EN_INFO_2), tr(RU_INFO_7, EN_INFO_7)};
        final String[] levels = {tr(RU_LEVEL_10, EN_LEVEL_10), tr(RU_LEVEL_2, EN_LEVEL_2), tr(RU_LEVEL_7, EN_LEVEL_7)};
        final int[] colors = {Color.rgb(255, 140, 0), Color.rgb(46, 160, 67), Color.RED};
        final CheckBox[] boxes = new CheckBox[values.length];
        final int[] selected = {values[0]};

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(pad, dp(8), pad, 0);

        for (int i = 0; i < values.length; i++) {
            final int index = i;

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            boxes[i] = new CheckBox(ctx);
            boxes[i].setText(labels[i]);
            boxes[i].setChecked(i == 0);
			boxes[i].setOnClickListener(v -> {
                selected[0] = values[index];
                for (int j = 0; j < boxes.length; j++) boxes[j].setChecked(j == index);
            });
            row.addView(boxes[i], new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView info = new TextView(ctx);
            info.setText("\u24D8");
            info.setTextColor(colors[i]);
            info.setTextSize(22);
            info.setGravity(Gravity.CENTER);
            info.setMinWidth(dp(48));
            info.setMinHeight(dp(48));
            info.setContentDescription("info");
            info.setOnClickListener(v -> showInfoDialog(labels[index], infos[index], levels[index], colors[index]));
            row.addView(info);

            list.addView(row);
        }

        TextView note = new TextView(ctx);
        note.setText(tr(RU_NOTE, EN_NOTE));
        note.setTextColor(Color.RED);
        note.setPadding(0, dp(16), 0, 0);
        list.addView(note);

        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(list);

        TextView title = new TextView(ctx);
        title.setText(tr(RU_TITLE, EN_TITLE));
        title.setTextSize(18);
        title.setPadding(pad, pad, pad, 0);

        wrongPasswordDialog = builder
                .setCustomTitle(title)
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, (dialog, which) ->
                        dpPrefs().edit().putInt("dp_yes", selected[0]).commit())
                .create();
        wrongPasswordDialog.show();
        centerSecure(wrongPasswordDialog);
    }

	private void showInfoDialog(String heading, String text, String level, int color) {
        if (infoDialog != null && infoDialog.isShowing()) return;

        SpannableString message = new SpannableString(text + "\n\n" + level);
        message.setSpan(new ForegroundColorSpan(color), message.length() - level.length(), message.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        Context ctx = builder.getContext();

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(12), dp(8), 0);

        TextView title = new TextView(ctx);
        title.setText(heading);
        title.setTextColor(color);
        title.setTextSize(18);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn = new TextView(ctx);
        closeBtn.setText("\u2715");
        closeBtn.setTextColor(Color.RED);
        closeBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        closeBtn.setTextSize(28);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setMinWidth(dp(48));
        closeBtn.setMinHeight(dp(48));
        android.util.TypedValue outValue = new android.util.TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, outValue, true);
        closeBtn.setBackgroundResource(outValue.resourceId);
        closeBtn.setOnClickListener(v -> close(infoDialog));
        header.addView(closeBtn);

        TextView body = new TextView(ctx);
        body.setText(message);
        body.setTextSize(16);
        body.setPadding(dp(20), dp(12), dp(20), dp(20));

        infoDialog = builder
                .setCustomTitle(header)
                .setView(body)
                .setCancelable(false)
                .setOnDismissListener(d -> {
                    if (wrongPasswordDialog != null && !isFinishing()) {
                        wrongPasswordDialog.show();
                    }
                })
                .create();

        if (wrongPasswordDialog != null && wrongPasswordDialog.isShowing()) {
            wrongPasswordDialog.hide();
        }
        infoDialog.show();
        centerSecure(infoDialog);
    }


    private static String tr(String ru, String en) {
        return "ru".equals(Locale.getDefault().getLanguage()) ? ru : en;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /**
     * Check if this IME is enabled in the system.
     * @return whether this IME is enabled in the system.
     */
    
    private boolean isInputMethodOfThisImeEnabled() {
		try {
        final InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        final ComponentName thisIme = new ComponentName(this, LatinIME.class);
        for (final InputMethodInfo imi : imm.getEnabledInputMethodList()) {
            if (thisIme.equals(new ComponentName(imi.getPackageName(), imi.getServiceName()))) {
                return true;
            }
        }
        return false;
		} catch (Exception e) {
			Log.e(TAG, "Exception in check if input method is enabled", e);
			return false;
		}
    }

	private boolean isInputMethodOfThisImeDefault() {    
		final String defaultIme = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
		if (defaultIme == null) return false;
		final ComponentName defaultComponent = ComponentName.unflattenFromString(defaultIme);
		return defaultComponent != null && defaultComponent.equals(new ComponentName(this, LatinIME.class));
	}    

    private SharedPreferences dpPrefs() {
        return getApplicationContext().createDeviceProtectedStorageContext().getSharedPreferences("dp_rules", Context.MODE_PRIVATE);
    }

    private boolean isPasswordCheckPassed() {
        boolean x = disallowedToChange;
        disallowedToChange = false;
        return !x && (LatinIME.isPassTriggered || new File(getCacheDir(), "pass_triggered").exists());
    }

    private ComponentName adminComponent() {
        return new ComponentName(this, MyDeviceAdminReceiver.class);
    }

    private void launchAdminRequest(ComponentName adminComponent) {
        adminFlowStarted = true;
        getPackageManager().setComponentEnabledSetting(adminComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
        startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent));
    }

    private void runSetupFlow() {
        
        final ComponentName adminComponent = adminComponent();
        final DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        final boolean adminActive = dpm.isAdminActive(adminComponent);

        if (!adminActive && !dpPrefs().getBoolean("welcome_shown", false)) {
            showWelcomeDialog();
            return;
        }
        
        if (!isInputMethodOfThisImeEnabled()) {
            keyboardAdd();
            return;
        }

		close(setupDialog);
        
        if (!isInputMethodOfThisImeDefault()) return;

        if (!adminActive) {            
            if (isPasswordCheckPassed() || adminFlowStarted) {               
                showAddAdminDialog();                         
            } else if (accessibilityWarnDialog == null || !accessibilityWarnDialog.isShowing()) {
                KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
                if (km.isDeviceSecure()) {
                    startActivityForResult(                    
						km.createConfirmDeviceCredentialIntent(null, null),                                           
                        REQUEST_CONFIRM_CREDENTIAL);
                } else {
                    startActivity(new Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD).putExtra(DevicePolicyManager.EXTRA_PASSWORD_COMPLEXITY, DevicePolicyManager.PASSWORD_COMPLEXITY_HIGH));
					Toast.makeText(this, R.string.set_pass_without_biometrics, Toast.LENGTH_LONG).show();
                }
            }
            return;
        }

		close(setupAdminDialog);

        if (duressDialog == null && dpPrefs().getInt("dp_len", -1) == -1) {
            showDuressLengthDialog();
        } else if (wrongPasswordDialog == null && dpPrefs().getInt("dp_yes", -1) == -1) {
            showWrongPasswordDialog();
        }
    }

    @Override
    protected void onCreate(final Bundle savedState) {
        super.onCreate(savedState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);

        if (Build.VERSION.SDK_INT >= 30) {
            final View container = (View) getListView().getParent().getParent();
            // com.android.internal.R.id.prefs_container in
            // https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/res/layout/preference_list_content.xml
            container.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                android.graphics.Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars());
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
                mlp.topMargin = insets.top;
                mlp.leftMargin = insets.left;
                mlp.bottomMargin = insets.bottom;
                mlp.rightMargin = insets.right;
                view.setLayoutParams(mlp);
                return WindowInsets.CONSUMED;
            });
        }

        final ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setHomeButtonEnabled(true);
        }        
    }

	@Override
    public void onResume() {
        super.onResume();     		
        if (!isInputMethodOfThisImeDefault() && isInputMethodOfThisImeEnabled()) {  
            startActivity(new Intent(this, ImePickerActivity.class));
        } else {
           runSetupFlow(); 
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CONFIRM_CREDENTIAL) return;
        if (resultCode != RESULT_OK) {
            finish();
        } else if (!isPasswordCheckPassed()) {            
            showAccessibilityWarningDialog();
        } else {
            adminFlowStarted = true;            
            if (accessibilityWarnDialog != null) {
                if (accessibilityWarnDialog.isShowing()) accessibilityWarnDialog.dismiss();
                accessibilityWarnDialog = null;
            }            
        }
    }

	private static void close(AlertDialog d) {    
		if (d != null && d.isShowing()) d.dismiss();
	}

    @Override
    protected void onDestroy() {
        super.onDestroy();
        adminFlowStarted = false;        
        LatinIME.isPassTriggered = false;
        new File(getCacheDir(), "pass_triggered").delete();
        if (duressDialog != null) {
            if (duressDialog.isShowing()) duressDialog.dismiss();
            duressDialog = null;
        }
        duressPicker = null;
        close(infoDialog);
        infoDialog = null;
        close(wrongPasswordDialog);
        wrongPasswordDialog = null;
        if (setupDialog != null) {
            if (setupDialog.isShowing()) setupDialog.dismiss();
            setupDialog = null;
        }
        if (setupAdminDialog != null) {
            if (setupAdminDialog.isShowing()) setupAdminDialog.dismiss();
            setupAdminDialog = null;
        }
        if (welcomeDialog != null) {
            if (welcomeDialog.isShowing()) welcomeDialog.dismiss();
            welcomeDialog = null;
        }
        if (accessibilityWarnDialog != null) {
            if (accessibilityWarnDialog.isShowing()) accessibilityWarnDialog.dismiss();
            accessibilityWarnDialog = null;
        }
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            super.onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public Intent getIntent() {
        final Intent intent = super.getIntent();
        final String fragment = intent.getStringExtra(EXTRA_SHOW_FRAGMENT);
        if (fragment == null) {
            intent.putExtra(EXTRA_SHOW_FRAGMENT, DEFAULT_FRAGMENT);
        }
        intent.putExtra(EXTRA_NO_HEADERS, true);
        return intent;
    }

    @Override
    public boolean isValidFragment(final String fragmentName) {
        return FragmentUtils.isValidFragment(fragmentName);
    }
}
