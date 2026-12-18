package com.ck8.ironmanmoneymaking.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formats GP values, percentages, and durations for compact RuneLite sidebar display.
 */
public final class GpFormatter
{
	private static final DecimalFormatSymbols US_SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);

	private GpFormatter()
	{
	}

	public static String formatCompact(long gp)
	{
		long abs = Math.abs(gp);
		String sign = gp < 0 ? "-" : "";
		if (abs >= 1_000_000_000L)
		{
			return sign + formatDecimal(abs / 1_000_000_000.0, "0.##") + "B";
		}
		if (abs >= 1_000_000L)
		{
			return sign + formatDecimal(abs / 1_000_000.0, "0.##") + "M";
		}
		if (abs >= 10_000L)
		{
			return sign + formatDecimal(abs / 1_000.0, "0.#") + "k";
		}
		if (abs >= 1_000L)
		{
			return sign + formatDecimal(abs / 1_000.0, "0.##") + "k";
		}
		return sign + abs;
	}

	public static String formatWithUnit(long gp)
	{
		return formatCompact(gp) + " GP";
	}

	public static String formatPerHour(long gpPerHour)
	{
		return formatCompact(gpPerHour) + " GP/hr";
	}

	public static String formatSignedCompact(long gp)
	{
		if (gp > 0)
		{
			return "+" + formatCompact(gp);
		}
		return formatCompact(gp);
	}

	public static String formatExact(long gp)
	{
		DecimalFormat df = new DecimalFormat("#,###", US_SYMBOLS);
		return df.format(gp) + " GP";
	}

	public static String formatDurationMinutes(double minutes)
	{
		if (minutes <= 0)
		{
			return "<1m";
		}
		long totalMinutes = Math.round(minutes);
		long hours = totalMinutes / 60;
		long rem = totalMinutes % 60;
		if (hours <= 0)
		{
			return rem + "m";
		}
		if (rem == 0)
		{
			return hours + "h";
		}
		return hours + "h " + rem + "m";
	}

	public static String formatDurationSeconds(long seconds)
	{
		if (seconds <= 0)
		{
			return "00:00";
		}
		long h = seconds / 3600;
		long m = (seconds % 3600) / 60;
		long s = seconds % 60;
		if (h > 0)
		{
			return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
		}
		return String.format(Locale.US, "%02d:%02d", m, s);
	}

	public static String formatPercent(double ratio)
	{
		return formatDecimal(ratio * 100.0, "0.#") + "%";
	}

	private static String formatDecimal(double value, String pattern)
	{
		DecimalFormat df = new DecimalFormat(pattern, US_SYMBOLS);
		return df.format(value);
	}
}
