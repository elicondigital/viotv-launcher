package dev.tvhome.launcher.data

/**
 * Hardware OK-hold state machine for Android TV remotes.
 * Compose UI drives this from KeyDown / KeyUp / a 450ms timer.
 */
class SelectHoldController(
    val holdMs: Long = HOLD_MS,
) {
    var longPressHandled: Boolean = false
        private set
    var timerArmed: Boolean = false
        private set

    fun onSelectDown(repeatCount: Int, isLongPress: Boolean): HoldDecision {
        if (isLongPress && !longPressHandled) {
            timerArmed = false
            longPressHandled = true
            return HoldDecision.OpenActions
        }
        if (repeatCount >= 1) {
            if (longPressHandled) return HoldDecision.Consume
            timerArmed = false
            longPressHandled = true
            return HoldDecision.OpenActions
        }
        // A fresh KeyDown (repeatCount == 0) starts a new press, even if the
        // previous KeyUp was swallowed after a hold.
        longPressHandled = false
        timerArmed = true
        return HoldDecision.StartTimer
    }

    fun onTimerFired(): HoldDecision {
        if (!timerArmed || longPressHandled) return HoldDecision.Ignore
        timerArmed = false
        longPressHandled = true
        return HoldDecision.OpenActions
    }

    fun onSelectUp(): HoldDecision {
        timerArmed = false
        return if (longPressHandled) {
            longPressHandled = false
            HoldDecision.Consume
        } else {
            HoldDecision.AllowClick
        }
    }

    fun onMenuOrInfo(): HoldDecision = HoldDecision.OpenActions

    fun reset() {
        longPressHandled = false
        timerArmed = false
    }

    companion object {
        const val HOLD_MS = 450L
    }
}

enum class HoldDecision {
    Ignore,
    StartTimer,
    OpenActions,
    Consume,
    AllowClick,
}

object EditModeLogic {
    fun tileActivateOpensActions(editMode: Boolean): Boolean = editMode

    fun backExitsEditMode(
        editMode: Boolean,
        dialogOpen: Boolean,
        reorderOpen: Boolean,
    ): Boolean = editMode && !dialogOpen && !reorderOpen
}
