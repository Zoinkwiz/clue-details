package com.cluedetails.bank.banktab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The server acts on a menu option's index rather than its text, so options must never shift slots.
 */
public class ClueBankTabTest
{
	@ParameterizedTest
	@CsvSource({"0, 1", "1, 5", "2, 10", "3, 14", "4, All"})
	void withdrawOptionsKeepTheirSlotsForEveryQuantityType(int quantityType, String defaultQuantity)
	{
		String[] actions = ClueBankTab.getWithdrawActions(quantityType, 14, true, true, true);

		assertArrayEquals(new String[]{
			"Withdraw-" + defaultQuantity,
			quantityType == 0 ? null : "Withdraw-1",
			"Withdraw-5",
			"Withdraw-10",
			"Withdraw-14",
			"Withdraw-X",
			"Withdraw-All",
			"Withdraw-All-but-1",
			"Configure-Charges",
			"Placeholder",
			"Examine"
		}, actions);
	}

	@Test
	void unavailableOptionsLeaveTheirSlotsEmpty()
	{
		String[] actions = ClueBankTab.getWithdrawActions(0, 0, false, false, true);

		assertNull(actions[4]);
		assertEquals("Withdraw-X", actions[5]);
		assertNull(actions[8]);
		assertNull(actions[9]);
		assertEquals("Examine", actions[10]);
	}
}
