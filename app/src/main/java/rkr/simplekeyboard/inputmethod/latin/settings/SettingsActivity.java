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
    private static final String DEFAULT_FRAGMENT = SettingsFragment.class.getName();
    private static final String TAG = SettingsActivity.class.getSimpleName();
    private static final int REQUEST_CONFIRM_CREDENTIAL = 1337;
    private static final int UI_FLAGS = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;

    private AlertDialog setupDialog;
    private AlertDialog setupAdminDialog;
    private AlertDialog welcomeDialog;
    private AlertDialog accessibilityWarnDialog;
    private AlertDialog duressDialog;
    private NumberPicker duressPicker;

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

		String step3 = getString(R.string.step3);
			
        final String message = step1 + " " + step2 + "\n\n" + step3;
		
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
                getWindow().getDecorView().post(new Runnable() {
                    @Override
                    public void run() {
                        runSetupFlow();
                    }
                });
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
                    }
                })
                .create();

        duressDialog.show();
        centerSecure(duressDialog);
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
                }
            }
            return;
        }

        if (duressDialog == null && dpPrefs().getInt("dp_len", -1) == -1) {
            showDuressLengthDialog();
        }
    }

    @Override
    protected void onCreate(final Bundle savedState) {
        super.onCreate(savedState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().getDecorView().setSystemUiVisibility(UI_FLAGS);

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
        runSetupFlow();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) return;
        getWindow().getDecorView().setSystemUiVisibility(UI_FLAGS);
                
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
