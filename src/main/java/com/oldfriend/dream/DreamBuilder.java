package com.oldfriend.dream;

import com.oldfriend.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public final class DreamBuilder {
    public static final int Y0 = 64;
    public static final int N = 13;        // maze is N x N cells
    public static final int PITCH = 4;     // 3 blocks of tunnel + 1 wall
    public static final int LEN = 72;      // corridor length
    public static final double TRIGGER_Z = 60.5;
    private static final int F = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public record Mine(BlockPos start, float yaw, BlockPos friend, BlockPos portal) {}

    private static BlockState wall(Random r) {
        int v = r.nextInt(100);
        if (v < 60) return Blocks.STONE.defaultBlockState();
        if (v < 80) return Blocks.COBBLESTONE.defaultBlockState();
        if (v < 90) return Blocks.ANDESITE.defaultBlockState();
        return Blocks.DEEPSLATE.defaultBlockState();
    }

    private static void carve(ServerLevel l, BlockPos.MutableBlockPos mp, int x0, int z0, int w, int d) {
        for (int dx = 0; dx < w; dx++) for (int dz = 0; dz < d; dz++) for (int dy = 0; dy < 3; dy++)
            l.setBlock(mp.set(x0 + dx, Y0 + dy, z0 + dz), Blocks.AIR.defaultBlockState(), F);
    }

    public static Mine buildMine(ServerLevel l, Random rnd) {
        int size = N * PITCH + 1;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= size; x++) for (int z = -1; z <= size; z++) for (int y = Y0 - 1; y <= Y0 + 3; y++)
            l.setBlock(mp.set(x, y, z), wall(rnd), F);

        boolean[][] vis = new boolean[N][N], east = new boolean[N][N], south = new boolean[N][N];
        int[] DX = {1, -1, 0, 0}, DZ = {0, 0, 1, -1};
        Deque<int[]> st = new ArrayDeque<>();
        vis[0][0] = true; st.push(new int[]{0, 0});
        while (!st.isEmpty()) {
            int[] c = st.peek();
            List<Integer> dirs = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(dirs, rnd);
            boolean moved = false;
            for (int d : dirs) {
                int nx = c[0] + DX[d], nz = c[1] + DZ[d];
                if (nx < 0 || nz < 0 || nx >= N || nz >= N || vis[nx][nz]) continue;
                if (nx > c[0]) east[c[0]][c[1]] = true;
                if (nx < c[0]) east[nx][nz] = true;
                if (nz > c[1]) south[c[0]][c[1]] = true;
                if (nz < c[1]) south[nx][nz] = true;
                vis[nx][nz] = true; st.push(new int[]{nx, nz}); moved = true; break;
            }
            if (!moved) st.pop();
        }
        // extra openings = loops, so the player can circle around the monster
        for (int cx = 0; cx < N; cx++) for (int cz = 0; cz < N; cz++) {
            if (cx + 1 < N && !east[cx][cz] && rnd.nextDouble() < 0.18) east[cx][cz] = true;
            if (cz + 1 < N && !south[cx][cz] && rnd.nextDouble() < 0.18) south[cx][cz] = true;
        }
        for (int cx = 0; cx < N; cx++) for (int cz = 0; cz < N; cz++) {
            int x0 = 1 + cx * PITCH, z0 = 1 + cz * PITCH;
            carve(l, mp, x0, z0, 3, 3);
            if (east[cx][cz]) carve(l, mp, x0 + 3, z0, 1, 3);
            if (south[cx][cz]) carve(l, mp, x0, z0 + 3, 3, 1);
            if ((cx == 0 && cz == 0) || ((cx + cz) % 5 == 2 && rnd.nextInt(3) == 0))
                l.setBlock(mp.set(x0, Y0, z0), Blocks.TORCH.defaultBlockState(), F);
        }

        // BFS from start
        int[][] dist = new int[N][N]; int[][][] par = new int[N][N][];
        for (int[] row : dist) Arrays.fill(row, -1);
        Deque<int[]> q = new ArrayDeque<>(); q.add(new int[]{0, 0}); dist[0][0] = 0;
        int[] far = {0, 0};
        while (!q.isEmpty()) {
            int[] c = q.poll(); int cx = c[0], cz = c[1];
            if (dist[cx][cz] > dist[far[0]][far[1]]) far = c;
            List<int[]> nb = new ArrayList<>();
            if (east[cx][cz]) nb.add(new int[]{cx + 1, cz});
            if (cx > 0 && east[cx - 1][cz]) nb.add(new int[]{cx - 1, cz});
            if (south[cx][cz]) nb.add(new int[]{cx, cz + 1});
            if (cz > 0 && south[cx][cz - 1]) nb.add(new int[]{cx, cz - 1});
            for (int[] n : nb) if (dist[n[0]][n[1]] < 0) { dist[n[0]][n[1]] = dist[cx][cz] + 1; par[n[0]][n[1]] = c; q.add(n); }
        }
        List<int[]> path = new ArrayList<>();
        for (int[] c = far; c != null; c = par[c[0]][c[1]]) path.add(c);
        Collections.reverse(path);
        int[] fc = path.get(Math.max(1, path.size() / 2));

        int px = 1 + far[0] * PITCH, pz = 1 + far[1] * PITCH;
        for (int dx = 0; dx < 3; dx++) for (int dz = 0; dz < 3; dz++) for (int dy = 0; dy < 3; dy++)
            l.setBlock(mp.set(px + dx, Y0 + dy, pz + dz), ModBlocks.WHITE_PORTAL.get().defaultBlockState(), F);

        return new Mine(new BlockPos(2, Y0, 2), east[0][0] ? -90f : 0f,
                new BlockPos(1 + fc[0] * PITCH + 1, Y0, 1 + fc[1] * PITCH + 1),
                new BlockPos(px + 1, Y0, pz + 1));
    }

    public static void buildCorridor(ServerLevel l) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        Random rnd = new Random(1234);
        for (int x = 0; x <= 4; x++) for (int z = -2; z <= LEN + 1; z++) for (int y = Y0 - 1; y <= Y0 + 4; y++) {
            BlockState s;
            boolean side = (x == 0 || x == 4), endZ = (z <= -1 || z >= LEN + 1);
            if (y == Y0 - 1) s = Blocks.DEEPSLATE_TILES.defaultBlockState();
            else if (y == Y0 + 4) s = Blocks.BLACKSTONE.defaultBlockState();
            else if (side || endZ) s = rnd.nextInt(5) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            else s = Blocks.AIR.defaultBlockState();
            l.setBlock(mp.set(x, y, z), s, F);
        }
        for (int z = 8; z < LEN - 14; z += 16)
            l.setBlock(mp.set(2, Y0 + 3, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), F);
    }

    /** White portal that appears at the start of the corridor when the chase begins. */
    public static void placeCorridorPortal(ServerLevel l) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = 1; x <= 3; x++) for (int y = Y0; y <= Y0 + 3; y++) for (int z = 0; z <= 1; z++)
            l.setBlock(mp.set(x, y, z), ModBlocks.WHITE_PORTAL.get().defaultBlockState(), F);
    }
}
