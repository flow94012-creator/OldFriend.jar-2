package com.oldfriend.entity;

import com.oldfriend.dream.DreamManager;
import com.oldfriend.registry.ModSounds;
import com.oldfriend.net.EffectPacket;
import com.oldfriend.net.ModNetwork;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class FriendEntity extends PathfinderMob {
    public enum Mode { STATIC, IDLE, SCREAM, CHASE }

    private Mode mode = Mode.STATIC;
    private int modeTicks = 0;
    /** Movement speed attribute while chasing. 0.1 = player walking (4.3 b/s), 0.13 = player sprinting (5.6 b/s). */
    private double chaseSpeed = 0.125;

    public FriendEntity(EntityType<? extends FriendEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.FOLLOW_RANGE, 120.0);
    }

    public void setMode(Mode m) {
        this.mode = m;
        this.modeTicks = 0;
        if (m != Mode.CHASE) this.getNavigation().stop();
        if (m == Mode.CHASE) this.playLoud(ModSounds.SCREAM.get(), 4.0F);
    }

    public void setChaseSpeed(double v) { this.chaseSpeed = v; }

    private void playLoud(SoundEvent s, float vol) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, 1.0F);
    }

    private void faceTarget(Player p) {
        this.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        modeTicks++;
        Player pl = level().getNearestPlayer(this, 160.0);
        if (!(pl instanceof ServerPlayer sp) || sp.isSpectator()) return;

        switch (mode) {
            case STATIC -> faceTarget(sp);
            case IDLE -> {
                faceTarget(sp);
                // Player came close and can see him -> scream, then chase
                if (distanceToSqr(sp) < 100.0 && hasLineOfSight(sp)) {
                    mode = Mode.SCREAM;
                    modeTicks = 0;
                    playLoud(ModSounds.SCREAM.get(), 4.0F);
                    ModNetwork.send(sp, EffectPacket.glitch(15));
                }
            }
            case SCREAM -> {
                faceTarget(sp);
                if (modeTicks >= 35) {
                    mode = Mode.CHASE;
                    modeTicks = 0;
                }
            }
            case CHASE -> {
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(chaseSpeed);
                if (modeTicks % 3 == 0) this.getNavigation().moveTo(sp, 1.0);
                if (modeTicks % 70 == 1) playLoud(ModSounds.SCREAM.get(), 3.0F);
                if (modeTicks % 70 == 36) playLoud(ModSounds.GROWL.get(), 3.0F);
                if (distanceToSqr(sp) < 2.25) DreamManager.onCaught(sp, this);
            }
        }
    }

    @Override public boolean isInvulnerableTo(DamageSource s) { return !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean shouldBeSaved() { return false; }
}
