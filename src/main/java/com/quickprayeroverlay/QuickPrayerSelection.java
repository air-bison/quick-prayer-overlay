package com.quickprayeroverlay;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.runelite.api.gameval.SpriteID;

/**
 * Selecting a quick prayer updates the varbit client-side straight away, but the prayers it conflicts with are only
 * removed once the server responds. This hides those in the meantime.
 */
class QuickPrayerSelection
{
	/**
	 * Prayers sharing a group can't be active together. Ranged and magic prayers conflict with both attack and strength
	 * prayers. Deadeye and Mystic Vigour boost defence, but can be combined with the defence prayers.
	 */
	private static final List<Set<Integer>> EXCLUSIVE_GROUPS = List.of(
		// Overhead
		Set.of(
			SpriteID.Prayeron.PROTECT_FROM_MAGIC,
			SpriteID.Prayeron.PROTECT_FROM_MISSILES,
			SpriteID.Prayeron.PROTECT_FROM_MELEE,
			SpriteID.Prayeron.RETRIBUTION,
			SpriteID.Prayeron.REDEMPTION,
			SpriteID.Prayeron.SMITE
		),
		// Defence
		Set.of(
			SpriteID.Prayeron.THICK_SKIN,
			SpriteID.Prayeron.ROCK_SKIN,
			SpriteID.Prayeron.STEEL_SKIN,
			SpriteID.Prayeron.CHIVALRY,
			SpriteID.Prayeron.PIETY,
			SpriteID.Prayeron.ZEAL,
			SpriteID.Prayeron.RIGOUR,
			SpriteID.Prayeron.AUGURY
		),
		// Attack
		Set.of(
			SpriteID.Prayeron.CLARITY_OF_THOUGHT,
			SpriteID.Prayeron.IMPROVED_REFLEXES,
			SpriteID.Prayeron.INCREDIBLE_REFLEXES,
			SpriteID.Prayeron.SHARP_EYE,
			SpriteID.Prayeron.HAWK_EYE,
			SpriteID.Prayeron.EAGLE_EYE,
			SpriteID.Prayeron.DEADEYE,
			SpriteID.Prayeron.MYSTIC_WILL,
			SpriteID.Prayeron.MYSTIC_LORE,
			SpriteID.Prayeron.MYSTIC_MIGHT,
			SpriteID.Prayeron.MYSTIC_VIGOUR,
			SpriteID.Prayeron.CHIVALRY,
			SpriteID.Prayeron.PIETY,
			SpriteID.Prayeron.ZEAL,
			SpriteID.Prayeron.RIGOUR,
			SpriteID.Prayeron.AUGURY
		),
		// Strength
		Set.of(
			SpriteID.Prayeron.BURST_OF_STRENGTH,
			SpriteID.Prayeron.SUPERHUMAN_STRENGTH,
			SpriteID.Prayeron.ULTIMATE_STRENGTH,
			SpriteID.Prayeron.SHARP_EYE,
			SpriteID.Prayeron.HAWK_EYE,
			SpriteID.Prayeron.EAGLE_EYE,
			SpriteID.Prayeron.DEADEYE,
			SpriteID.Prayeron.MYSTIC_WILL,
			SpriteID.Prayeron.MYSTIC_LORE,
			SpriteID.Prayeron.MYSTIC_MIGHT,
			SpriteID.Prayeron.MYSTIC_VIGOUR,
			SpriteID.Prayeron.CHIVALRY,
			SpriteID.Prayeron.PIETY,
			SpriteID.Prayeron.ZEAL,
			SpriteID.Prayeron.RIGOUR,
			SpriteID.Prayeron.AUGURY
		)
	);

	private int selectedMask;
	private int replacedMask;

	void reset()
	{
		selectedMask = 0;
		replacedMask = 0;
	}

	/**
	 * Updates the selection and returns it without the prayers that are being replaced.
	 */
	int update(int newMask, Collection<QuickPrayer> prayers)
	{
		if (newMask != selectedMask)
		{
			int added = newMask & ~selectedMask;
			int kept = newMask & selectedMask;
			// Without additions this is a deselection or the server's response, which is final
			replacedMask = added == 0 ? 0 : (replacedMask & newMask) | findConflicts(kept, added, prayers);
			selectedMask = newMask;
		}
		return selectedMask & ~replacedMask;
	}

	private static int findConflicts(int kept, int added, Collection<QuickPrayer> prayers)
	{
		int conflicts = 0;
		for (Set<Integer> group : EXCLUSIVE_GROUPS)
		{
			int groupMask = 0;
			for (QuickPrayer prayer : prayers)
			{
				if (group.contains(prayer.getSpriteId()))
				{
					groupMask |= 1 << prayer.getId();
				}
			}
			if ((groupMask & added) != 0)
			{
				conflicts |= groupMask & kept;
			}
		}
		return conflicts;
	}
}
