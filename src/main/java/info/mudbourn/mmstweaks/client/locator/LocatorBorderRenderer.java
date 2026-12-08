package info.mudbourn.mmstweaks.client.locator;

import com.mojang.datafixers.util.Either;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.WaypointStyle;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;

public final class LocatorBorderRenderer {

    private static final int INSET = 4;
    private static final float FOCUS_INSET = 2.0F;
    private static final float FOCUS_SCALE = 1.2F;
    private static final float ANIMATION_MS = 250.0F;
    private static final float HALF_HOTBAR = 103.0F;
    private static final float FADE_BUFFER = 48.0F;
    private static final int DOT_SIZE = 9;
    private static final int OUTLINE_COLOR = 0xFF000000;
    private static final Map<Either<UUID, String>, Float> PROGRESS = new HashMap<>();
    private static final Set<Either<UUID, String>> SEEN = new HashSet<>();

    private LocatorBorderRenderer() {}

    private record Spot(
        float x,
        float directionX,
        float directionY,
        float centerX,
        float alpha,
        float eased
    ) {}

    public static void render(
        Minecraft minecraft,
        GuiGraphicsExtractor graphics,
        DeltaTracker delta
    ) {
        Entity camera = minecraft.getCameraEntity();
        if (camera == null || minecraft.player == null) {
            return;
        }
        Level level = camera.level();
        Camera view = minecraft.gameRenderer.mainCamera();
        boolean frozen = level.tickRateManager().isEntityFrozen(camera);
        PartialTickSupplier ticks = entity -> delta.getGameTimeDeltaPartialTick(!frozen);
        SEEN.clear();
        minecraft.player.connection.getWaypointManager().forEachWaypoint(camera, waypoint -> {
            if (waypoint.id().left().filter(camera.getUUID()::equals).isPresent()) {
                return;
            }
            float angle = (float) waypoint.yawAngleToCamera(
                level,
                view,
                ticks
            );
            drawWaypoint(
                minecraft,
                graphics,
                delta,
                camera,
                waypoint,
                angle
            );
        });
        PROGRESS.keySet().retainAll(SEEN);
    }

    private static void drawWaypoint(
        Minecraft minecraft,
        GuiGraphicsExtractor graphics,
        DeltaTracker delta,
        Entity camera,
        TrackedWaypoint waypoint,
        float angle
    ) {
        UUID uuid = waypoint.id().left().orElse(null);
        float distance = Mth.sqrt((float) waypoint.distanceSquared(camera));
        int baseSize = uuid != null ? faceSize(distance) : DOT_SIZE;
        double radians = Math.toRadians(angle);
        float directionX = (float) Math.sin(radians);
        float directionY = (float) -Math.cos(radians);
        float centerX = graphics.guiWidth() / 2.0F;
        float centerY = graphics.guiHeight() / 2.0F;
        float[] outer = project(
            directionX,
            directionY,
            centerX,
            centerY,
            INSET
        );
        boolean focused = hovering(
            minecraft,
            outer,
            baseSize
        );
        float step = delta.getRealtimeDeltaTicks() * 50.0F / ANIMATION_MS;
        float current = PROGRESS.getOrDefault(
            waypoint.id(),
            0.0F
        );
        if (focused) {
            current = Math.min(
                current + step,
                1.0F
            );
        } else {
            current = Math.max(
                current - step,
                0.0F
            );
        }
        PROGRESS.put(
            waypoint.id(),
            current
        );
        SEEN.add(waypoint.id());
        float eased = smoothstep(current);
        float[] position = project(
            directionX,
            directionY,
            centerX,
            centerY,
            INSET + (int) (FOCUS_INSET * eased)
        );
        float alpha = alpha(
            position[0],
            position[1],
            centerX,
            centerY
        );
        if (alpha <= 0.0F) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(
            position[0],
            position[1]
        );
        Spot spot = new Spot(
            position[0],
            directionX,
            directionY,
            centerX,
            alpha,
            eased
        );

        drawIcon(
            minecraft,
            graphics,
            waypoint,
            uuid,
            distance,
            baseSize,
            spot
        );
        graphics.pose().popMatrix();
    }

    private static void drawIcon(
        Minecraft minecraft,
        GuiGraphicsExtractor graphics,
        TrackedWaypoint waypoint,
        UUID uuid,
        float distance,
        int baseSize,
        Spot spot
    ) {
        float alpha = spot.alpha();
        float eased = spot.eased();
        PlayerInfo player = uuid != null ? minecraft.getConnection().getPlayerInfo(uuid) : null;
        float scale = Mth.lerp(
            eased,
            1.0F,
            FOCUS_SCALE
        );
        int size = (int) (baseSize * scale);
        if (uuid != null) {
            PlayerSkin skin = player != null ? player.getSkin() : DefaultPlayerSkin.get(uuid);
            int outline = size + Math.max(
                1,
                (int) scale
            ) * 2;
            int outlineColor = withAlpha(
                OUTLINE_COLOR,
                alpha
            );
            graphics.fill(
                -outline / 2,
                -size / 2,
                -outline / 2 + outline,
                -size / 2 + size,
                outlineColor
            );
            graphics.fill(
                -size / 2,
                -outline / 2,
                -size / 2 + size,
                -outline / 2 + outline,
                outlineColor
            );
            PlayerFaceExtractor.extractRenderState(
                graphics,
                skin,
                -size / 2,
                -size / 2,
                size,
                withAlpha(
                    -1,
                    alpha
                )
            );
        } else {
            WaypointStyle style = minecraft.gui.hud.getWaypointStyles().get(waypoint.icon().style);
            graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                style.sprite(distance),
                -size / 2,
                -size / 2,
                size,
                size,
                withAlpha(
                    waypointColor(waypoint),
                    alpha
                )
            );
        }
        if (player != null && eased > 0.0F) {
            drawName(
                minecraft,
                graphics,
                player.getProfile().name(),
                size,
                spot
            );
        }
    }

    private static void drawName(
        Minecraft minecraft,
        GuiGraphicsExtractor graphics,
        String name,
        int iconSize,
        Spot spot
    ) {
        float directionX = spot.directionX();
        float directionY = spot.directionY();
        int lineHeight = 9;
        int marginX = 6;
        int marginY = 4;
        int width = minecraft.font.width(name);
        float x = spot.x();
        int anchorX;
        int anchorY;
        if (Math.abs(directionY) > Math.abs(directionX)) {
            int centered = -width / 2;
            float left = x + centered;
            float right = left + width;
            if (left >= 0.0F && right <= spot.centerX() * 2.0F) {
                anchorX = centered;
                anchorY = directionY > 0.0F ? -iconSize / 2 - lineHeight - marginY : iconSize / 2 + marginY;
            } else {
                anchorX = left < 0.0F ? iconSize / 2 + marginX : -iconSize / 2 - width - marginX;
                anchorY = -lineHeight / 2;
            }
        } else {
            anchorX = directionX > 0.0F ? -iconSize / 2 - width - marginX : iconSize / 2 + marginX;
            anchorY = -lineHeight / 2;
        }
        graphics.text(
            minecraft.font,
            name,
            anchorX,
            anchorY,
            withAlpha(
                -1,
                spot.alpha() * spot.eased()
            )
        );
    }

    private static float[] project(
        float directionX,
        float directionY,
        float centerX,
        float centerY,
        int margin
    ) {
        float boundsX = centerX - margin;
        float boundsY = centerY - margin;
        float scaleX = Math.abs(directionX / Math.max(
            1.0E-4F,
            boundsX / centerX
        ));
        float scaleY = Math.abs(directionY / Math.max(
            1.0E-4F,
            boundsY / centerY
        ));
        float hit = Math.max(
            scaleX,
            scaleY
        );
        return new float[] {
            centerX + directionX / hit * boundsX,
            centerY + directionY / hit * boundsY
        };
    }

    private static boolean hovering(
        Minecraft minecraft,
        float[] outer,
        int size
    ) {
        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        float half = size / 2.0F;
        return mouseX >= outer[0] - half && mouseX <= outer[0] + half && mouseY >= outer[1] - half && mouseY <= outer[1] + half;
    }

    private static float alpha(
        float x,
        float y,
        float centerX,
        float centerY
    ) {
        if (y <= centerY) {
            return 1.0F;
        }
        return Mth.clamp(
            (Math.abs(x - centerX) - HALF_HOTBAR) / FADE_BUFFER,
            0.0F,
            1.0F
        );
    }

    private static float smoothstep(float t) {
        float c = Mth.clamp(
            t,
            0.0F,
            1.0F
        );
        return c * c * (3.0F - 2.0F * c);
    }

    private static int faceSize(float distance) {
        if (distance >= 332.0F) {
            return 4;
        }
        if (distance >= 128.0F) {
            return 6;
        }
        return 8;
    }

    private static int waypointColor(TrackedWaypoint waypoint) {
        Waypoint.Icon icon = waypoint.icon();
        return icon.color.orElseGet(() -> waypoint.id().map(
            uuid -> ARGB.setBrightness(
                ARGB.color(
                    255,
                    uuid.hashCode()
                ),
                0.9F
            ),
            name -> ARGB.setBrightness(
                ARGB.color(
                    255,
                    name.hashCode()
                ),
                0.9F
            )
        ));
    }

    private static int withAlpha(
        int color,
        float alpha
    ) {
        return color & 0xFFFFFF | (int) ((color >> 24 & 0xFF) * alpha) << 24;
    }
}
