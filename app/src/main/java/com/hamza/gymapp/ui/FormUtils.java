package com.hamza.gymapp.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.ArrayRes;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputLayout;
import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.util.Validator;

import java.util.Locale;

/**
 * Form ekranlarında ortak yardımcılar: hata mesajı gösterme, metin okuma, sayı biçimleme,
 * açılır liste kurma, klavyeyi kapatma.
 */
public final class FormUtils {

    private FormUtils() {
    }

    /** Fragment'ın penceresindeki klavyeyi kapatır. */
    public static void hideKeyboard(Fragment fragment) {
        View view = fragment.getView();
        if (view == null) return;
        WindowCompat.getInsetsController(fragment.requireActivity().getWindow(), view)
                .hide(WindowInsetsCompat.Type.ime());
    }

    /** Açılır listeyi (Spinner) arrays.xml'deki etiket dizisiyle doldurur. */
    public static void setupSpinner(Spinner spinner, @ArrayRes int labels) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(spinner.getContext(),
                labels, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    /** EditText içeriğini boş değilse metin olarak döndürür. */
    public static String textOf(EditText editText) {
        Editable text = editText.getText();
        return text == null ? "" : text.toString();
    }

    /** Doğrulama hata kodunu Türkçe mesaja çevirir; hata yoksa null. */
    public static String messageFor(Context context, Validator.Error error) {
        switch (error) {
            case EMPTY:
                return context.getString(R.string.error_required);
            case INVALID_EMAIL:
                return context.getString(R.string.error_invalid_email);
            case PASSWORD_TOO_SHORT:
                return context.getString(R.string.error_password_too_short, Constants.PASSWORD_MIN_LENGTH);
            case PASSWORD_NEEDS_LETTER_AND_DIGIT:
                return context.getString(R.string.error_password_letter_digit);
            case PASSWORDS_DONT_MATCH:
                return context.getString(R.string.error_password_mismatch);
            case NAME_LENGTH:
                return context.getString(R.string.error_name_length,
                        Constants.NAME_MIN_LENGTH, Constants.NAME_MAX_LENGTH);
            case NOT_A_NUMBER:
                return context.getString(R.string.error_not_a_number);
            case OUT_OF_RANGE:
                // Sınırlar bilinmiyorsa genel mesaj; bilinen durumda showError(…, min, max) kullanılır
                return context.getString(R.string.error_out_of_range_generic);
            case FUTURE_DATE:
                return context.getString(R.string.error_future_date);
            case NONE:
            default:
                return null;
        }
    }

    /**
     * Alanın altına hata mesajını yazar (hata yoksa temizler).
     * @return hata varsa true
     */
    public static boolean showError(TextInputLayout layout, Validator.Error error) {
        layout.setError(messageFor(layout.getContext(), error));
        return error != Validator.Error.NONE;
    }

    /** Sayı alanları için: aralık dışındaysa "min ile max arasında olmalı" yazar. */
    public static boolean showError(TextInputLayout layout, Validator.Error error, Number min, Number max) {
        layout.setError(messageFor(layout.getContext(), error, min, max));
        return error != Validator.Error.NONE;
    }

    /** Hata mesajı; aralık dışı hatada sınırlar da yazılır. Hata yoksa null. */
    public static String messageFor(Context context, Validator.Error error, Number min, Number max) {
        if (error == Validator.Error.OUT_OF_RANGE) {
            return context.getString(R.string.error_out_of_range, formatNumber(min), formatNumber(max));
        }
        return messageFor(context, error);
    }

    /** Tam sayıysa ondalıksız, değilse tek ondalıkla ve cihaz diline göre: 30.0 → "30", 72.5 → "72,5". */
    public static String formatNumber(Number n) {
        double d = n.doubleValue();
        if (d == Math.rint(d)) return String.valueOf((long) d);
        return String.format(Locale.getDefault(), "%.1f", d);
    }

    /** Ağırlık metni: 65.0 → "65 kg", 62.5 → "62,5 kg". */
    public static String formatKg(double kg) {
        return formatNumber(kg) + " kg";
    }

    /** Kullanıcı alana yazmaya başlayınca eski hata mesajı kalksın. */
    public static void clearErrorOnType(TextInputLayout layout) {
        EditText editText = layout.getEditText();
        if (editText == null) return;
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
