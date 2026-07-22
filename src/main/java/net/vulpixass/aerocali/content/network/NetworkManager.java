package net.vulpixass.aerocali.content.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.vulpixass.aerocali.content.block.AerocaliBlocks;
import net.vulpixass.aerocali.content.network.cable.EnergyNetwork;

import java.util.*;

public class NetworkManager {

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

    public EnergyNetwork createNetwork(UUID id, Set<BlockPos> initializeBlocks, int initialPower) {
        EnergyNetwork net = new EnergyNetwork(id, initializeBlocks, initialPower);
        networks.put(id, net);

        for (BlockPos pos : initializeBlocks) {
            blockToNetworkMap.put(pos, id);
        }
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
    }

    public void addBlockToNetwork(BlockPos pos, UUID id) {
        EnergyNetwork net = networks.get(id);
        if (net != null) {
            net.addBlock(pos);
            blockToNetworkMap.put(pos, id);
        }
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

        // Prepare BFS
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

        // Cable was placed → check neighbors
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
    }

}
