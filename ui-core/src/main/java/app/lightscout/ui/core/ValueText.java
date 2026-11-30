package app.lightscout.ui.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

import app.lightscout.domain.model.Entry;

/**
 * Pure value formats of CP-00A R-82 / Q-54 / R-91, used by {@link Formatters}.
 * Numbers with decimals are formatted with {@link NumberFormat} of the given display locale (decimal separator and
 * digits of the language), never by hand. The formatters return a number only, without a unit or Android context.
 */
public final class ValueText {

    private ValueText() {
    }

    /**
     * Formats a decimal number for display: half-up rounding to {@code maxFractionDigits}, at least
     * {@code minFractionDigits} digits, no grouping, separator and digits of {@code locale}.
     *
     * @param value             the number
     * @param minFractionDigits fraction digits always shown
     * @param maxFractionDigits fraction digits at most shown (rounding position)
     * @param locale            display locale
     * @return the number text
     */
    public static String decimal(BigDecimal value, int minFractionDigits, int maxFractionDigits, Locale locale) {
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(maxFractionDigits);
        format.setMinimumFractionDigits(minFractionDigits);
        // Rounded first so that a value that rounds to zero is shown as "0.0", never as "-0.0".
        return format.format(value.setScale(maxFractionDigits, RoundingMode.HALF_UP));
    }

    /**
     * Insulin number with 1–2 decimals, a trailing zero after the first decimal removed: 150 → "1.5",
     * 125 → "1.25", 200 → "2.0", 5 → "0.05" (English; other locales use their own separator).
     *
     * @param centi  insulin in centi-units (0.01 U)
     * @param locale display locale
     * @return the number text
     */
    static String insulinNumber(int centi, Locale locale) {
        return decimal(BigDecimal.valueOf(centi, 2), 1, 2, locale);
    }

    /**
     * IOB with one decimal, half-up (C-S01-11): 125 → "1.3", 5 → "0.1", 0 → "0.0", 1200 → "12.0".
     *
     * @param centi  IOB in centi-units
     * @param locale display locale
     * @return the number text
     */
    public static String iobNumber(int centi, Locale locale) {
        return decimal(BigDecimal.valueOf(centi, 2), 1, 1, locale);
    }

    /**
     * Exact treatment dose in units with up to three decimals and trailing zeros trimmed (CP-00A R-91):
     * 25 → "0.025", 1234 → "1.234", 1250 → "1.25", 2000 → "2" (English; other locales use their own separator).
     *
     * @param milli  dose in milli-units (0.001 U)
     * @param locale display locale
     * @return the number text
     */
    public static String insulinMilliNumber(long milli, Locale locale) {
        return decimal(BigDecimal.valueOf(milli, 3), 0, 3, locale);
    }

    /**
     * Joins a number and its unit suffix.
     *
     * @param number number text
     * @param suffix unit suffix ({@code s02_suffix_*})
     * @return "number suffix"
     */
    static String withUnit(String number, String suffix) {
        return number + " " + suffix;
    }

    /**
     * Marker / similar-entry value (R-82, Q-54, R-91): BG "{n}"; carbs "{n} g"; bolus "{x} U" from the authoritative
     * {@code insulinMilli} (legacy centi * 10 when absent; up to three decimals, trailing zeros trimmed); pump alert
     * the sanitised Nightscout text (R-70, M-11; "" if none); site / sensor change and temp basal "". Missing values
     * give "".
     *
     * @param e       the entry
     * @param gSuffix {@code s02_suffix_g}
     * @param uSuffix {@code s02_suffix_u}
     * @param locale  display locale of the bolus number
     * @return the value text
     */
    static String entryValue(Entry e, String gSuffix, String uSuffix, Locale locale) {
        if (e == null || e.type() == null) {
            return "";
        }
        switch (e.type()) {
            case BG_CHECK:
                return e.glucose() == null ? "" : Integer.toString(e.glucose());
            case CARBS:
                return e.carbs() == null ? "" : withUnit(Integer.toString(e.carbs()), gSuffix);
            case BOLUS:
                Long milli = e.insulinMilli();
                if (milli == null && e.insulinCenti() != null) {
                    milli = e.insulinCenti().longValue() * 10L;
                }
                return milli == null ? "" : withUnit(insulinMilliNumber(milli, locale), uSuffix);
            case PUMP_ALERT:
                return e.text() == null ? "" : e.text();
            default:
                return "";
        }
    }
}
