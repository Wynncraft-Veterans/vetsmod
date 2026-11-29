package org.wynnvets.extras.sudoku;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * Pins {@link SudokuGrid#solve} on puzzles that take some searching, and that it gives up on one
 * the game has no time for: a hint asks it on the render thread, about a puzzle a server sent.
 */
class SudokuGridTest {

    private static int[] solve(String givens) {
        return assertTimeoutPreemptively(
                Duration.ofSeconds(10), () -> SudokuGrid.solve(SudokuGrid.parse(givens)));
    }

    @Test
    void aHardPuzzleIsSolvedAroundItsGivens() {
        for (String givens :
                new String[] {
                    "800000000003600000070090200050007000000045700000100030001000068008500010090000400",
                    "000000010400000000020000000000050407008000300001090000300400200050100000000806000",
                    "000000000000003085001020000000507000004000100090000000500000073002010000000040009"
                }) {
            int[] solved = solve(givens);
            assertTrue(SudokuGrid.obeysTheRules(solved), givens);
            for (int i = 0; i < SudokuGrid.CELLS; i++) {
                if (givens.charAt(i) != '0') assertEquals(givens.charAt(i) - '0', solved[i]);
            }
        }
    }

    @Test
    void aPuzzleWithoutASolutionHasNone() {
        assertNull(
                solve(
                        "110000000000000000000000000000000000000000000"
                                + "000000000000000000000000000000000000"));
    }

    @Test
    void aPuzzleThatWouldTakeFarTooLongIsGivenUpOn() {
        assertNull(
                solve(
                        "000005080000601043000000000010500000000106000"
                                + "300000005530000061000000004000000000"));
    }
}
