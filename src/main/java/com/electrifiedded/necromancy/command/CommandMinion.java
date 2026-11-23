package com.electrifiedded.necromancy.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

public class CommandMinion extends CommandBase {

    @Override
    public String getName() {
        return "minion";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/minion <set aggressive|passive | friend <player> | enemy <player> | neutral <player> | work | recall>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return sender instanceof EntityPlayer || sender.canUseCommand(2, getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        // op/test: /minion spawn <head> <torso> <armLeft> <armRight> <legs> [x y z [yaw]] - a tamed minion of the
        // nearest player (main thread: RCON calls arrive on their own thread)
        if (args.length >= 6 && args[0].equals("spawn")) {
            if (!sender.canUseCommand(2, getName())) throw new CommandException("commands.generic.permission");
            String[] parts = java.util.Arrays.copyOfRange(args, 1, 6);
            for (int i = 0; i < parts.length; i++) parts[i] = parts[i].replace('_', ' ');
            net.minecraft.util.math.Vec3d at = args.length >= 9
                    ? new net.minecraft.util.math.Vec3d(parseDouble(args[6]), parseDouble(args[7]), parseDouble(args[8])) : sender.getPositionVector();
            float yaw = args.length >= 10 ? (float) parseDouble(args[9]) : 0;
            net.minecraft.world.World world = sender.getEntityWorld();
            server.addScheduledTask(() -> {
                net.minecraft.entity.player.EntityPlayer owner = world.getClosestPlayer(at.x, at.y, at.z, -1, false);
                com.electrifiedded.necromancy.entity.EntityMinion m = new com.electrifiedded.necromancy.entity.EntityMinion(world);
                m.setBodyPartNames(parts);
                m.setLocationAndAngles(at.x, at.y, at.z, yaw, 0);
                m.rotationYawHead = m.renderYawOffset = m.prevRenderYawOffset = yaw;
                m.calculateAttributes();
                if (owner != null) {
                    m.setTamed(true);
                    m.setOwnerId(owner.getUniqueID());
                }
                world.spawnEntity(m);
                sender.sendMessage(new TextComponentString("spawned minion " + m.getEntityId() + " hp=" + m.getMaxHealth()
                        + " dmg=" + m.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue()));
            });
            return;
        }
        // op/test: /minion provoke [x y z] - every minion (and worker) within 32 blocks attacks the nearest monster
        if (args.length >= 1 && args[0].equals("provoke")) {
            if (!sender.canUseCommand(2, getName())) throw new CommandException("commands.generic.permission");
            net.minecraft.util.math.Vec3d at = args.length >= 4
                    ? new net.minecraft.util.math.Vec3d(parseDouble(args[1]), parseDouble(args[2]), parseDouble(args[3])) : sender.getPositionVector();
            net.minecraft.world.World world = sender.getEntityWorld();
            server.addScheduledTask(() -> {
                net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(at.x - 32, at.y - 32, at.z - 32, at.x + 32, at.y + 32, at.z + 32);
                int n = 0;
                for (net.minecraft.entity.EntityLiving m : world.getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class, box,
                        e -> e instanceof com.electrifiedded.necromancy.api.IMinionBody)) {
                    net.minecraft.entity.EntityLivingBase best = null;
                    double bd = Double.MAX_VALUE;
                    for (net.minecraft.entity.EntityLiving t : world.getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class, m.getEntityBoundingBox().grow(32),
                            e -> e instanceof net.minecraft.entity.monster.IMob && e.isEntityAlive())) {
                        double d = t.getDistanceSq(m);
                        if (d < bd) { bd = d; best = t; }
                    }
                    if (best != null) { m.setAttackTarget(best); m.setRevengeTarget(best); n++; }
                }
                sender.sendMessage(new TextComponentString("provoked " + n));
            });
            return;
        }
        // op/test: /minion anim <melee|slam|leap|land|roar|volley|blink|scream|pounce|blast> [freezeTick] - plays an
        // attack animation on every minion within 32 blocks; with a tick it stays frozen there (single player
        // only, for screenshots); "/minion anim off" unfreezes
        if (args.length >= 2 && args[0].equals("anim")) {
            if (!sender.canUseCommand(2, getName())) throw new CommandException("commands.generic.permission");
            String[] names = {"none", "melee", "slam", "leap", "land", "roar", "volley", "blink", "scream", "pounce", "blast"};
            int id = java.util.Arrays.asList(names).indexOf(args[1]);
            if (args[1].equals("off")) {
                com.electrifiedded.necromancy.api.MinionAnim.freeze = -1;
                return;
            }
            if (id <= 0) throw new WrongUsageException("/minion anim <" + String.join("|", names) + "|off> [freezeTick]");
            com.electrifiedded.necromancy.api.MinionAnim.freeze = args.length >= 3 ? (float) parseDouble(args[2]) : -1;
            net.minecraft.util.math.Vec3d at = sender.getPositionVector();
            net.minecraft.world.World world = sender.getEntityWorld();
            server.addScheduledTask(() -> {
                net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(at.x - 32, at.y - 32, at.z - 32, at.x + 32, at.y + 32, at.z + 32);
                for (net.minecraft.entity.EntityLiving m : world.getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class, box,
                        e -> e instanceof com.electrifiedded.necromancy.api.IMinionBody)) {
                    com.electrifiedded.necromancy.api.MinionAnim.send(m, id);
                }
            });
            return;
        }
        // op/test: /minion work|recall - converts the nearest minion (or worker) within 64 blocks
        if (args.length >= 1 && (args[0].equals("work") || args[0].equals("recall"))) {
            if (!sender.canUseCommand(2, getName())) throw new CommandException("commands.generic.permission");
            if (com.electrifiedded.necromancy.Necromancy.workerBridge == null) throw new CommandException("Helpful Villagers is not installed");
            net.minecraft.entity.Entity self = sender.getCommandSenderEntity();
            EntityPlayerMP p = self instanceof EntityPlayerMP ? (EntityPlayerMP) self : null;
            net.minecraft.util.math.Vec3d at = sender.getPositionVector();
            if (!server.isCallingFromMinecraftThread()) {
                // RCON: the entity list may only be walked on the server thread
                server.addScheduledTask(() -> {
                    try {
                        execute(server, sender, args);
                    } catch (CommandException e) {
                        sender.sendMessage(new TextComponentString(e.getMessage()));
                    }
                });
                return;
            }
            net.minecraft.entity.Entity best = null;
            double bd = 64 * 64;
            for (net.minecraft.entity.Entity e : sender.getEntityWorld().loadedEntityList) {
                boolean match = args[0].equals("work") ? e instanceof com.electrifiedded.necromancy.entity.EntityMinion
                        : com.electrifiedded.necromancy.Necromancy.workerBridge.isWorker(e);
                double d = e.getDistanceSq(at.x, at.y, at.z);
                if (match && !e.isDead && d < bd) { bd = d; best = e; }
            }
            if (best == null) throw new CommandException("nothing to convert near " + at);
            if (args[0].equals("work")) com.electrifiedded.necromancy.Necromancy.workerBridge.toWorker((com.electrifiedded.necromancy.entity.EntityMinion) best, p);
            else com.electrifiedded.necromancy.Necromancy.workerBridge.toMinion(best, p);
            sender.sendMessage(new TextComponentString(args[0] + ": converted " + best.getEntityId()));
            return;
        }
        if (args.length < 2) throw new WrongUsageException(getUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        switch (args[0]) {
            case "set" -> {
                if (args[1].equals("aggressive")) {
                    com.electrifiedded.necromancy.entity.MinionSettings.setAggressive(player, true);
                    sender.sendMessage(new TextComponentString("Minions are set to aggressive"));
                } else if (args[1].equals("passive")) {
                    com.electrifiedded.necromancy.entity.MinionSettings.setAggressive(player, false);
                    sender.sendMessage(new TextComponentString("Minions are set to passive"));
                } else {
                    throw new WrongUsageException(getUsage(sender));
                }
            }
            case "friend" -> {
                com.electrifiedded.necromancy.entity.MinionSettings.setRelation(player, args[1], com.electrifiedded.necromancy.entity.MinionSettings.Relation.FRIEND);
                sender.sendMessage(new TextComponentString(args[1] + " is now a friend"));
            }
            case "enemy" -> {
                com.electrifiedded.necromancy.entity.MinionSettings.setRelation(player, args[1], com.electrifiedded.necromancy.entity.MinionSettings.Relation.ENEMY);
                sender.sendMessage(new TextComponentString(args[1] + " is now an enemy"));
            }
            case "neutral" -> {
                com.electrifiedded.necromancy.entity.MinionSettings.setRelation(player, args[1], com.electrifiedded.necromancy.entity.MinionSettings.Relation.NEUTRAL);
                sender.sendMessage(new TextComponentString(args[1] + " is now neutral"));
            }
            default -> throw new WrongUsageException(getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, "set", "friend", "enemy", "neutral");
        if (args.length == 2) {
            if (args[0].equals("set")) return getListOfStringsMatchingLastWord(args, "aggressive", "passive");
            if (args[0].equals("friend") || args[0].equals("enemy") || args[0].equals("neutral")) return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
        }
        return Collections.emptyList();
    }
}
