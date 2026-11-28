package pl.visualsy.plus.world;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A fake player that exists only in YOUR client world: nothing is sent to the server,
 * so other players never see it. Not in the tab list, cannot be hit, always stares at you.
 */
public class GhostPlayer extends OtherClientPlayerEntity {
    public static final String NAME = "n_2_";
    private static final int ENTITY_ID = -772211;
    private static final Identifier SKIN = Identifier.of("visualsy_plus", "textures/entity/ghost.png");
    private static final SkinTextures TEXTURES = new SkinTextures(SKIN, null, null, null, SkinTextures.Model.WIDE, false);
    private static GhostPlayer current;

    private GhostPlayer(ClientWorld world) {
        super(world, new GameProfile(UUID.nameUUIDFromBytes(("visualsy:" + NAME).getBytes(StandardCharsets.UTF_8)), NAME));
        setId(ENTITY_ID);
        setNoGravity(true);
        setInvulnerable(true);
        // show the second skin layer (hat / jacket / sleeves)
        getDataTracker().set(PLAYER_MODEL_PARTS, (byte) 0x7F);
    }

    @Override
    public SkinTextures getSkinTextures() {
        return TEXTURES;
    }

    @Override
    public void tick() {
        super.tick();
        PlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        double dx = p.getX() - getX(), dz = p.getZ() - getZ(), dy = p.getEyeY() - getEyeY();
        float yaw = (float) (MathHelper.atan2(dz, dx) * 57.29577951308232) - 90f;
        float pitch = (float) -(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 57.29577951308232);
        setYaw(yaw);
        setPitch(pitch);
        setHeadYaw(yaw);
        setBodyYaw(yaw);
        prevYaw = yaw;
        prevPitch = pitch;
        prevHeadYaw = yaw;
        prevBodyYaw = yaw;
    }

    public static boolean isGhost(Entity e) {
        return e instanceof GhostPlayer;
    }

    /** Spawns (or moves) the ghost 4 blocks in front of you. */
    public static boolean spawn(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return false;
        remove(mc);
        GhostPlayer g = new GhostPlayer(mc.world);
        double yaw = Math.toRadians(mc.player.getYaw());
        g.refreshPositionAndAngles(mc.player.getX() - Math.sin(yaw) * 4.0, mc.player.getY(),
                mc.player.getZ() + Math.cos(yaw) * 4.0, mc.player.getYaw() + 180f, 0f);
        mc.world.addEntity(g);
        current = g;
        return true;
    }

    public static boolean remove(MinecraftClient mc) {
        boolean had = current != null;
        if (mc.world != null) mc.world.removeEntity(ENTITY_ID, Entity.RemovalReason.DISCARDED);
        current = null;
        return had;
    }
}
