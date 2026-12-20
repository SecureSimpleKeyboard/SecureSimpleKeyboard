package rkr.simplekeyboard.inputmethod.latin.settings;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.content.ComponentName;
import android.os.Looper;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;

import rkr.simplekeyboard.inputmethod.latin.LatinIME;

public class ImePickerActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable checkImeRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (isInputMethodDefault()) {
                finish();
                return;
            }

            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showInputMethodPicker();
            }

            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handler.postDelayed(checkImeRunnable, 500);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkImeRunnable);
    }

    private boolean isInputMethodDefault() {    
		final String defaultIme = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
		if (defaultIme == null) return false;
		final ComponentName defaultComponent = ComponentName.unflattenFromString(defaultIme);
		return defaultComponent != null && defaultComponent.equals(new ComponentName(this, LatinIME.class));
	}    

}
