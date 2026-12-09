package sh.lem.ccholo.util

import io.netty.buffer.ByteBuf
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.VarInt
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec2
import net.minecraft.world.phys.Vec3
import java.nio.ByteBuffer
import java.util.Optional

fun FriendlyByteBuf.readVec2(): Vec2 =
  Vec2(readFloat(), readFloat())

fun FriendlyByteBuf.writeVec2(vec: Vec2) {
  writeFloat(vec.x)
  writeFloat(vec.y)
}

fun FriendlyByteBuf.readVec3(): Vec3 =
  Vec3(readDouble(), readDouble(), readDouble())

fun FriendlyByteBuf.writeVec3(vec: Vec3) {
  writeDouble(vec.x)
  writeDouble(vec.y)
  writeDouble(vec.z)
}

fun FriendlyByteBuf.readOptVec3(): Vec3? =
  if (readBoolean()) readVec3() else null

fun FriendlyByteBuf.writeOptVec3(vec: Vec3?) {
  if (vec == null) {
    writeBoolean(false)
  } else {
    writeBoolean(true)
    writeVec3(vec)
  }
}

fun FriendlyByteBuf.readOptResourceLocation(): Identifier? =
  if (readBoolean()) readIdentifier() else null

fun FriendlyByteBuf.writeOptResourceLocation(loc: Identifier?) {
  if (loc == null) {
    writeBoolean(false)
  } else {
    writeBoolean(true)
    writeIdentifier(loc)
  }
}

data class EntityHitInfo(
  val entityId: Int,
  val location: Vec3
)

/** Writes/reads a [Vec3] as three doubles. */
private val VEC3_CODEC: StreamCodec<ByteBuf, Vec3> = StreamCodec.of<ByteBuf, Vec3>(
  { buf, vec ->
    buf.writeDouble(vec.x)
    buf.writeDouble(vec.y)
    buf.writeDouble(vec.z)
  },
  { buf -> Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()) }
)

/**
 * Non-nullable [BlockHitResult]: the hit location, the face as a [Direction] 3D
 * data value, the block position as three var-ints, and the inside flag.
 *
 * Use [OPTIONAL_BLOCK_HIT_RESULT_CODEC] when the hit may be absent.
 */
val BLOCK_HIT_RESULT_CODEC: StreamCodec<ByteBuf, BlockHitResult> = StreamCodec.of<ByteBuf, BlockHitResult>(
  { buf, hit ->
    VEC3_CODEC.encode(buf, hit.location)
    buf.writeByte(hit.direction.get3DDataValue())
    VarInt.write(buf, hit.blockPos.x)
    VarInt.write(buf, hit.blockPos.y)
    VarInt.write(buf, hit.blockPos.z)
    buf.writeBoolean(hit.isInside)
  },
  { buf ->
    val location = VEC3_CODEC.decode(buf)
    val direction = Direction.from3DDataValue(buf.readByte().toInt() and 0xFF)
    val blockPos = BlockPos(VarInt.read(buf), VarInt.read(buf), VarInt.read(buf))
    BlockHitResult(location, direction, blockPos, buf.readBoolean())
  }
)

/** Presence-prefixed wrapper around [BLOCK_HIT_RESULT_CODEC]. */
val OPTIONAL_BLOCK_HIT_RESULT_CODEC: StreamCodec<ByteBuf, Optional<BlockHitResult>> =
  ByteBufCodecs.optional(BLOCK_HIT_RESULT_CODEC)

/** Non-nullable [EntityHitInfo]: entity id var-int and location. */
val ENTITY_HIT_INFO_CODEC: StreamCodec<ByteBuf, EntityHitInfo> = StreamCodec.of<ByteBuf, EntityHitInfo>(
  { buf, hit ->
    VarInt.write(buf, hit.entityId)
    VEC3_CODEC.encode(buf, hit.location)
  },
  { buf ->
    val entityId = VarInt.read(buf)
    val location = VEC3_CODEC.decode(buf)
    EntityHitInfo(entityId, location)
  }
)

/** Presence-prefixed wrapper around [ENTITY_HIT_INFO_CODEC]. */
val OPTIONAL_ENTITY_HIT_INFO_CODEC: StreamCodec<ByteBuf, Optional<EntityHitInfo>> =
  ByteBufCodecs.optional(ENTITY_HIT_INFO_CODEC)

/** [ByteBuffer] encoded as a length-prefixed byte array. */
val BYTE_BUFFER_CODEC: StreamCodec<ByteBuf, ByteBuffer> = StreamCodec.of<ByteBuf, ByteBuffer>(
  { buf, value ->
    val bytes = ByteArray(value.remaining())
    value.duplicate().get(bytes)
    ByteBufCodecs.BYTE_ARRAY.encode(buf, bytes)
  },
  { buf -> 
    val bytes = ByteBufCodecs.BYTE_ARRAY.decode(buf)
    java.nio.ByteBuffer.wrap(bytes)
  }
)

fun EntityHitResult.toEntityHitInfo() = EntityHitInfo(entity.id, location)
