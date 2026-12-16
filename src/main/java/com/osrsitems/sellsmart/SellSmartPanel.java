package com.osrsitems.sellsmart;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class SellSmartPanel extends PluginPanel
{
	static final Color GAIN = new Color(0x4C, 0xC2, 0x5F);
	private static final Color NEUTRAL = new Color(0xDC, 0xDC, 0xDC);
	private static final Color DETAIL = new Color(0xA5, 0xA5, 0xA5);

	private final BiConsumer<Integer, JLabel> iconLoader;
	private final IntConsumer opener;
	private final JLabel status = new JLabel();
	private final JPanel list = new JPanel();
	static final String LOGGED_OUT = "Log in to see ideas.";

	final JScrollPane scroll;

	SellSmartPanel(BiConsumer<Integer, JLabel> iconLoader, IntConsumer opener)
	{
		super(false);
		this.iconLoader = iconLoader;
		this.opener = opener;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(8, 8, 8, 8));

		JPanel top = new JPanel(new GridLayout(0, 1, 0, 2));
		top.setOpaque(false);
		JLabel title = new JLabel("Sell Smart");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		top.add(title);
		status.setFont(FontManager.getRunescapeSmallFont());
		status.setForeground(DETAIL);
		top.add(status);
		top.setBorder(new EmptyBorder(0, 0, 8, 0));
		add(top, BorderLayout.NORTH);

		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		JPanel holder = new JPanel(new BorderLayout());
		holder.setOpaque(false);
		holder.add(list, BorderLayout.NORTH);
		scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
			ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(null);
		scroll.getViewport().setBackground(ColorScheme.DARK_GRAY_COLOR);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		add(scroll, BorderLayout.CENTER);
		showLoggedOut();
	}

	void showLoggedOut()
	{
		list.removeAll();
		status.setText(html(LOGGED_OUT));
		revalidate();
		repaint();
	}

	String statusText()
	{
		return status.getText();
	}

	int rowCount()
	{
		return list.getComponentCount();
	}

	void show(List<Advice> advice, boolean bankSeen)
	{
		list.removeAll();
		long gains = advice.stream().filter(Advice::isGain).count();
		String scope = bankSeen ? "your bank and inventory" : "your inventory (open your bank to add it)";
		if (gains == 0)
		{
			status.setText(html("Nothing to gain in " + scope + ". Values are after GE tax."));
		}
		else
		{
			status.setText(html("Up to <font color='#4CC25F'>+" + Advisor.fmt(Advisor.totalGain(advice))
				+ " gp</font> from " + gains + (gains == 1 ? " idea" : " ideas") + " in " + scope
				+ ". Values are after GE tax."));
		}
		boolean headerAdded = false;
		for (Advice a : advice)
		{
			if (!a.isGain() && !headerAdded)
			{
				headerAdded = true;
				JLabel section = new JLabel("Can't sell as is");
				section.setFont(FontManager.getRunescapeBoldFont());
				section.setForeground(Color.WHITE);
				JPanel sectionRow = new JPanel(new BorderLayout());
				sectionRow.setOpaque(false);
				sectionRow.setBorder(new EmptyBorder(8, 0, 4, 0));
				sectionRow.add(section, BorderLayout.WEST);
				list.add(sectionRow);
			}
			list.add(row(a));
			list.add(javax.swing.Box.createRigidArea(new Dimension(0, 4)));
		}
		revalidate();
		repaint();
	}

	private JPanel row(Advice a)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

		JLabel icon = new JLabel();
		icon.setPreferredSize(new Dimension(36, 32));
		icon.setVerticalAlignment(SwingConstants.TOP);
		iconLoader.accept(a.itemId, icon);
		row.add(icon, BorderLayout.WEST);

		JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);

		JLabel name = new JLabel(html(escape(a.title)));
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		name.setAlignmentX(LEFT_ALIGNMENT);
		text.add(name);

		JLabel gain = new JLabel(html(escape(a.headline())));
		gain.setFont(FontManager.getRunescapeBoldFont());
		gain.setForeground(a.isGain() ? GAIN : NEUTRAL);
		gain.setAlignmentX(LEFT_ALIGNMENT);
		text.add(gain);

		JLabel action = new JLabel(html(escape(a.action)));
		action.setFont(FontManager.getRunescapeSmallFont());
		action.setForeground(new Color(0xFF, 0x98, 0x1F));
		action.setAlignmentX(LEFT_ALIGNMENT);
		text.add(action);

		StringBuilder sb = new StringBuilder();
		for (String d : a.details)
		{
			if (sb.length() > 0)
			{
				sb.append("<br>");
			}
			sb.append(escape(d));
		}
		JLabel details = new JLabel(html(sb.toString()));
		details.setFont(FontManager.getRunescapeSmallFont().deriveFont(Font.PLAIN));
		details.setForeground(DETAIL);
		details.setAlignmentX(LEFT_ALIGNMENT);
		text.add(details);
		row.add(text, BorderLayout.CENTER);

		row.setToolTipText("Open " + a.title + " on osrsitems.com");
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				opener.accept(a.linkId);
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		});
		return row;
	}

	private static String html(String s)
	{
		return "<html><div style='width:128px'>" + s + "</div></html>";
	}

	private static String escape(String s)
	{
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
