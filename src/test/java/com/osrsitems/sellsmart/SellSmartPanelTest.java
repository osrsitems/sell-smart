package com.osrsitems.sellsmart;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import javax.swing.ScrollPaneConstants;
import org.junit.Test;

public class SellSmartPanelTest
{
	private static Advice row(String title)
	{
		return new Advice(Advice.Type.DECANT, 1, title, "Decant 1 into (4)", 0, 5_000, 1,
			Collections.singletonList("detail"), new HashSet<>(Arrays.asList(1)));
	}

	@Test
	public void startsLoggedOutAndClearsRowsOnLogout()
	{
		SellSmartPanel panel = new SellSmartPanel((id, label) ->
		{
		}, id ->
		{
		});
		assertTrue(panel.statusText().contains(SellSmartPanel.LOGGED_OUT));
		assertEquals(0, panel.rowCount());

		panel.show(Arrays.asList(row("A"), row("B")), true);
		assertTrue(panel.rowCount() > 0);
		assertTrue(panel.statusText().contains("+10,000 gp"));

		panel.showLoggedOut();
		assertEquals(0, panel.rowCount());
		assertTrue(panel.statusText().contains(SellSmartPanel.LOGGED_OUT));
	}

	@Test
	public void rowsScrollVerticallyOnly()
	{
		SellSmartPanel panel = new SellSmartPanel((id, label) ->
		{
		}, id ->
		{
		});
		assertEquals(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER, panel.scroll.getHorizontalScrollBarPolicy());
		assertEquals(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, panel.scroll.getVerticalScrollBarPolicy());
	}
}
