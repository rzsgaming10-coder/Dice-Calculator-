package com.example

import com.example.model.DiceMath
import com.example.model.DiceOrientation
import com.example.model.DieHandedness
import com.example.model.MoveDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiceOrientationTest {

    @Test
    fun all24OrientationsAreReachableAndValid() {
        for (handedness in DieHandedness.entries) {
            val start = DiceOrientation.default(handedness)
            assertTrue(start.isValid(handedness))

            val visited = mutableSetOf(start)
            val queue = ArrayDeque<DiceOrientation>()
            queue.add(start)

            val discreteMoves = MoveDirection.entries.filter { it != MoveDirection.SHAKE }
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (move in discreteMoves) {
                    val next = cur.applyMove(move)
                    assertTrue("Invalid after $move: $next", next.isValid(handedness))
                    if (visited.add(next)) {
                        queue.add(next)
                    }
                }
            }
            assertEquals("Expected exact 24 proper cube rotations for $handedness", 24, visited.size)
        }
    }

    @Test
    fun fourConsecutiveIdenticalRotationsReturnToStart() {
        val start = DiceOrientation.fromTopAndFront(2, 3, DieHandedness.RIGHT_HANDED)!!
        val discreteMoves = MoveDirection.entries.filter { it != MoveDirection.SHAKE }
        for (move in discreteMoves) {
            var cur = start
            repeat(4) { cur = cur.applyMove(move) }
            assertEquals("Four $move moves should return to start", start, cur)
        }
    }

    @Test
    fun inverseMovesCancelOut() {
        val start = DiceOrientation.fromTopAndFront(4, 2, DieHandedness.RIGHT_HANDED)!!
        assertEquals(start, start.applyMove(MoveDirection.FLIP_UP).applyMove(MoveDirection.FLIP_DOWN))
        assertEquals(start, start.applyMove(MoveDirection.ROLL_LEFT).applyMove(MoveDirection.ROLL_RIGHT))
        assertEquals(start, start.applyMove(MoveDirection.SPIN_CW).applyMove(MoveDirection.SPIN_CCW))
    }

    @Test
    fun oppositePairRejectedInSolver() {
        assertNull(DiceOrientation.fromTopAndFront(1, 6, DieHandedness.RIGHT_HANDED))
        assertNull(DiceOrientation.fromTopAndFront(2, 5, DieHandedness.LEFT_HANDED))
        assertNull(DiceOrientation.fromTopAndFront(3, 3, DieHandedness.RIGHT_HANDED))
    }

    @Test
    fun rightAndLeftHandedMirrorCorrectly() {
        val rh = DiceOrientation.fromTopAndFront(1, 2, DieHandedness.RIGHT_HANDED)
        val lh = DiceOrientation.fromTopAndFront(1, 2, DieHandedness.LEFT_HANDED)
        assertNotNull(rh)
        assertNotNull(lh)
        assertEquals(3, rh!!.right)
        assertEquals(4, rh.left)
        assertEquals(4, lh!!.right)
        assertEquals(3, lh.left)
    }

    @Test
    fun multiDieProbabilityExactForTwoDiceSum7() {
        val p = DiceMath.sumProbability(diceCount = 2, targetSum = 7)
        assertEquals(6.0 / 36.0, p, 1e-6)
        assertEquals(7.0, DiceMath.expectedValue(2), 1e-6)
    }
}
