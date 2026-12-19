package com.arber.skillingtoolkit;

import java.util.HashSet;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OverlayMarkerTest
{
	@Test
	public void knownNeighbouringPatchesAreNeverMergedOrClearedTogether()
	{
		for (FarmingPatch[] pair : new FarmingPatch[][] {
			{FarmingPatch.ARDY_HERB, FarmingPatch.ARDY_FLOWER},
			{FarmingPatch.MORY_HERB, FarmingPatch.MORY_FLOWER},
			{FarmingPatch.CATHERBY_ALLOTMENT_NORTH, FarmingPatch.CATHERBY_ALLOTMENT_SOUTH}})
		{
			Set<WorldPoint> points = new HashSet<>();
			points.add(pair[0].getTile());
			assertFalse(SkillingToolkitOverlay.hasNearbyMarker(points, pair[1].getTile()));
			assertTrue(SkillingToolkitOverlay.hasNearbyMarker(points, pair[0].getTile()));
			assertFalse(SkillingToolkitPlugin.removeTrackedMarker(points, pair[1].getTile()));
			assertTrue(points.contains(pair[0].getTile()));
		}
	}

	@Test
	public void nearbyCompostMarkersAreMerged()
	{
		Set<WorldPoint> rendered = new HashSet<>();
		rendered.add(new WorldPoint(3200, 3200, 0));

		assertTrue(SkillingToolkitOverlay.hasNearbyMarker(rendered, new WorldPoint(3204, 3203, 0)));
		assertFalse(SkillingToolkitOverlay.hasNearbyMarker(rendered, new WorldPoint(3206, 3200, 0)));
		assertFalse(SkillingToolkitOverlay.hasNearbyMarker(rendered, new WorldPoint(3200, 3200, 1)));
	}
}
