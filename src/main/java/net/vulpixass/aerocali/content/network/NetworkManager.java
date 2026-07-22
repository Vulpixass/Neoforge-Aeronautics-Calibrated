package net.vulpixass.aerocali.content.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.vulpixass.aerocali.content.block.AerocaliBlocks;
import net.vulpixass.aerocali.content.network.cable.EnergyNetwork;

import java.util.*;

public class NetworkManager extends SavedData {

    private static final Set<BlockPos> dirtyCables = new HashSet<>();
    private final Map<UUID, EnergyNetwork> networks = new HashMap<>();
    private final Map<BlockPos, UUID> blockToNetworkMap = new HashMap<>();

    private static final Direction[] MERGE_ORDER = {
            Direction.UP,
            Direction.DOWN,
            Direction.NORTH,
            Direction.SOUTH,
            Direction.EAST,
            Direction.WEST
    };

    public NetworkManager() {}

    public static NetworkManager load(CompoundTag tag, HolderLookup.Provider registries) {
        NetworkManager manager = new NetworkManager();
        manager.read(tag);

        for (BlockPos pos : manager.blockToNetworkMap.keySet()) markDirty(pos);

        return manager;
    }

    public static NetworkManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(NetworkManager::new, NetworkManager::load, null), "aerocali_networks");
    }

    // Save Networks to Disc
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {

        // Save networks
        ListTag networksTag = new ListTag();

        for (var entry : networks.entrySet()) {
            UUID id = entry.getKey();
            EnergyNetwork net = entry.getValue();

            CompoundTag netTag = new CompoundTag();
            netTag.putUUID("id", id);
            netTag.putInt("power", net.getPower());

            ListTag blocksTag = new ListTag();
            for (BlockPos pos : net.getBlockList()) {
                CompoundTag posTag = new CompoundTag();
                posTag.putInt("x", pos.getX());
                posTag.putInt("y", pos.getY());
                posTag.putInt("z", pos.getZ());
                blocksTag.add(posTag);
            }

            netTag.put("blocks", blocksTag);
            networksTag.add(netTag);
        }

        tag.put("networks", networksTag);

        // Save blockToNetworkMap
        ListTag mapTag = new ListTag();
        for (var entry : blockToNetworkMap.entrySet()) {
            BlockPos pos = entry.getKey();
            UUID id = entry.getValue();

            CompoundTag posTag = new CompoundTag();
            posTag.putInt("x", pos.getX());
            posTag.putInt("y", pos.getY());
            posTag.putInt("z", pos.getZ());
            posTag.putUUID("id", id);

            mapTag.add(posTag);
        }

        tag.put("blockMap", mapTag);

        return tag;
    }

    // Load Networks from Disk
    public void read(CompoundTag tag) {
        networks.clear();
        blockToNetworkMap.clear();

        ListTag networksTag = tag.getList("networks", Tag.TAG_COMPOUND);

        for (int i = 0; i < networksTag.size(); i++) {
            CompoundTag netTag = networksTag.getCompound(i);

            UUID id = netTag.getUUID("id");
            int power = netTag.getInt("power");

            Set<BlockPos> blocks = new HashSet<>();
            ListTag blocksTag = netTag.getList("blocks", Tag.TAG_COMPOUND);

            for (int j = 0; j < blocksTag.size(); j++) {
                CompoundTag posTag = blocksTag.getCompound(j);
                BlockPos pos = new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z"));
                blocks.add(pos);
            }

            EnergyNetwork net = new EnergyNetwork(id, blocks, power);
            networks.put(id, net);
        }

        ListTag mapTag = tag.getList("blockMap", Tag.TAG_COMPOUND);

        for (int i = 0; i < mapTag.size(); i++) {
            CompoundTag posTag = mapTag.getCompound(i);
            BlockPos pos = new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z"));
            UUID id = posTag.getUUID("id");

            blockToNetworkMap.put(pos, id);
        }
    }

    public EnergyNetwork createNetwork(UUID id, Set<BlockPos> initializeBlocks, int initialPower) {
        EnergyNetwork net = new EnergyNetwork(id, initializeBlocks, initialPower);
        networks.put(id, net);

        for (BlockPos pos : initializeBlocks) {
            blockToNetworkMap.put(pos, id);
        }

        setDirty();
        return net;
    }

    public EnergyNetwork getNetwork(UUID id) {
        return networks.get(id);
    }

    public UUID getNetworkUUID(BlockPos pos) {
        return blockToNetworkMap.get(pos);
    }

    public void deleteNetwork(UUID id) {
        EnergyNetwork net = networks.remove(id);
        if (net != null) {
            for (BlockPos pos : net.getBlockList()) {
                blockToNetworkMap.remove(pos);
            }
        }

        setDirty();
    }

    public void mergeNetworks(BlockPos pos, Set<UUID> networkIDs) {
        if (networkIDs == null || networkIDs.size() <= 1) return;

        UUID masterID = findMasterNetwork(pos, networkIDs);
        EnergyNetwork master = networks.get(masterID);
        if (master == null) return;

        // Merge all networks into master
        for (UUID id : networkIDs) {
            if (id.equals(masterID)) continue;

            EnergyNetwork other = networks.get(id);
            if (other == null) continue;

            // Merge power
            master.setPower(master.getPower() + other.getPower());

            // Merge blocks
            for (BlockPos p : other.getBlockList()) {
                master.addBlock(p);
                blockToNetworkMap.put(p, masterID);
            }

            // Remove old network
            networks.remove(id);
        }

        setDirty();
    }

    public void mergeNetworksForBlockCheck(Set<UUID> networkIDs) {
        if (networkIDs == null || networkIDs.size() <= 1) return;

        UUID masterID = null;
        int energy = 0;
        for (UUID uuid : networkIDs) {
            if (getNetwork(uuid).getPower() >= energy) {
                energy = getNetwork(uuid).getPower();
                masterID = uuid;
            }
        }
        EnergyNetwork master = networks.get(masterID);
        if (master == null) return;

        for (UUID id : networkIDs) {
            if (id.equals(masterID)) continue;

            EnergyNetwork other = networks.get(id);
            if (other == null) continue;

            master.setPower(master.getPower() + other.getPower());

            for (BlockPos p : other.getBlockList()) {
                master.addBlock(p);
                blockToNetworkMap.put(p, masterID);
            }

            networks.remove(id);
        }

        setDirty();
    }

    public void addBlockToNetwork(BlockPos pos, UUID id) {
        EnergyNetwork net = networks.get(id);
        if (net != null) {
            net.addBlock(pos);
            blockToNetworkMap.put(pos, id);
        }

        setDirty();
    }

    public void splitNetwork(BlockPos removedPos, UUID oldNetworkId) {
        EnergyNetwork old = networks.get(oldNetworkId);
        if (old == null) return;

        // Remove block
        blockToNetworkMap.remove(removedPos);
        old.getBlockList().remove(removedPos);

        if (old.getBlockList().isEmpty()) {
            deleteNetwork(oldNetworkId);
            return;
        }

        // Prepare Breadth First Search
        Set<BlockPos> remaining = new HashSet<>(old.getBlockList());
        int totalPower = old.getPower();
        int totalBlocks = remaining.size() + 1;

        // Delete old network before creating new ones
        networks.remove(oldNetworkId);

        // Breadth First Search fragments
        while (!remaining.isEmpty()) {
            BlockPos start = remaining.iterator().next();

            Set<BlockPos> fragment = new HashSet<>();
            Queue<BlockPos> queue = new LinkedList<>();
            queue.add(start);

            while (!queue.isEmpty()) {
                BlockPos current = queue.poll();
                if (!fragment.add(current)) continue;
                remaining.remove(current);

                for (Direction dir : Direction.values()) {
                    BlockPos neighbor = current.relative(dir);
                    if (remaining.contains(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }

            // Power distribution (clamped)
            int fragmentPower = (int)(((double)fragment.size() / totalBlocks) * totalPower);

            UUID newID = UUID.randomUUID();
            EnergyNetwork newNet = new EnergyNetwork(newID, fragment, fragmentPower);
            networks.put(newID, newNet);

            for (BlockPos p : fragment) {
                blockToNetworkMap.put(p, newID);
            }
        }

        setDirty();
    }

    private UUID findMasterNetwork(BlockPos pos, Set<UUID> ids) {
        for (Direction dir : MERGE_ORDER) {
            BlockPos neighbor = pos.relative(dir);
            UUID id = blockToNetworkMap.get(neighbor);
            if (id != null && ids.contains(id)) {
                return id;
            }
        }
        // fallback: stable ordering
        return ids.stream().sorted().findFirst().orElse(null);
    }

    public Map<BlockPos, UUID> getBlockToNetworkMap() {
        return blockToNetworkMap;
    }

    public static void markDirty(BlockPos pos) {
        dirtyCables.add(pos);
    }

    public void tick(Level level) {
        if (dirtyCables.isEmpty()) return;

        Set<BlockPos> toProcess = new HashSet<>(dirtyCables);
        dirtyCables.clear();

        for (BlockPos pos : toProcess) {
            reconcileCable(level, pos);
        }

        setDirty();
    }

    private void reconcileCable(Level level, BlockPos pos) {
        // If cable was removed, split its network
        if (!level.getBlockState(pos).getBlock().equals(AerocaliBlocks.CABLE.get())) {
            UUID id = blockToNetworkMap.get(pos);
            if (id != null) {
                splitNetwork(pos, id);
            }
            return;
        }

        // Cable was placed -> check neighbors
        Set<UUID> neighbors = new HashSet<>();
        for (Direction dir : Direction.values()) {
            BlockPos n = pos.relative(dir);
            UUID id = blockToNetworkMap.get(n);
            if (id != null) neighbors.add(id);
        }

        if (neighbors.isEmpty()) {
            // Create new network
            createNetwork(UUID.randomUUID(), Set.of(pos), 0);
        } else if (neighbors.size() == 1) {
            // Add to existing network
            addBlockToNetwork(pos, neighbors.iterator().next());
        } else {
            // Merge networks
            mergeNetworks(pos, neighbors);
        }

        setDirty();
    }
}
