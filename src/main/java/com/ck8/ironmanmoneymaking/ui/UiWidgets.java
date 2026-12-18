package com.ck8.ironmanmoneymaking.ui;

import com.ck8.ironmanmoneymaking.localization.PluginLanguage;
import com.ck8.ironmanmoneymaking.requirements.RequirementStatus;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import net.runelite.client.ui.DynamicGridLayout;

/**
 * Reusable compact dark/gold Swing widgets sized cleanly for RuneLite's 225px sidebar.
 * Uses BorderLayout.CENTER (shrinking + ellipsis + tooltip) paired with BorderLayout.EAST
 * so left labels and right values can NEVER overlap horizontally.
 */
public final class UiWidgets
{
	private UiWidgets()
	{
	}

	public static JPanel createCard(Color borderColor)
	{
		JPanel card = new JPanel(new DynamicGridLayout(0, 1, 0, 3));
		card.setBackground(Theme.CARD_BG);
		card.setBorder(new CompoundBorder(
			new LineBorder(borderColor != null ? borderColor : Theme.BORDER_SUBTLE, 1),
			new EmptyBorder(6, 6, 6, 6)
		));
		return card;
	}

	public static JLabel createWrapLabel(String text, Color color, boolean bold, PluginLanguage lang)
	{
		JLabel label = new JLabel(toHtml(text));
		label.setForeground(color != null ? color : Theme.TEXT_PRIMARY);
		label.setFont(bold ? Theme.boldFont(lang) : Theme.regularFont(lang));
		return label;
	}

	public static JLabel createSectionHeader(String title, PluginLanguage lang)
	{
		JLabel lbl = new JLabel(toHtml(title));
		lbl.setForeground(Theme.GOLD_BRIGHT);
		lbl.setFont(Theme.boldFont(lang));
		lbl.setBorder(new EmptyBorder(4, 2, 2, 2));
		return lbl;
	}

	/**
	 * Two-column metric row guaranteed never to overlap:
	 * - Left label sits in BorderLayout.CENTER (auto-shrinks with ellipsis + full tooltip)
	 * - Right value sits in BorderLayout.EAST (always fully visible)
	 */
	public static JPanel createMetricRow(String label, String value, Color valueColor, PluginLanguage lang)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);

		JLabel left = new JLabel(label != null ? label : "");
		left.setForeground(Theme.TEXT_MUTED);
		left.setFont(Theme.regularFont(lang));
		left.setToolTipText(label);
		left.setMinimumSize(new Dimension(0, 0));

		JLabel right = new JLabel(value != null ? value : "");
		right.setForeground(valueColor != null ? valueColor : Theme.TEXT_PRIMARY);
		right.setFont(Theme.boldFont(lang));
		right.setHorizontalAlignment(SwingConstants.RIGHT);
		right.setToolTipText(value);

		row.add(left, BorderLayout.CENTER);
		row.add(right, BorderLayout.EAST);
		return row;
	}

	/**
	 * Two-line title + highlighted metric block for long entity names (methods, shops, items, revenants)
	 * so neither the title nor the GP/hr value is ever truncated or overlapped.
	 */
	public static JPanel createTitledValueBlock(String title, Color titleColor, String badgeLeft, String valueRight, Color valueColor, PluginLanguage lang)
	{
		JPanel block = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		block.setOpaque(false);
		block.add(createWrapLabel(title, titleColor != null ? titleColor : Theme.GOLD_BRIGHT, true, lang));
		block.add(createMetricRow(badgeLeft, valueRight, valueColor, lang));
		return block;
	}

	public static JButton createButton(String text, Color bg, PluginLanguage lang)
	{
		JButton btn = new JButton(text);
		btn.setBackground(bg);
		btn.setForeground(Color.WHITE);
		btn.setFont(Theme.regularFont(lang));
		btn.setFocusPainted(false);
		btn.setMargin(new Insets(2, 5, 2, 5));
		btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btn.setBorder(new CompoundBorder(
			BorderFactory.createLineBorder(new Color(20, 20, 22)),
			new EmptyBorder(3, 5, 3, 5)
		));
		return btn;
	}

	public static JButton createTabButton(String text, boolean active, PluginLanguage lang)
	{
		JButton btn = new JButton(text);
		btn.setBackground(active ? Theme.TAB_ACTIVE : Theme.TAB_INACTIVE);
		btn.setForeground(active ? Color.WHITE : Theme.TEXT_MUTED);
		btn.setFont(Theme.tinyFont(lang));
		btn.setFocusPainted(false);
		btn.setMargin(new Insets(1, 2, 1, 2));
		btn.setPreferredSize(new Dimension(62, 22));
		btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btn.setBorder(BorderFactory.createLineBorder(active ? Theme.GOLD : Theme.BORDER_SUBTLE));
		return btn;
	}

	public static Color statusColor(RequirementStatus status)
	{
		if (status == null)
		{
			return Theme.TEXT_MUTED;
		}
		switch (status)
		{
			case AVAILABLE:
				return Theme.GREEN_OK;
			case ALMOST_UNLOCKED:
			case MISSING_CAPITAL:
			case UNKNOWN_REQUIREMENTS:
				return Theme.AMBER_WARN;
			case MISSING_SUPPLIES:
			case MISSING_EQUIPMENT:
			case LOCKED:
			case NOT_RECOMMENDED_FOR_ACCOUNT_MODE:
			default:
				return Theme.RED_LOCKED;
		}
	}

	public static String toHtml(String plainText)
	{
		if (plainText == null)
		{
			return "";
		}
		String escaped = plainText
			.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;")
			.replace("\n", "<br/>");
		return "<html><body style='width: 145px;'>" + escaped + "</body></html>";
	}
}
