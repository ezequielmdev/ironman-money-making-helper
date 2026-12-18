package com.ck8.ironmanmoneymaking.ui;

import com.ck8.ironmanmoneymaking.localization.PluginLanguage;
import java.awt.Color;
import java.awt.Font;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Visual identity aligned with CK8's Ironman Helper:
 * Dark mode RuneLite surfaces with warm metallic gold accents and crisp semantic status colors.
 */
public final class Theme
{
	public static final Color BG_DARK = ColorScheme.DARK_GRAY_COLOR;
	public static final Color CARD_BG = ColorScheme.DARKER_GRAY_COLOR;
	public static final Color HEADER_BG = new Color(28, 28, 30);
	public static final Color CARD_HIGHLIGHT_BG = new Color(40, 44, 52);
	public static final Color BORDER_SUBTLE = new Color(56, 56, 60);
	public static final Color BORDER_GOLD = new Color(185, 145, 45);

	public static final Color GOLD = new Color(245, 200, 75);
	public static final Color GOLD_BRIGHT = new Color(255, 224, 102);
	public static final Color CYAN_ACCENT = new Color(0, 200, 215);
	public static final Color TAB_ACTIVE = new Color(165, 122, 28);
	public static final Color TAB_INACTIVE = new Color(36, 36, 40);

	public static final Color GREEN_OK = new Color(90, 215, 115);
	public static final Color AMBER_WARN = new Color(245, 180, 65);
	public static final Color RED_LOCKED = new Color(235, 95, 95);
	public static final Color WILDERNESS_RED = new Color(220, 75, 75);
	public static final Color TEXT_PRIMARY = new Color(235, 235, 235);
	public static final Color TEXT_MUTED = new Color(165, 165, 172);
	public static final Color BTN_PRIMARY = new Color(40, 115, 70);
	public static final Color BTN_INFO = new Color(36, 100, 138);
	public static final Color BTN_DANGER = new Color(145, 48, 48);

	private Theme()
	{
	}

	public static Font regularFont(PluginLanguage lang)
	{
		if (lang != null && lang.usesNonLatinScript())
		{
			return new Font(Font.SANS_SERIF, Font.PLAIN, 11);
		}
		return FontManager.getRunescapeSmallFont();
	}

	public static Font boldFont(PluginLanguage lang)
	{
		if (lang != null && lang.usesNonLatinScript())
		{
			return new Font(Font.SANS_SERIF, Font.BOLD, 12);
		}
		return FontManager.getRunescapeBoldFont();
	}

	public static Font tinyFont(PluginLanguage lang)
	{
		if (lang != null && lang.usesNonLatinScript())
		{
			return new Font(Font.SANS_SERIF, Font.PLAIN, 10);
		}
		return FontManager.getRunescapeSmallFont();
	}
}
