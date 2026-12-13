package com.gtnewhorizon.gtnhlib.util.numberformatting;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.Constants.BD_BILLION;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.Constants.BD_MILLION;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.Constants.BD_QUADRILLION;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.Constants.BD_THOUSAND;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.Constants.BD_TRILLION;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatConfig.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.gtnhlib.util.numberformatting.options.CompactOptions;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.FormatOptions;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.NumberOptionsBase;

@SuppressWarnings("unused")
public final class NumberFormatUtil {

    /* ========================= Formatters ========================= */

    private NumberFormatUtil() {}

    /* ========================= Main Formatter ========================= */

    public static String formatNumber(Number value) {
        return formatNumber(value, new FormatOptions());
    }

    public static String formatNumber(Number value, FormatOptions options) {
        String special = handleSpecialCases(value);
        if (special != null) return special;

        BigDecimal val = bigDecimalConverter(value);
        BigDecimal abs = val.abs();

        if (abs.signum() == 0) return "0";

        // Exponential for more than 1T by default
        if (isExponentialFormattingEnabled(abs, options)) {
            return formatExponential(val, options);
        }

        // Plain locale formatting
        return centralFormatter(getDefaultDecimalFormatter(options).format(val));
    }

    /* ========================= Compact Numbers ========================= */

    public static String formatNumberCompact(Number value) {
        return formatNumberCompact(value, new CompactOptions());
    }

    /**
     * Compact / abbreviated formatting.
     * <p>
     * Below the abbreviation threshold becomes standard formatting. Between threshold and 1T becomes abbreviated
     * (K/M/B), greater than 1T becomes exponential. Options objects can modify this behaviour.
     */
    public static String formatNumberCompact(Number value, CompactOptions options) {
        String special = handleSpecialCases(value);
        if (special != null) return special;

        BigDecimal val = bigDecimalConverter(value);
        BigDecimal abs = val.abs();

        if (abs.signum() == 0) return "0";

        // Below threshold, do exact formatting
        if (abs.compareTo(options.getCompactThreshold()) < 0) {
            return formatNumber(value, options.toFormatOptions());
        }

        // More than 1T, do exponential.
        if (isExponentialFormattingEnabled(abs, options)) {
            return formatExponential(val, options);
        }

        // Abbreviated (1K, 2.5M etc)
        return abbreviate(val, options);
    }

    /* ========================= Abbreviation ========================= */

    private static String abbreviate(BigDecimal value, NumberOptionsBase<?> options) {
        BigDecimal abs = value.abs();

        BigDecimal divisor;
        String suffix;

        if (abs.compareTo(BD_QUADRILLION) >= 0) {
            divisor = BD_QUADRILLION;
            suffix = "Q";
        } else if (abs.compareTo(BD_TRILLION) >= 0) {
            divisor = BD_TRILLION;
            suffix = "T";
        } else if (abs.compareTo(BD_BILLION) >= 0) {
            divisor = BD_BILLION;
            suffix = "B";
        } else if (abs.compareTo(BD_MILLION) >= 0) {
            divisor = BD_MILLION;
            suffix = "M";
        } else {
            divisor = BD_THOUSAND;
            suffix = "K";
        }

        BigDecimal scaled = value.divide(divisor, MathContext.UNLIMITED);

        int dp = options.getDecimalPlaces();
        RoundingMode rm = options.getRoundingMode();

        BigDecimal rounded = scaled.setScale(dp, rm);

        // Prevent unit rollover caused only by rounding:
        // If abs(value) is still below the next threshold, do not allow rounded to reach 1000.
        BigDecimal nextThreshold = divisor.multiply(BD_THOUSAND);
        if (abs.compareTo(nextThreshold) < 0 && rounded.abs().compareTo(BD_THOUSAND) >= 0) {
            BigDecimal step = BigDecimal.ONE.scaleByPowerOfTen(-dp); // 10^-dp (works for dp <= 0 too)
            BigDecimal maxAbs = BD_THOUSAND.subtract(step).setScale(dp, RoundingMode.UNNECESSARY);
            rounded = (rounded.signum() < 0) ? maxAbs.negate() : maxAbs;
        }

        rounded = rounded.stripTrailingZeros();

        return formatNumber(rounded, options.toFormatOptions()) + suffix;
    }

    /* ========================= Exponential ========================= */

    private static String formatExponential(BigDecimal value, NumberOptionsBase<?> options) {
        return EXPONENTIAL_FORMAT.format(value, options);
    }

    /* ========================= Fluids ========================= */

    public static String getFluidUnit() {
        if (debugFluidUnit) return "X";
        return useForgeFluidMillibuckets ? "mB" : "L";
    }

    public static String formatFluid(Number value) {
        return formatFluid(value, new FormatOptions());
    }

    public static String formatFluid(Number value, FormatOptions options) {
        return formatNumber(value, options) + " " + getFluidUnit();
    }

    public static String formatFluidCompact(Number value) {
        return formatFluidCompact(value, new CompactOptions());
    }

    public static String formatFluidCompact(Number value, CompactOptions options) {
        return formatNumberCompact(value, options) + " " + getFluidUnit();
    }

    public static String formatFluid(FluidStack stack) {
        return formatFluid(stack.amount);
    }

    private static final CompactOptions FLUID_SLOT_OPTIONS = new CompactOptions().setCompactThreshold(10_000)
            .setDecimalPlaces(1).setRoundingMode(RoundingMode.DOWN);

    /**
     * The fluid amount drawn over a slot, for every mod to share so they all look the same. Exact up to 9,999, then
     * compact (12.3K, 999.9K, 1.5M). It never rounds up, so the text always fits a 16px slot at half scale.
     * <p>
     * No unit by default, since 1 L is 1 mB and the unit mostly just overflows the slot. Players can turn it back on
     * with {@link NumberFormatConfig#showFluidUnitInSlots}. Tooltips and other text should use
     * {@link #formatFluid(Number)} instead, which always has the unit.
     */
    public static String formatFluidSlotAmount(Number value) {
        String amount = formatNumberCompact(value, FLUID_SLOT_OPTIONS);
        return showFluidUnitInSlots ? amount + getFluidUnit() : amount;
    }

    /* ========================= Energy ========================= */

    public static String getEnergyUnit() {
        return "EU";
    }

    public static String formatEnergy(Number value) {
        return formatEnergy(value, new FormatOptions());
    }

    public static String formatEnergy(Number value, FormatOptions options) {
        return formatNumber(value, options) + " " + getEnergyUnit();
    }

    public static String formatEnergyCompact(Number value, CompactOptions options) {
        return formatNumberCompact(value, options) + " " + getEnergyUnit();
    }

    public static String formatEnergyCompact(Number value) {
        return formatEnergyCompact(value, new CompactOptions());
    }

    /* ========================= Internals ========================= */

    private static String rawNumberToString(Number value) {
        if (value instanceof BigDecimal bd) {
            // It seems BigDecimal.toString() may emit exponential notation, but
            // toPlainString() never does.
            return bd.toPlainString();
        }

        if (value instanceof BigInteger) {
            return value.toString();
        }

        if (value instanceof Double || value instanceof Float) {
            double d = value.doubleValue();
            // toPlainString avoids exponent notation.
            return BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
        }

        // Common wrappers
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) {
            return Long.toString(value.longValue());
        }

        // Fallback: best effort was made!
        return value.toString();
    }

    private static boolean isExponentialFormattingEnabled(BigDecimal absValue, NumberOptionsBase<?> options) {
        // Global flag disables exponential formatting entirely
        boolean disabledGlobally = globalDisableExponentialNotation;

        // Whether this specific number qualifies for exponential formatting
        boolean aboveThreshold = absValue.compareTo(options.getExponentialThreshold()) >= 0;

        // Whether exponential formatting is enabled for this option
        boolean enabledInOptions = options.isExponentialFormattingEnabled();

        // Exponential formatting is enabled only if all conditions are true
        return !disabledGlobally && enabledInOptions && aboveThreshold;
    }

    private static DecimalFormat getDefaultDecimalFormatter(NumberOptionsBase<?> options) {
        // Use custom locale from config if set, otherwise use system default
        Locale locale = NumberFormatConfig.getActiveLocale();

        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(locale);
        DecimalFormat df = (DecimalFormat) DecimalFormat.getInstance(locale);
        df.setDecimalFormatSymbols(symbols);
        df.setGroupingUsed(true);
        df.setMaximumFractionDigits(options.getDecimalPlaces());
        df.setRoundingMode(options.getRoundingMode());

        return df;
    }

    private static String handleSpecialCases(Number value) {
        if (value == null) return "NULL";
        if (value instanceof Double || value instanceof Float) {
            double d = value.doubleValue();
            if (Double.isNaN(d)) return "NaN";
            if (Double.isInfinite(d)) return d > 0 ? "Infinity" : "-Infinity";
        }

        if (disableFormattedNotation) return rawNumberToString(value);

        return null; // Returning null signals no special case needed.
    }

    private static String centralFormatter(String s) {
        s = s.replace("\u202F", " ");
        s = s.replace("\u00A0", " ");
        return s;
    }

    public static void postConfiguration() {
        NumberFormatConfig.syncNumberFormatting();
    }

    public static BigDecimal bigDecimalConverter(Number number) {
        if (number == null) {
            throw new IllegalArgumentException("Number cannot be null");
        }

        if (number instanceof BigDecimal bd) {
            return bd;
        }

        if (number instanceof BigInteger bi) {
            return new BigDecimal(bi);
        }

        // Preserve exact integer values (avoids > 2^53 precision issues)
        if (number instanceof Byte || number instanceof Short || number instanceof Integer || number instanceof Long) {
            return BigDecimal.valueOf(number.longValue());
        }

        // Fallback: floating-point conversion
        double d = number.doubleValue();
        if (Double.isNaN(d)) {
            throw new IllegalArgumentException("Cannot convert NaN to BigDecimal.");
        }
        if (Double.isInfinite(d)) {
            throw new IllegalArgumentException("Cannot convert Infinity to BigDecimal.");
        }

        return BigDecimal.valueOf(d);
    }

    public static String toBinaryString(int i, int minimumWidth) {
        if (minimumWidth < 1) {
            throw new IllegalArgumentException("Width must be positive.");
        }

        String binary = Integer.toBinaryString(i);
        int currentWidth = binary.length();
        if (currentWidth < minimumWidth) {
            binary = String.format("%0" + (minimumWidth - currentWidth) + "d", 0).concat(binary);
        }

        return binary;
    }

}
