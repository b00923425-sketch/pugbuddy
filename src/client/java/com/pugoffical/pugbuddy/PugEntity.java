package com.pugoffical.pugbuddy;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lives only in the client's copy of the world. The server never hears about it. */
public class PugEntity extends PathfinderMob {
	private static final double START_FOLLOWING = 3.2;
	private static final double STOP_FOLLOWING = 2.0;

	public float walkPos, walkPosO, walkSpeed, walkSpeedO;
	public float sit, sitO, tilt, tiltO, happy, happyO;

	public boolean staying;
	private boolean following;
	private double velX, velY, velZ;
	private int idleTicks;
	private int stuckTicks;
	private int happyTicks;
	private int tiltTicks;
	private float tiltTarget;

	public PugEntity(EntityType<? extends PugEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = false; // never stop the player placing blocks
		this.setSilent(true);
	}

	// Clicks, attacks and arrows go straight through him, so he can't get in the way in a fight.
	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	/** Replaces vanilla mob ticking completely: no server AI, no pushing, no damage. */
	@Override
	public void tick() {
		if (!this.level().isClientSide()) {
			this.discard();
			return;
		}

		this.walkPosO = this.walkPos;
		this.walkSpeedO = this.walkSpeed;
		this.sitO = this.sit;
		this.tiltO = this.tilt;
		this.happyO = this.happy;
		this.yBodyRotO = this.yBodyRot;
		this.yHeadRotO = this.yHeadRot;

		Player owner = Minecraft.getInstance().player;
		if (owner == null) return;

		double dx = owner.getX() - this.getX();
		double dz = owner.getZ() - this.getZ();
		double dist = Math.sqrt(dx * dx + dz * dz);

		if (this.staying || dist < STOP_FOLLOWING) {
			this.following = false;
		} else if (dist > START_FOLLOWING) {
			this.following = true;
		}

		this.moveAround(dx, dz, dist);
		this.lookAround(owner, dx, dz, dist);
		this.animate();
	}

	private void moveAround(double dx, double dz, double dist) {
		double wantX = 0;
		double wantZ = 0;

		if (this.following) {
			// Trots when close, sprints when he falls behind.
			double speed = 0.14 + Mth.clamp((dist - 3.0) * 0.06, 0.0, 0.34);
			wantX = dx / dist * speed;
			wantZ = dz / dist * speed;
		}

		this.velX += (wantX - this.velX) * 0.4;
		this.velZ += (wantZ - this.velZ) * 0.4;

		boolean swimming = !this.level().getFluidState(BlockPos.containing(this.getX(), this.getY() + 0.25, this.getZ())).isEmpty();

		if (swimming) {
			this.velY = Math.min(this.velY + 0.05, 0.12);
		} else if (this.onGround()) {
			this.velY = -0.08;
			if (this.following && this.horizontalCollision) {
				this.velY = 0.42; // hop up a block
			} else if (this.happyTicks > 0 && this.happyTicks % 10 == 0) {
				this.velY = 0.2; // happy little bounce
			}
		} else {
			this.velY = Math.max((this.velY - 0.08) * 0.98, -2.0);
		}

		double oldX = this.getX();
		double oldZ = this.getZ();
		this.move(MoverType.SELF, new Vec3(this.velX, this.velY, this.velZ));
		this.resetFallDistance();
		if (this.velY > 0 && this.verticalCollision) this.velY = 0;

		double movedX = this.getX() - oldX;
		double movedZ = this.getZ() - oldZ;
		float moved = (float) Math.sqrt(movedX * movedX + movedZ * movedZ);

		this.stuckTicks = this.following && moved < 0.03f ? this.stuckTicks + 1 : 0;
		this.idleTicks = this.following || moved > 0.03f || this.happyTicks > 0 ? 0 : this.idleTicks + 1;

		this.walkSpeed += (Math.min(moved * 5.0f, 1.0f) - this.walkSpeed) * 0.4f;
		this.walkPos += this.walkSpeed * 1.1f;
	}

	private void lookAround(Player owner, double dx, double dz, double dist) {
		float toOwner = dist > 0.3 ? (float) (Math.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0f : this.yHeadRot;

		if (this.following) {
			this.yBodyRot += Mth.wrapDegrees(toOwner - this.yBodyRot) * 0.35f;
		} else {
			// Shuffle round if you walk behind him.
			float off = Mth.wrapDegrees(toOwner - this.yBodyRot);
			if (Math.abs(off) > 60.0f) this.yBodyRot += off * 0.12f;
		}

		this.yHeadRot += Mth.wrapDegrees(toOwner - this.yHeadRot) * 0.3f;
		float neck = Mth.clamp(Mth.wrapDegrees(this.yHeadRot - this.yBodyRot), -65.0f, 65.0f);
		this.yHeadRot = this.yBodyRot + neck;

		double dy = owner.getEyeY() - (this.getY() + 0.6);
		float pitch = (float) -(Math.atan2(dy, Math.max(dist, 0.5)) * Mth.RAD_TO_DEG);
		this.setXRot(this.getXRot() + (Mth.clamp(pitch, -40.0f, 30.0f) - this.getXRot()) * 0.3f);
		this.setYRot(this.yBodyRot);
	}

	private void animate() {
		boolean sitting = this.onGround() && this.idleTicks > (this.staying ? 5 : 60);
		this.sit += ((sitting ? 1.0f : 0.0f) - this.sit) * 0.25f;

		if (this.happyTicks > 0) this.happyTicks--;
		this.happy += ((this.happyTicks > 0 ? 1.0f : 0.0f) - this.happy) * 0.3f;

		if (this.tiltTicks > 0) {
			this.tiltTicks--;
		} else {
			this.tiltTarget = 0;
			if (sitting && this.random.nextInt(120) == 0) {
				this.tiltTicks = 40;
				this.tiltTarget = this.random.nextBoolean() ? 1.0f : -1.0f;
			}
		}
		this.tilt += (this.tiltTarget - this.tilt) * 0.3f;
	}

	public boolean isStuck() {
		return this.stuckTicks > 40;
	}

	public void warpTo(Vec3 pos) {
		this.setPos(pos.x, pos.y, pos.z);
		this.setOldPosAndRot();
		this.velX = this.velY = this.velZ = 0;
		this.stuckTicks = 0;
		this.idleTicks = 0;
	}

	public void pet() {
		this.happyTicks = 50;
		for (int i = 0; i < 6; i++) {
			this.level().addParticle(ParticleTypes.HEART,
					this.getX() + this.random.nextDouble() - 0.5,
					this.getY() + 0.6 + this.random.nextDouble() * 0.5,
					this.getZ() + this.random.nextDouble() - 0.5,
					0.0, 0.05, 0.0);
		}
	}
}
