package net.spaceeye.vmod.shipAttachments

import com.fasterxml.jackson.annotation.JsonIgnore
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.spaceeye.vmod.vsStuff.CustomBlockMassManager
import org.joml.Vector3i
import org.joml.Vector3d
import org.joml.Vector3dc
import org.valkyrienskies.core.api.ships.LoadedServerShip
import org.valkyrienskies.core.api.ships.PhysShip
import org.valkyrienskies.core.api.ships.ServerShip
import org.valkyrienskies.core.api.ships.ShipPhysicsListener
import org.valkyrienskies.core.api.ships.properties.ShipId
import org.valkyrienskies.core.api.world.PhysLevel
import org.valkyrienskies.core.impl.hooks.VSEvents
import org.valkyrienskies.mod.common.assembly.ICopyableAttachment
import java.util.concurrent.locks.ReentrantLock
import java.util.function.Supplier
import kotlin.math.roundToInt

class CustomMassSave(): ShipPhysicsListener, ICopyableAttachment {
    var wasCopied: Boolean = false
    @JsonIgnore private var tempMassData: List<Pair<Vector3i, Double>>? = null
    @JsonIgnore var lock = ReentrantLock()

    var shipId: Long = -1L
    var dimensionId: String = ""
    var massSave: List<Pair<Vector3i, Double>>?
        get() {
            val data = CustomBlockMassManager.shipToPosToMass[shipId] ?: return null
            return data.asList()
        }
        set(value) {
            if (wasCopied) {
                tempMassData = value
                return
            }
            value?.forEach { (pos, mass) -> CustomBlockMassManager.loadCustomMass(dimensionId, shipId, pos.x, pos.y, pos.z, mass) }
        }

    override fun onCopy(level: Supplier<ServerLevel>, shipOn: LoadedServerShip, shipsToBeSaved: List<ServerShip>, centerPositions: Map<ShipId, Vector3dc>) {
        lock.lock()
        wasCopied = true
    }

    override fun onAfterCopy(level: Supplier<ServerLevel>, shipOn: LoadedServerShip, shipsToBeSaved: List<ServerShip>, centerPositions: Map<ShipId, Vector3dc>) {
        lock.unlock()
    }

    override fun onPaste(
        level: Supplier<ServerLevel>,
        shipOn: LoadedServerShip,
        loadedShips: Map<Long, ServerShip>,
        centerPositions: Map<ShipId, Pair<Vector3dc, Vector3dc>>
    ) {
        wasCopied = false

        val oldId = shipId
        val newShip = loadedShips[shipId]!!
        dimensionId = newShip.chunkClaimDimension
        shipId = newShip.id

        if (tempMassData == null) {return}
        val (oldCenter, newCenter) = centerPositions[oldId]!!

        tempMassData!!.forEach { (pos, mass) ->
            val pos = Vector3d(pos)
                .add(0.01, 0.01, 0.01)
                .sub(oldCenter)
                .add(newCenter)
                .let { Vector3i(it.x.roundToInt(), it.y.roundToInt(), it.z.roundToInt()) }
            CustomBlockMassManager.setCustomMass(level.get(), pos.x, pos.y, pos.z, mass, )
        }
        tempMassData = null
    }

    override fun saveToTag(): CompoundTag = CompoundTag()

    override fun physTick(physShip: PhysShip, physLevel: PhysLevel) {
        // not the most elegant solution but it'll work, probably
        if (!lock.tryLock()) {return}
        wasCopied = false
        lock.unlock()
    }

    companion object {
        init {
            VSEvents.shipLoadEvent.on { (ship) ->
                getOrCreate(ship)
            }
        }

        fun getOrCreate(ship: LoadedServerShip) =
            ship.getAttachment(CustomMassSave::class.java)
                ?: CustomMassSave().also {
                    it.shipId = ship.id
                    it.dimensionId = ship.chunkClaimDimension
                    ship.setAttachment(it)
                }
    }
}