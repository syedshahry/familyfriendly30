package com.familyfriendly30.entity;

import com.familyfriendly30.Lines;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

public class FamilyFriendlyEntity extends PathfinderMob {
    public static final String NAME = "FamilyFriendly30";

    private static final EntityDataAccessor<Boolean> MENACE =
            SynchedEntityData.defineId(FamilyFriendlyEntity.class, EntityDataSerializers.BOOLEAN);

    public enum Order { FOLLOW, STAY, ROAM }

    // --- timings (ticks; 20 ticks = 1 second) ---
    private static final int WHOLESOME_MIN = 20 * 90;   // 1.5 min
    private static final int WHOLESOME_MAX = 20 * 240;  // 4 min
    private static final int MENACE_MIN = 20 * 30;
    private static final int MENACE_MAX = 20 * 90;
    private static final int TELL_LENGTH = 30;          // 1.5 s freeze before snapping
    private static final double WALK_SPEED = 0.32;
    private static final double MENACE_SPEED = 0.40;

    private Order order = Order.FOLLOW;
    private UUID leaderId;
    private int modeTimer = WHOLESOME_MIN;
    private int tellTimer = -1;
    private boolean fakeTell;
    private int celebrateTicks;
    private int chaosCooldown = 60;
    private int ambientCooldown = 20 * 40;
    private int giftCooldown = 20 * 120;
    private int menaceKills;
    private boolean greeted;

    /** Set during registerGoals (which runs inside the Mob constructor), so no initializer here. */
    public CollectItemsGoal collectGoal;

    /** Recent conversation for the AI: alternating "user" / "assistant" lines. */
    public final Deque<String[]> memory = new ArrayDeque<>();

    public FamilyFriendlyEntity(EntityType<? extends FamilyFriendlyEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setCustomName(Component.literal(NAME).withStyle(ChatFormatting.GOLD));
        this.setCustomNameVisible(true);
        this.modeTimer = WHOLESOME_MIN + (level.getRandom().nextInt(WHOLESOME_MAX - WHOLESOME_MIN));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, WALK_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MENACE, false);
    }

    public boolean isMenace() {
        return this.getEntityData().get(MENACE);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("FF30Order", order.ordinal());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        int o = in.getIntOr("FF30Order", 0);
        if (o >= 0 && o < Order.values().length) order = Order.values()[o];
        // He always wakes up wholesome.
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(WALK_SPEED);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5.0);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    // ------------------------------------------------------------------ goals

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FreezeGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        this.collectGoal = new CollectItemsGoal(this);
        this.goalSelector.addGoal(3, this.collectGoal);
        this.goalSelector.addGoal(4, new FollowLeaderGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return order == Order.ROAM && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                (target, level) -> order != Order.STAY
                        && (isMenace() || !(target instanceof Creeper || target instanceof NeutralMob))));
    }

    /** True while he should stand completely still (staying, snapping, or celebrating). */
    public boolean isFrozen() {
        return order == Order.STAY || tellTimer >= 0 || celebrateTicks > 0;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order, ServerPlayer by) {
        this.order = order;
        if (by != null) this.leaderId = by.getUUID();
        if (order == Order.STAY) {
            this.getNavigation().stop();
            this.setTarget(null);
        }
    }

    /** The player he follows: whoever last gave an order, or else the nearest player. */
    public Player getLeader() {
        if (!(this.level() instanceof ServerLevel sl)) return null;
        if (leaderId != null) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(leaderId);
            if (p != null && p.level() == sl && !p.isSpectator() && p.distanceToSqr(this) < 128 * 128) return p;
        }
        Player nearest = null;
        double best = 48 * 48;
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) continue;
            double d = p.distanceToSqr(this);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        return nearest;
    }

    // ------------------------------------------------------------------ damage

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_FIRE)) {
            return true;
        }
        return super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // Pets (e.g. a tamed wolf) can't hurt him, so he never ends up fighting someone's dog.
        if (source.getEntity() instanceof OwnableEntity pet && pet.getOwnerReference() != null) return false;
        if (source.getEntity() instanceof Player player) {
            // Players can't hurt him... but they can make him snap.
            if (!player.isCreative() || !player.isShiftKeyDown()) {
                say(Lines.pick(this.getRandom(), Lines.HIT_BY_PLAYER));
                if (!isMenace() && tellTimer < 0) {
                    startTell(false);
                    modeTimer = 20 * 20; // short, angry menace burst
                }
                return false;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
        boolean result = super.killedEntity(level, victim, source);
        celebrate(level, victim.position());
        return result;
    }

    // ------------------------------------------------------------------ main loop

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        RandomSource random = this.getRandom();

        if (!greeted && this.tickCount > 40) {
            greeted = true;
            say(Lines.pick(random, Lines.GREETING));
        }

        // Slowly heal.
        if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) this.heal(1.0f);

        tickModeCycle(level, random);
        tickCelebration(level);

        if (isMenace()) {
            tickMenace(level, random);
        } else {
            tickWholesome(level, random);
        }
    }

    private void tickModeCycle(ServerLevel level, RandomSource random) {
        if (tellTimer >= 0) {
            tellTimer--;
            this.getNavigation().stop();
            if (!fakeTell && tellTimer % 5 == 0) {
                particles(level, ParticleTypes.SMOKE, this.getX(), this.getEyeY(), this.getZ(), 4, 0.2);
            }
            if (tellTimer < 0) {
                if (fakeTell) {
                    say(Lines.pick(random, Lines.FAKE_TELL_PAYOFF));
                    giveToLeader(new ItemStack(Items.POPPY));
                    particles(level, ParticleTypes.HEART, this.getX(), this.getEyeY() + 0.5, this.getZ(), 5, 0.4);
                    modeTimer = WHOLESOME_MIN / 2 + random.nextInt(WHOLESOME_MIN);
                } else {
                    setMenace(level, true);
                }
            }
            return;
        }

        if (--modeTimer > 0) return;

        if (isMenace()) {
            setMenace(level, false);
        } else {
            startTell(random.nextFloat() < 0.15f);
        }
    }

    /** The freeze before he snaps. A fake tell ends with a flower instead. */
    public void startTell(boolean fake) {
        this.fakeTell = fake;
        this.tellTimer = TELL_LENGTH;
        this.getNavigation().stop();
        say(Lines.pick(this.getRandom(), Lines.TELL));
        playSound(SoundEvents.WARDEN_HEARTBEAT, 1.0f, 1.0f);
    }

    public void forceSnap() {
        if (isMenace() || tellTimer >= 0) return;
        startTell(false);
    }

    private void setMenace(ServerLevel level, boolean menace) {
        RandomSource random = this.getRandom();
        this.getEntityData().set(MENACE, menace);
        if (menace) {
            menaceKills = 0;
            modeTimer = modeTimer > 0 && modeTimer < MENACE_MIN ? modeTimer : MENACE_MIN + random.nextInt(MENACE_MAX - MENACE_MIN);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(MENACE_SPEED);
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(9.0);
            this.setCustomName(Component.literal(NAME + " >:)").withStyle(ChatFormatting.RED));
            say(Lines.pick(random, Lines.MENACE_START));
            ambientCooldown = 20 * 8;
            playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f, 1.4f);
            particles(level, ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getEyeY() + 0.3, this.getZ(), 6, 0.4);
            chaosCooldown = 20;
        } else {
            modeTimer = WHOLESOME_MIN + random.nextInt(WHOLESOME_MAX - WHOLESOME_MIN);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(WALK_SPEED);
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5.0);
            this.setCustomName(Component.literal(NAME).withStyle(ChatFormatting.GOLD));
            this.setTarget(null);
            say(Lines.pick(random, Lines.MENACE_END));
            ambientCooldown = 20 * 60;
            particles(level, ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getEyeY() + 0.3, this.getZ(), 8, 0.5);
            playSound(SoundEvents.PLAYER_LEVELUP, 0.6f, 1.6f);
        }
    }

    private void tickWholesome(ServerLevel level, RandomSource random) {
        if (--ambientCooldown <= 0) {
            ambientCooldown = 20 * (60 + random.nextInt(120));
            if (getLeader() != null) say(String.format(Lines.pick(random, Lines.WHOLESOME_AMBIENT), Lines.chatName(random)));
        }
        if (--giftCooldown <= 0) {
            giftCooldown = 20 * (150 + random.nextInt(240));
            Player leader = getLeader();
            if (leader != null && leader.distanceToSqr(this) < 10 * 10 && order != Order.STAY) {
                ItemStack gift = switch (random.nextInt(5)) {
                    case 0 -> new ItemStack(Items.POPPY);
                    case 1 -> new ItemStack(Items.DANDELION);
                    case 2 -> new ItemStack(Items.BREAD, 2);
                    default -> new ItemStack(Items.COOKIE, 3);
                };
                say(Lines.pick(random, Lines.GIFT));
                giveToLeader(gift);
            }
        }
    }

    private void tickMenace(ServerLevel level, RandomSource random) {
        if (this.tickCount % 10 == 0) {
            particles(level, ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getEyeY() + 0.4, this.getZ(), 1, 0.3);
        }
        if (--ambientCooldown <= 0) {
            ambientCooldown = 20 * (12 + random.nextInt(15));
            say(String.format(Lines.pick(random, Lines.MENACE_AMBIENT), Lines.chatName(random)));
        }
        if (order == Order.STAY || celebrateTicks > 0) return;
        if (--chaosCooldown > 0) return;
        chaosCooldown = 50 + random.nextInt(70);

        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(14), this::isFairGame);
        List<Animal> animals = level.getEntitiesOfClass(Animal.class,
                this.getBoundingBox().inflate(10), a -> a.isAlive() && !(a instanceof OwnableEntity o && o.getOwnerReference() != null));

        int roll = random.nextInt(10);
        if (roll < 4 && !victims.isEmpty()) {
            fakeExplosion(level, nearest(victims).position(), 7.0f);
        } else if (roll < 7 && !victims.isEmpty()) {
            smite(level, nearest(victims));
        } else if (roll < 9 && !animals.isEmpty()) {
            Animal a = animals.get(random.nextInt(animals.size()));
            a.setDeltaMovement(a.getDeltaMovement().add((random.nextDouble() - 0.5) * 0.3, 0.85, (random.nextDouble() - 0.5) * 0.3));
            a.needsSync = true;
            playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.8f, 1.2f);
            if (random.nextBoolean()) say("YEET! :)");
        } else {
            // Scenery explosion a safe distance from any players.
            Vec3 spot = this.position().add((random.nextDouble() - 0.5) * 12, 0, (random.nextDouble() - 0.5) * 12);
            fakeExplosion(level, spot, 0.0f);
        }
    }

    /** Hostile mobs are always fair game for menace chaos. Never players, villagers, golems or pets. */
    private boolean isFairGame(LivingEntity e) {
        if (!e.isAlive() || e == this) return false;
        if (e instanceof Player || e instanceof AbstractVillager || e instanceof IronGolem) return false;
        if (e instanceof OwnableEntity o && o.getOwnerReference() != null) return false;
        return e instanceof Monster;
    }

    private <T extends LivingEntity> T nearest(List<T> list) {
        return list.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(list.get(0));
    }

    // ------------------------------------------------------------------ effects

    /**
     * An explosion that looks and sounds real, but never breaks blocks or hurts players.
     * Only hostile mobs near the blast take damage.
     */
    public void fakeExplosion(ServerLevel level, Vec3 at, float damage) {
        particles(level, ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0.0);
        particles(level, ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.5, at.z, 12, 0.8);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.9f + this.getRandom().nextFloat() * 0.2f);
        if (damage <= 0) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(3.5), this::isFairGame)) {
            e.hurtServer(level, this.damageSources().mobAttack(this), damage);
            Vec3 push = e.position().subtract(at).normalize().scale(0.8);
            e.setDeltaMovement(push.x, 0.6, push.z);
            e.needsSync = true;
        }
    }

    /** Visual-only lightning (no fire) plus some damage to the target. */
    public void smite(ServerLevel level, LivingEntity target) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(target.getX(), target.getY(), target.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        if (isFairGame(target)) {
            target.hurtServer(level, this.damageSources().mobAttack(this), 8.0f);
        }
    }

    public void celebrate(ServerLevel level, Vec3 where) {
        RandomSource random = this.getRandom();
        celebrateTicks = 40;
        this.getNavigation().stop();
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 1.0f);
        particles(level, ParticleTypes.FIREWORK, this.getX(), this.getY() + 1.5, this.getZ(), 30, 0.6);
        if (isMenace()) {
            menaceKills++;
            fakeExplosion(level, where, 0.0f); // overkill
            say(Lines.pick(random, Lines.CELEBRATE_MENACE));
            if (menaceKills % 3 == 0) say(Lines.pick(random, Lines.RATINGS));
        } else {
            if (random.nextFloat() < 0.6f) say(Lines.pick(random, Lines.CELEBRATE_WHOLESOME));
            if (random.nextFloat() < 0.2f) say(Lines.pick(random, Lines.RATINGS));
        }
    }

    private void tickCelebration(ServerLevel level) {
        if (celebrateTicks <= 0) return;
        celebrateTicks--;
        // Signature move: spin + crouch spam + sparkles.
        float yaw = this.getYRot() + 36.0f;
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
        this.setPose((celebrateTicks / 3) % 2 == 0 ? Pose.CROUCHING : Pose.STANDING);
        if (celebrateTicks % 8 == 0) {
            particles(level, ParticleTypes.FIREWORK, this.getX(), this.getY() + 2.0, this.getZ(), 6, 0.4);
            playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5f, 1.2f);
        }
        if (celebrateTicks == 0) this.setPose(Pose.STANDING);
    }

    public void particles(ServerLevel level, ParticleOptions type, double x, double y, double z, int count, double spread) {
        level.sendParticles(type, x, y, z, count, spread, spread, spread, 0.05);
    }

    public void playSound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.NEUTRAL, volume, pitch);
    }

    /** Gives an item to his leader by dropping it right on top of them. */
    public void giveToLeader(ItemStack stack) {
        Player leader = getLeader();
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 at = leader != null && leader.distanceToSqr(this) < 16 * 16 ? leader.position() : this.position();
        ItemEntity item = new ItemEntity(sl, at.x, at.y + 0.5, at.z, stack);
        item.setNoPickUpDelay();
        sl.addFreshEntity(item);
        playSound(SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
    }

    // ------------------------------------------------------------------ talking

    /** Says something in chat to players nearby. */
    public void say(String text) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        Component line = Component.literal("<")
                .append(Component.literal(NAME).withStyle(isMenace() ? ChatFormatting.RED : ChatFormatting.GOLD))
                .append(Component.literal("> " + text));
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) < 64 * 64) p.sendSystemMessage(line);
        }
    }

    public void remember(String role, String text) {
        memory.addLast(new String[]{role, text});
        while (memory.size() > 8) memory.removeFirst();
    }

    /** Short description of what's going on, fed to the AI so it can react to the game. */
    public String describeSituation(ServerPlayer speaker) {
        StringBuilder sb = new StringBuilder();
        ServerLevel level = (ServerLevel) this.level();
        sb.append("It is ").append(level.isDarkOutside() ? "night" : "daytime");
        if (level.isRaining()) sb.append(" and raining");
        sb.append(". ");
        if (speaker != null) {
            sb.append(speaker.getName().getString()).append(" has ")
                    .append(Math.round(speaker.getHealth())).append("/20 health");
            ItemStack held = speaker.getMainHandItem();
            if (!held.isEmpty()) sb.append(" and is holding ").append(held.getHoverName().getString());
            sb.append(". ");
        }
        List<Monster> monsters = level.getEntitiesOfClass(Monster.class, this.getBoundingBox().inflate(16), Monster::isAlive);
        if (!monsters.isEmpty()) {
            sb.append("Nearby hostile mobs: ");
            monsters.stream().limit(4).forEach(m -> sb.append(m.getType().getDescription().getString()).append(", "));
            sb.setLength(sb.length() - 2);
            sb.append(". ");
        }
        sb.append("You are currently ").append(order == Order.STAY ? "staying put" : order == Order.ROAM ? "wandering around" : "following your friend").append(".");
        return sb.toString();
    }
}
