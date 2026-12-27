package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectHoldControllerTest {
    @Test
    fun shortPressAllowsClickAndDoesNotOpenActions() {
        val hold = SelectHoldController()
        assertEquals(HoldDecision.StartTimer, hold.onSelectDown(repeatCount = 0, isLongPress = false))
        assertEquals(HoldDecision.AllowClick, hold.onSelectUp())
        assertFalse(hold.longPressHandled)
        assertFalse(hold.timerArmed)
    }

    @Test
    fun timerOpensActionsAndKeyUpIsConsumed() {
        val hold = SelectHoldController()
        hold.onSelectDown(repeatCount = 0, isLongPress = false)
        assertEquals(HoldDecision.OpenActions, hold.onTimerFired())
        assertTrue(hold.longPressHandled)
        assertEquals(HoldDecision.Consume, hold.onSelectUp())
        assertFalse(hold.longPressHandled)
    }

    @Test
    fun keyRepeatOrNativeLongPressOpensActionsImmediately() {
        val repeat = SelectHoldController()
        repeat.onSelectDown(repeatCount = 0, isLongPress = false)
        assertEquals(HoldDecision.OpenActions, repeat.onSelectDown(repeatCount = 1, isLongPress = false))
        assertEquals(HoldDecision.Consume, repeat.onSelectUp())

        val native = SelectHoldController()
        assertEquals(HoldDecision.OpenActions, native.onSelectDown(repeatCount = 0, isLongPress = true))
        assertEquals(HoldDecision.Ignore, native.onTimerFired())
        assertEquals(HoldDecision.Consume, native.onSelectUp())
    }

    @Test
    fun menuAndInfoOpenActions() {
        val hold = SelectHoldController()
        assertEquals(HoldDecision.OpenActions, hold.onMenuOrInfo())
    }

    @Test
    fun timerAfterReleaseDoesNothing() {
        val hold = SelectHoldController()
        hold.onSelectDown(repeatCount = 0, isLongPress = false)
        hold.onSelectUp()
        assertEquals(HoldDecision.Ignore, hold.onTimerFired())
    }

    @Test
    fun swallowedKeyUpAfterHoldDoesNotBlockTheNextPress() {
        val hold = SelectHoldController()
        hold.onSelectDown(repeatCount = 0, isLongPress = false)
        assertEquals(HoldDecision.OpenActions, hold.onTimerFired())
        assertTrue(hold.longPressHandled)
        assertEquals(HoldDecision.StartTimer, hold.onSelectDown(repeatCount = 0, isLongPress = false))
        assertEquals(HoldDecision.AllowClick, hold.onSelectUp())
    }

    @Test
    fun repeatsAfterLongPressAreConsumedWithoutOpeningAgain() {
        val hold = SelectHoldController()
        hold.onSelectDown(repeatCount = 0, isLongPress = false)
        assertEquals(HoldDecision.OpenActions, hold.onTimerFired())
        assertEquals(HoldDecision.Consume, hold.onSelectDown(repeatCount = 2, isLongPress = false))
        assertEquals(HoldDecision.Consume, hold.onSelectUp())
    }

    @Test
    fun editModeShortOkOpensActionsAndBackExitsEditMode() {
        assertTrue(EditModeLogic.tileActivateOpensActions(editMode = true))
        assertFalse(EditModeLogic.tileActivateOpensActions(editMode = false))
        assertTrue(EditModeLogic.backExitsEditMode(editMode = true, dialogOpen = false, reorderOpen = false))
        assertFalse(EditModeLogic.backExitsEditMode(editMode = true, dialogOpen = true, reorderOpen = false))
        assertFalse(EditModeLogic.backExitsEditMode(editMode = true, dialogOpen = false, reorderOpen = true))
        assertFalse(EditModeLogic.backExitsEditMode(editMode = false, dialogOpen = false, reorderOpen = false))
    }
}
