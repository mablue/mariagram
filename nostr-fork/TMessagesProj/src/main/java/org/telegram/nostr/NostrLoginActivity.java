package org.telegram.nostr;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.MainTabsActivity;

/**
 * Sign-in replaces phone verification: the account is a secp256k1 key. Users either paste an existing
 * nsec (or hex) secret, or leave it empty to generate a fresh key, which never leaves the device unencrypted.
 */
public class NostrLoginActivity extends BaseFragment {

    private EditText secretField;
    private EditText nameField;
    private TextView errorView;
    private TextView continueButton;
    private boolean busy;

    @Override
    public boolean onFragmentCreate() {
        return super.onFragmentCreate();
    }

    @Override
    public View createView(Context context) {
        actionBar.setAddToContainer(false);

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(AndroidUtilities.dp(28), AndroidUtilities.dp(72), AndroidUtilities.dp(28), AndroidUtilities.dp(28));
        scrollView.addView(column, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setText("Sign in with your Nostr key");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        title.setGravity(Gravity.CENTER);
        column.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView subtitle = new TextView(context);
        subtitle.setText("Paste your nsec to use an existing identity, or leave it empty to create a new one. Your key is encrypted with the Android Keystore and never sent anywhere.");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        subtitle.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
        subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        subtitle.setGravity(Gravity.CENTER);
        column.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 28));

        secretField = createField(context, "nsec1... (optional)", true);
        column.addView(label(context, "Secret key"), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));
        column.addView(secretField, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        nameField = createField(context, "How others will see you", false);
        nameField.setImeOptions(EditorInfo.IME_ACTION_DONE);
        nameField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        column.addView(label(context, "Display name"), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 20, 0, 6));
        column.addView(nameField, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        errorView = new TextView(context);
        errorView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        errorView.setTextColor(Theme.getColor(Theme.key_text_RedRegular));
        errorView.setVisibility(View.GONE);
        errorView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        column.addView(errorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 0));

        continueButton = new TextView(context);
        continueButton.setText("Continue");
        continueButton.setGravity(Gravity.CENTER);
        continueButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        continueButton.setTypeface(AndroidUtilities.bold());
        continueButton.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable buttonBackground = new GradientDrawable();
        buttonBackground.setCornerRadius(AndroidUtilities.dp(10));
        buttonBackground.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        continueButton.setBackground(buttonBackground);
        continueButton.setFocusable(true);
        continueButton.setContentDescription("Continue");
        continueButton.setOnClickListener(v -> submit());
        column.addView(continueButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50, 0, 28, 0, 0));

        fragmentView = scrollView;
        return fragmentView;
    }

    private TextView label(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        view.setTypeface(AndroidUtilities.bold());
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        return view;
    }

    private EditText createField(Context context, String hint, boolean secret) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setSingleLine(true);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        field.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        field.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        field.setPadding(AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14), 0);
        field.setInputType(secret
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(AndroidUtilities.dp(10));
        background.setStroke(AndroidUtilities.dp(1), Theme.getColor(Theme.key_windowBackgroundWhiteInputField));
        field.setBackground(background);
        return field;
    }

    private void showError(String message) {
        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void submit() {
        if (busy || getParentActivity() == null) {
            return;
        }
        String rawSecret = secretField.getText().toString().trim();
        String name = nameField.getText().toString().trim();
        String secretHex = null;
        if (!rawSecret.isEmpty()) {
            secretHex = Bech32.parseSecretKey(rawSecret);
            if (secretHex == null) {
                showError("That doesn't look like a valid nsec or 64-character hex key.");
                return;
            }
        } else if (name.isEmpty()) {
            showError("Choose a display name for your new identity.");
            return;
        }
        if (name.length() > 64) {
            showError("Display names can be at most 64 characters.");
            return;
        }
        errorView.setVisibility(View.GONE);
        busy = true;
        continueButton.setAlpha(0.6f);
        NostrBridge.getInstance(currentAccount).login(secretHex, name, success -> {
            busy = false;
            continueButton.setAlpha(1f);
            if (!success) {
                showError("Couldn't store this key securely on the device. Try again.");
                return;
            }
            secretField.setText("");
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            presentFragment(new MainTabsActivity(), true);
        });
    }
}
