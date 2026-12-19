package com.arber.skillingtoolkit;

import java.util.Set;
import net.runelite.client.game.FishingSpot;

public enum FishingTarget
{
	OFF("Off"),
	ALL("All spots"),
	SHRIMP("Shrimp / bait", FishingSpot.SHRIMP, FishingSpot.TUTORIAL_SHRIMP),
	SALMON("Salmon / trout / pike", FishingSpot.SALMON),
	LOBSTER("Lobster/tuna/swordfish", FishingSpot.LOBSTER, FishingSpot.ETCETERIA_LOBSTER),
	SHARK("Shark / bass", FishingSpot.SHARK),
	BARBARIAN("Barbarian fishing", FishingSpot.BARB_FISH),
	MONKFISH("Monkfish", FishingSpot.MONKFISH),
	KARAMBWAN("Karambwan", FishingSpot.KARAMBWAN, FishingSpot.QUEST_TAI_BWO_WANNAI_TRIO),
	KARAMBWANJI("Karambwanji", FishingSpot.KARAMBWANJI),
	ANGLERFISH("Anglerfish", FishingSpot.ANGLERFISH),
	MINNOW("Minnow", FishingSpot.MINNOW),
	DARK_CRAB("Dark crab", FishingSpot.DARK_CRAB),
	INFERNAL_EEL("Infernal eel", FishingSpot.INFERNAL_EEL),
	SACRED_EEL("Sacred eel", FishingSpot.SACRED_EEL),
	LAVA_EEL("Lava eel", FishingSpot.LAVA_EEL),
	CAVE_EEL("Cave / slimy eel", FishingSpot.CAVE_EEL, FishingSpot.SLIMY_EEL, FishingSpot.CAMDOZAAL_CAVE_EEL),
	AERIAL("Aerial fishing", FishingSpot.COMMON_TENCH),
	TEMPOROSS("Harpoonfish", FishingSpot.HARPOONFISH),
	CAMDOZAAL("Camdozaal", FishingSpot.CAMDOZAAL_TETRA, FishingSpot.CAMDOZAAL_CAVE_EEL),
	SQUID("Squid", FishingSpot.SQUID);

	private final String label;
	private final Set<FishingSpot> spots;

	FishingTarget(String label, FishingSpot... spots)
	{
		this.label = label;
		this.spots = Set.of(spots);
	}

	boolean matches(FishingSpot spot)
	{
		return spot != null && (this == ALL || spots.contains(spot));
	}

	@Override
	public String toString()
	{
		return label;
	}
}
