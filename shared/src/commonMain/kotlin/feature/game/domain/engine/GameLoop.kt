package feature.game.domain.engine

import androidx.compose.ui.geometry.Offset
import feature.game.domain.input.InputCommand
import feature.game.domain.input.InputSource
import feature.game.domain.input.PowerMove
import feature.game.domain.model.GameWorld
import feature.game.domain.model.RikishiBody
import feature.game.domain.physics.PhysicsEngine
import feature.game.domain.physics.PhysicsEvent
import feature.game.domain.physics.PhysicsResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.time.TimeSource

/**
 * The central game loop. Runs a fixed-timestep coroutine that:
 * 1. Drains pending [InputCommand]s from both input sources.
 * 2. Advances the [PhysicsEngine] by one tick.
 * 3. Emits the new [GameWorld] state and any [PhysicsEvent]s.
 *
 * Ownership: instantiated as a singleton by DI and injected into [GameViewModel].
 * The ViewModel controls start/stop/reset; composables only submit input.
 */
class GameLoop(
    private val physics: PhysicsEngine = PhysicsEngine,
    private val tickMs: Long = TICK_MS,
) {
    private val _worldState = MutableStateFlow<GameWorld?>(null)

    /** Latest physics world state. Null until [start] is called. */
    val worldState: StateFlow<GameWorld?> = _worldState.asStateFlow()

    private val _activePushLungePlayerId = MutableStateFlow<String?>(null)

    /** Player performing the current push lunge, or null when neither player is lunging. */
    val activePushLungePlayerId: StateFlow<String?> = _activePushLungePlayerId.asStateFlow()

    private val _activePullPlayerId = MutableStateFlow<String?>(null)

    /** Player currently pulling and turning an opponent, or null when no pull is in contact. */
    val activePullPlayerId: StateFlow<String?> = _activePullPlayerId.asStateFlow()

    private val _worldFrames = MutableSharedFlow<GameWorld>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** Every physics frame, including frames whose world positions are unchanged. */
    val worldFrames: SharedFlow<GameWorld> = _worldFrames.asSharedFlow()

    private val _physicsEvents = MutableSharedFlow<PhysicsEvent>(extraBufferCapacity = 64)

    /** Stream of physics events (boundary violations, collisions). */
    val physicsEvents: SharedFlow<PhysicsEvent> = _physicsEvents.asSharedFlow()

    // Unlimited capacity so input producers never block or drop commands.
    private val inputChannel = Channel<InputCommand>(capacity = Channel.UNLIMITED)
    private val rapidTapChannel = Channel<RapidTapCommand>(capacity = Channel.UNLIMITED)
    private val powerMoveChannel = Channel<PowerMoveCommand>(capacity = Channel.UNLIMITED)
    private val rapidTapStateByPlayer = mutableMapOf<String, RapidTapState>()
    private val inputTimeOrigin = TimeSource.Monotonic.markNow()

    private var loopJob: Job? = null
    private var activePowerMove: PowerMoveAction? = null
    private var powerMovePending = false

    // Player IDs whose DIRECT_DRAG commands should be discarded (set during damage reset,
    // cleared when the drag gesture ends so the position can't be pushed back immediately).
    private val dragBlockedPlayers = mutableSetOf<String>()

    /** Submit an input command from any source. Non-blocking, thread-safe. */
    fun submitInput(command: InputCommand) {
        if (command.source == InputSource.DIRECT_DRAG && command.playerId in dragBlockedPlayers) return
        inputChannel.trySend(command)
    }

    /** Queues a directional joystick tap for possible contact-only pushing power. */
    fun submitRapidTap(playerId: String, direction: Offset) {
        if (direction == Offset.Zero) return
        rapidTapChannel.trySend(
            RapidTapCommand(
                playerId = playerId,
                direction = direction,
                timestampMillis = inputTimeOrigin.elapsedNow().inWholeMilliseconds,
            )
        )
    }

    /** Reserves a one-shot move; a move already in progress cannot be interrupted. */
    fun submitPowerMove(playerId: String, powerMove: PowerMove): Boolean {
        val world = _worldState.value ?: return false
        if (
            loopJob?.isActive != true || powerMovePending || activePowerMove != null ||
            powerMoveParticipants(world, playerId) == null
        ) return false
        powerMovePending = true
        if (powerMoveChannel.trySend(PowerMoveCommand(playerId, powerMove)).isFailure) {
            powerMovePending = false
            return false
        }
        return true
    }

    /**
     * Starts the game loop with [initialWorld] as the starting state.
     * If a loop is already running it is cancelled first.
     */
    fun start(initialWorld: GameWorld, scope: CoroutineScope) {
        loopJob?.cancel()
        dragBlockedPlayers.clear()
        clearPowerMove()
        clearRapidTapPower()
        drainRapidTapChannel()
        drainPowerMoveChannel()
        _worldState.value = initialWorld
        loopJob = scope.launch {
            var world = initialWorld
            val timeSource = TimeSource.Monotonic
            while (isActive) {
                _worldState.value?.let { world = it }
                val frameStart = timeSource.markNow()
                val commands = drainInputChannel()
                val rapidTaps = drainRapidTapChannel()
                drainPowerMoveChannel().forEach { command ->
                    startPowerMove(world, command)
                }
                val action = activePowerMove
                val result = if (action != null) {
                    advancePowerMove(world, action)
                } else {
                    recordRapidTaps(world, rapidTaps)
                    physics.step(world, commands + rapidTapForceCommands(world))
                }
                world = result.world
                _worldState.value = world
                _worldFrames.emit(world)
                result.events.forEach { _physicsEvents.emit(it) }
                if (result.events.any { it is PhysicsEvent.BoundaryViolation }) {
                    clearRapidTapPower()
                } else if (activePowerMove == null &&
                    !areRikishiInContact(world.topRikishi, world.bottomRikishi)
                ) {
                    clearRapidTapPower()
                }
                val elapsedMs = frameStart.elapsedNow().inWholeMilliseconds
                val remaining = tickMs - elapsedMs
                if (remaining > 0) kotlinx.coroutines.delay(remaining)
            }
        }
    }

    /** Stops the loop, preserving its state while discarding stale input. */
    fun stop() {
        loopJob?.cancel()
        loopJob = null
        drainInputChannel()
        drainRapidTapChannel()
        drainPowerMoveChannel()
        clearPowerMove()
        clearRapidTapPower()
        dragBlockedPlayers.clear()
    }

    /**
     * Resets positions to [newWorld] without stopping — use between rounds.
     * Any in-flight input commands are discarded.
     */
    fun reset(newWorld: GameWorld) {
        drainInputChannel() // discard stale commands
        drainRapidTapChannel()
        drainPowerMoveChannel()
        clearPowerMove()
        clearRapidTapPower()
        _worldState.value = newWorld
    }

    /**
     * Prevents DIRECT_DRAG commands for [playerId] from reaching the physics engine.
     * Call after a damage-reset when the player was actively dragging, so the in-flight
     * drag gesture can't push the Rikishi straight back to the boundary.
     */
    fun blockDragForPlayer(playerId: String) {
        dragBlockedPlayers.add(playerId)
    }

    /** Lifts the drag block set by [blockDragForPlayer]. Call when the drag gesture ends. */
    fun unblockDragForPlayer(playerId: String) {
        dragBlockedPlayers.remove(playerId)
    }

    /** Drains all currently-queued input commands without suspending. */
    private fun drainInputChannel(): List<InputCommand> {
        val commands = mutableListOf<InputCommand>()
        while (true) {
            val cmd = inputChannel.tryReceive().getOrNull() ?: break
            commands += cmd
        }
        return commands
    }

    /** Drains all pending rapid joystick taps without suspending. */
    private fun drainRapidTapChannel(): List<RapidTapCommand> {
        val commands = mutableListOf<RapidTapCommand>()
        while (true) {
            val command = rapidTapChannel.tryReceive().getOrNull() ?: break
            commands += command
        }
        return commands
    }

    /** Drains all pending power moves without suspending. */
    private fun drainPowerMoveChannel(): List<PowerMoveCommand> {
        val commands = mutableListOf<PowerMoveCommand>()
        while (true) {
            val command = powerMoveChannel.tryReceive().getOrNull() ?: break
            commands += command
        }
        return commands
    }

    private fun recordRapidTaps(
        world: GameWorld,
        rapidTaps: List<RapidTapCommand>,
    ) {
        rapidTaps.forEach { tap ->
            val (player, opponent) = powerMoveParticipants(world, tap.playerId)
                ?: return@forEach
            if (
                !areRikishiInContact(player, opponent) ||
                !isDirectionTowardsOpponent(tap.direction, player, opponent)
            ) {
                return@forEach
            }

            val rapidTapState = rapidTapStateByPlayer.getOrPut(tap.playerId) {
                RapidTapState()
            }
            val previousTapTimestamp = rapidTapState.lastTapTimestampMillis
            val intervalMillis = previousTapTimestamp?.let {
                tap.timestampMillis - it
            }
            if (
                intervalMillis == null ||
                intervalMillis <= 0L ||
                intervalMillis > RAPID_TAP_STREAK_GAP_MILLIS
            ) {
                rapidTapState.intervalsMillis.clear()
            } else {
                rapidTapState.intervalsMillis += intervalMillis
                if (rapidTapState.intervalsMillis.size > RAPID_TAP_RATE_SAMPLE_COUNT) {
                    rapidTapState.intervalsMillis.removeAt(0)
                }
            }
            rapidTapState.lastTapTimestampMillis = tap.timestampMillis
        }
    }

    private fun rapidTapForceCommands(world: GameWorld): List<InputCommand> {
        val topRikishi = world.topRikishi
        val bottomRikishi = world.bottomRikishi
        if (!areRikishiInContact(topRikishi, bottomRikishi)) {
            clearRapidTapPower()
            return emptyList()
        }

        val distance = distanceBetween(topRikishi.position, bottomRikishi.position)
        if (distance == 0f) return emptyList()

        val nowMillis = inputTimeOrigin.elapsedNow().inWholeMilliseconds
        val topForce = rapidTapForce(topRikishi.id, nowMillis)
        val bottomForce = rapidTapForce(bottomRikishi.id, nowMillis)
        if (topForce == 0f && bottomForce == 0f) return emptyList()

        val normal = Offset(
            x = (bottomRikishi.position.x - topRikishi.position.x) / distance,
            y = (bottomRikishi.position.y - topRikishi.position.y) / distance,
        )
        return buildList {
            if (topForce > 0f) {
                add(
                    InputCommand(
                        playerId = topRikishi.id,
                        velocityVector = Offset(
                            x = normal.x * topForce,
                            y = normal.y * topForce,
                        ),
                        source = InputSource.RAPID_TAP,
                    )
                )
            }
            if (bottomForce > 0f) {
                add(
                    InputCommand(
                        playerId = bottomRikishi.id,
                        velocityVector = Offset(
                            x = -normal.x * bottomForce,
                            y = -normal.y * bottomForce,
                        ),
                        source = InputSource.RAPID_TAP,
                    )
                )
            }
        }
    }

    private fun rapidTapForce(playerId: String, nowMillis: Long): Float {
        val rapidTapState = rapidTapStateByPlayer[playerId] ?: return 0f
        val lastTapTimestamp = rapidTapState.lastTapTimestampMillis ?: return 0f
        val idleMillis = nowMillis - lastTapTimestamp
        if (idleMillis >= RAPID_TAP_STREAK_GAP_MILLIS) {
            rapidTapStateByPlayer.remove(playerId)
            return 0f
        }
        if (
            idleMillis >= RAPID_TAP_FORCE_TIMEOUT_MILLIS ||
            rapidTapState.intervalsMillis.isEmpty()
        ) {
            return 0f
        }

        val averageIntervalMillis = rapidTapState.intervalsMillis.average()
        if (averageIntervalMillis <= 0.0) return 0f

        val tapsPerSecond = (
            MILLIS_PER_SECOND / averageIntervalMillis.toFloat()
            ).coerceAtMost(MAX_RAPID_TAPS_PER_SECOND)
        return tapsPerSecond / MAX_RAPID_TAPS_PER_SECOND * RAPID_TAP_MAX_FORCE_PER_TICK
    }

    private fun isDirectionTowardsOpponent(
        direction: Offset,
        player: RikishiBody,
        opponent: RikishiBody,
    ): Boolean {
        val opponentDirection = Offset(
            x = opponent.position.x - player.position.x,
            y = opponent.position.y - player.position.y,
        )
        if (direction == Offset.Zero || opponentDirection == Offset.Zero) return false

        return direction.x * opponentDirection.x + direction.y * opponentDirection.y > 0f
    }

    private fun clearRapidTapPower() {
        rapidTapStateByPlayer.clear()
    }

    private fun startPowerMove(world: GameWorld, command: PowerMoveCommand) {
        powerMovePending = false
        val (attacker, defender) = powerMoveParticipants(world, command.playerId) ?: return
        val separation = distanceBetween(attacker.position, defender.position)
        val direction = if (separation > 0f) {
            (defender.position - attacker.position) / separation
        } else if (attacker.id == world.topRikishi.id) {
            Offset(0f, 1f)
        } else {
            Offset(0f, -1f)
        }
        val contactDistance = attacker.radius + defender.radius
        val approach = attacker.position + direction * (separation - contactDistance).coerceAtLeast(0f)
        val defenderTarget: Offset
        val attackerTarget: Offset
        val control: Offset
        if (command.powerMove == PowerMove.PUSH) {
            val fromCentre = defender.position - world.arena.centre
            val projection = fromCentre.x * direction.x + fromCentre.y * direction.y
            var boundaryRadius = world.arena.radius
            var distance = 0f
            repeat(4) {
                val safeRadius = (boundaryRadius - defender.radius).coerceAtLeast(0f)
                val discriminant = (safeRadius * safeRadius -
                    fromCentre.x * fromCentre.x - fromCentre.y * fromCentre.y +
                    projection * projection).coerceAtLeast(0f)
                distance = (-projection + sqrt(discriminant)).coerceAtLeast(0f)
                boundaryRadius = world.arena.boundaryRadiusAt(defender.position + direction * distance)
            }
            defenderTarget = defender.position + direction * (distance + POWER_MOVE_EDGE_OVERSHOOT)
            attackerTarget = insideArena(defenderTarget - direction * contactDistance, attacker.radius, world)
            control = defender.position
        } else {
            val fromCentre = approach - world.arena.centre
            val centreDistance = distanceBetween(approach, world.arena.centre)
            val outward = if (centreDistance > 0f) fromCentre / centreDistance else direction * -1f
            val boundaryRadius = world.arena.boundaryRadiusAt(world.arena.centre + outward)
            defenderTarget = world.arena.centre +
                outward * ((boundaryRadius - defender.radius).coerceAtLeast(0f) + POWER_MOVE_EDGE_OVERSHOOT)
            attackerTarget = insideArena(defenderTarget - outward * contactDistance, attacker.radius, world)
            val side = Offset(-outward.y, outward.x)
            val sideSign = if ((defender.position.x - approach.x) * side.x +
                (defender.position.y - approach.y) * side.y >= 0f
            ) 1f else -1f
            control = insideArena(approach + side * (contactDistance * sideSign), defender.radius, world)
        }
        activePowerMove = PowerMoveAction(
            move = command.powerMove,
            attackerId = attacker.id,
            defenderId = defender.id,
            attackerStart = attacker.position,
            defenderStart = defender.position,
            approach = approach,
            attackerTarget = attackerTarget,
            defenderTarget = defenderTarget,
            control = control,
        )
        clearRapidTapPower()
        when (command.powerMove) {
            PowerMove.PUSH -> _activePushLungePlayerId.value = attacker.id
            PowerMove.PULL -> _activePullPlayerId.value = attacker.id
        }
    }

    private fun advancePowerMove(world: GameWorld, action: PowerMoveAction): PhysicsResult {
        val (attacker, defender) = powerMoveParticipants(world, action.attackerId)
            ?: return PhysicsResult(world, emptyList())
        val tick = (action.tick + 1).coerceAtMost(POWER_MOVE_TOTAL_TICKS)
        val approachProgress = smoothProgress(tick.toFloat() / POWER_MOVE_APPROACH_TICKS)
        val throwProgress = smoothProgress(
            (tick - POWER_MOVE_APPROACH_TICKS).toFloat() /
                (POWER_MOVE_TOTAL_TICKS - POWER_MOVE_APPROACH_TICKS),
        )
        val attackerPosition = if (tick <= POWER_MOVE_APPROACH_TICKS) {
            interpolate(action.attackerStart, action.approach, approachProgress)
        } else {
            interpolate(action.approach, action.attackerTarget, throwProgress)
        }
        val defenderPosition = if (action.move == PowerMove.PULL) {
            val first = interpolate(action.defenderStart, action.control, throwProgress)
            val second = interpolate(action.control, action.defenderTarget, throwProgress)
            interpolate(first, second, throwProgress)
        } else {
            interpolate(action.defenderStart, action.defenderTarget, throwProgress)
        }
        val movedAttacker = physics.constrainToArena(
            attacker.copy(position = attackerPosition), world.arena,
        ).body
        val movedDefender = physics.constrainToArena(
            defender.copy(position = defenderPosition), world.arena,
        ).body
        val movedWorld = if (attacker.id == world.topRikishi.id) {
            world.copy(topRikishi = movedAttacker, bottomRikishi = movedDefender)
        } else {
            world.copy(topRikishi = movedDefender, bottomRikishi = movedAttacker)
        }
        activePowerMove = action.copy(tick = tick)
        val events = when {
            tick == POWER_MOVE_TOTAL_TICKS && action.tick < tick ->
                listOf(PhysicsEvent.BoundaryViolation(action.defenderId))
            tick == POWER_MOVE_APPROACH_TICKS ->
                listOf(PhysicsEvent.RikishiCollision(action.attackerId, action.defenderId))
            else -> emptyList()
        }
        return PhysicsResult(movedWorld, events)
    }

    private fun insideArena(position: Offset, radius: Float, world: GameWorld): Offset {
        val fromCentre = position - world.arena.centre
        val distance = distanceBetween(position, world.arena.centre)
        val safeRadius =
            (world.arena.boundaryRadiusAt(position) - radius - POWER_MOVE_EDGE_OVERSHOOT).coerceAtLeast(0f)
        return if (distance > safeRadius && distance > 0f) {
            world.arena.centre + fromCentre * (safeRadius / distance)
        } else {
            position
        }
    }

    private fun interpolate(start: Offset, end: Offset, progress: Float): Offset =
        start + (end - start) * progress

    private fun smoothProgress(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return p * p * (3f - 2f * p)
    }

    private fun clearPowerMove() {
        powerMovePending = false
        activePowerMove = null
        _activePushLungePlayerId.value = null
        _activePullPlayerId.value = null
    }

    private fun powerMoveParticipants(
        world: GameWorld,
        attackerId: String,
    ): Pair<RikishiBody, RikishiBody>? =
        when (attackerId) {
            world.topRikishi.id -> world.topRikishi to world.bottomRikishi
            world.bottomRikishi.id -> world.bottomRikishi to world.topRikishi
            else -> null
        }

    private fun distanceBetween(first: Offset, second: Offset): Float {
        val x = first.x - second.x
        val y = first.y - second.y
        return sqrt(x * x + y * y)
    }

    private fun areRikishiInContact(first: RikishiBody, second: RikishiBody): Boolean =
        distanceBetween(first.position, second.position) <=
            first.radius + second.radius + RIKISHI_CONTACT_TOLERANCE

    private data class PowerMoveCommand(
        val playerId: String,
        val powerMove: PowerMove,
    )

    private data class RapidTapCommand(
        val playerId: String,
        val direction: Offset,
        val timestampMillis: Long,
    )

    private data class RapidTapState(
        var lastTapTimestampMillis: Long? = null,
        val intervalsMillis: MutableList<Long> = mutableListOf(),
    )

    private data class PowerMoveAction(
        val move: PowerMove,
        val attackerId: String,
        val defenderId: String,
        val attackerStart: Offset,
        val defenderStart: Offset,
        val approach: Offset,
        val attackerTarget: Offset,
        val defenderTarget: Offset,
        val control: Offset,
        val tick: Int = 0,
    )

    companion object {
        const val TICK_MS = 16L  // ~60 Hz
        private const val POWER_MOVE_APPROACH_TICKS = 12
        private const val POWER_MOVE_TOTAL_TICKS = 42
        private const val POWER_MOVE_EDGE_OVERSHOOT = 1f
        private const val RIKISHI_CONTACT_TOLERANCE = 1f
        private const val RAPID_TAP_STREAK_GAP_MILLIS = 500L
        private const val RAPID_TAP_FORCE_TIMEOUT_MILLIS = 300L
        private const val RAPID_TAP_RATE_SAMPLE_COUNT = 5
        private const val MAX_RAPID_TAPS_PER_SECOND = 25f
        private const val RAPID_TAP_MAX_FORCE_PER_TICK = 6f
        private const val MILLIS_PER_SECOND = 1_000f
    }
}
