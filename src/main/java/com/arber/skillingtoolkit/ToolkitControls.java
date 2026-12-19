package com.arber.skillingtoolkit;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** Local styling only: the client look and feel can otherwise supply bright native controls. */
final class ToolkitControls
{
	private static final Color SURFACE = new Color(46, 46, 46);
	private static final Color TEXT = new Color(218, 215, 205);
	private static final Icon DOWN = new Arrow(SwingConstants.SOUTH);
	private static final Icon RIGHT = new Arrow(SwingConstants.EAST);

	private ToolkitControls()
	{
	}

	static JButton button(String text)
	{
		JButton button = new JButton(text);
		button.setUI(new BasicButtonUI()
		{
			@Override
			public void paint(Graphics graphics, javax.swing.JComponent component)
			{
				if (button.getModel().isRollover())
				{
					graphics.setColor(button.getBackground().brighter());
					graphics.fillRect(0, 0, button.getWidth(), button.getHeight());
				}
				super.paint(graphics, component);
			}
		});
		button.setOpaque(true);
		button.setFocusable(false);
		button.setBorder(BorderFactory.createEmptyBorder(5, 3, 5, 3));
		button.setBackground(SURFACE);
		button.setForeground(TEXT);
		button.setFont(FontManager.getRunescapeFont());
		button.setRolloverEnabled(true);
		return button;
	}

	static void disclosure(JButton button, boolean open)
	{
		button.setIcon(open ? DOWN : RIGHT);
		button.setHorizontalAlignment(SwingConstants.LEFT);
		button.setIconTextGap(6);
		button.getAccessibleContext().setAccessibleDescription(open ? "Expanded" : "Collapsed");
	}

	static <T> JComboBox<T> choice(T[] options)
	{
		JComboBox<T> box = new JComboBox<>(options);
		box.setUI(new BasicComboBoxUI()
		{
			@Override
			public void paintCurrentValueBackground(Graphics graphics, Rectangle bounds, boolean focused)
			{
				graphics.setColor(SURFACE);
				graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
			}

			@Override
			protected JButton createArrowButton()
			{
				JButton arrow = button("");
				arrow.setIcon(DOWN);
				arrow.setBackground(SURFACE);
				return arrow;
			}
		});
		box.setFocusable(false);
		box.setFont(FontManager.getRunescapeFont());
		box.setBackground(SURFACE);
		box.setForeground(TEXT);
		box.setBorder(BorderFactory.createLineBorder(new Color(24, 24, 24)));
		box.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public boolean isOpaque()
			{
				return true;
			}

			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus)
			{
				super.getListCellRendererComponent(list, value, index, selected, false);
				setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 2));
				setBackground(selected ? ColorScheme.BRAND_ORANGE : SURFACE);
				setForeground(selected ? Color.BLACK : TEXT);
				return this;
			}
		});
		return box;
	}

	static JCheckBox toggle(String text, boolean selected)
	{
		JCheckBox check = new JCheckBox(text, selected);
		check.setIcon(new SwitchIcon());
		check.setIconTextGap(7);
		check.setFont(FontManager.getRunescapeFont());
		check.setBorder(BorderFactory.createEmptyBorder(4, 3, 4, 0));
		check.setForeground(TEXT);
		check.setFocusable(false);
		check.setRolloverEnabled(true);
		return check;
	}

	private static final class SwitchIcon implements Icon
	{
		@Override
		public int getIconWidth()
		{
			return 24;
		}

		@Override
		public int getIconHeight()
		{
			return 12;
		}

		@Override
		public void paintIcon(Component component, Graphics graphics, int x, int y)
		{
			JCheckBox check = (JCheckBox) component;
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			boolean on = check.isSelected();
			Color track = on ? ColorScheme.BRAND_ORANGE : new Color(70, 70, 70);
			g.setColor(check.getModel().isRollover() ? track.brighter() : track);
			g.fillRoundRect(x, y, 24, 12, 12, 12);
			g.setColor(on ? new Color(51, 35, 13) : new Color(158, 158, 158));
			g.fillOval(x + (on ? 14 : 2), y + 2, 8, 8);
			g.dispose();
		}
	}

	private static final class Arrow implements Icon
	{
		private final int direction;

		private Arrow(int direction)
		{
			this.direction = direction;
		}

		@Override
		public int getIconWidth()
		{
			return 9;
		}

		@Override
		public int getIconHeight()
		{
			return 9;
		}

		@Override
		public void paintIcon(Component component, Graphics g, int x, int y)
		{
			g.setColor(component.getForeground());
			if (direction == SwingConstants.SOUTH)
			{
				g.drawLine(x, y + 2, x + 4, y + 6);
				g.drawLine(x + 4, y + 6, x + 8, y + 2);
			}
			else
			{
				g.drawLine(x + 2, y, x + 6, y + 4);
				g.drawLine(x + 6, y + 4, x + 2, y + 8);
			}
		}
	}
}
