package app.swipegallery.domain.model

enum class DecisionState { Keep, PendingDelete }

data class Decision(
    val assetId: Long,
    val state: DecisionState,
    val decidedAtMillis: Long
)
