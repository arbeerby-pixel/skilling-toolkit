package com.arber.skillingtoolkit;

/** Room left in the Motherlode Mine sack, counting the pay-dirt you still carry. */
final class MotherlodeSack
{
	static final int SIZE = 108;
	static final int LARGE_SIZE = 189;

	private MotherlodeSack()
	{
	}

	static int capacity(boolean upgraded)
	{
		return upgraded ? LARGE_SIZE : SIZE;
	}

	/** Pay-dirt you can still mine before the sack cannot take what you carry. */
	static int roomLeft(int inSack, int carried, int capacity)
	{
		return Math.max(0, capacity - Math.max(0, inSack) - Math.max(0, carried));
	}

	/** Carried pay-dirt would fill the sack, so mining more only wastes inventory space. */
	static boolean full(int inSack, int carried, int capacity)
	{
		return carried > 0 && roomLeft(inSack, carried, capacity) == 0;
	}

	static String format(int inSack, int capacity)
	{
		return Math.max(0, inSack) + "/" + capacity;
	}
}
