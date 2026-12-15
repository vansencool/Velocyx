package net.vansencool.velocyx.api.rtp.area;

/**
 * Inclusive block rectangle with a square hole of radius minRadius around the center.
 */
public record SearchArea(int minX, int maxX, int minZ, int maxZ, int centerX, int centerZ, int minRadius) {

    /**
     * Whether no block column lies inside the rectangle.
     */
    public boolean empty() {
        return minX > maxX || minZ > maxZ;
    }

    /**
     * Lowest chunk X holding a column of the rectangle.
     */
    public int minChunkX() {
        return minX >> 4;
    }

    /**
     * Highest chunk X holding a column of the rectangle.
     */
    public int maxChunkX() {
        return maxX >> 4;
    }

    /**
     * Lowest chunk Z holding a column of the rectangle.
     */
    public int minChunkZ() {
        return minZ >> 4;
    }

    /**
     * Highest chunk Z holding a column of the rectangle.
     */
    public int maxChunkZ() {
        return maxZ >> 4;
    }

    /**
     * Whether the block column lies inside the area.
     */
    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ && Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) >= minRadius;
    }

    /**
     * Whether any column of the chunk lies inside the area.
     */
    public boolean overlapsChunk(int chunkX, int chunkZ) {
        return overlaps(chunkX << 4, (chunkX << 4) + 15, chunkZ << 4, (chunkZ << 4) + 15);
    }

    /**
     * Whether any column of the region lies inside the area.
     */
    public boolean overlapsRegion(int regionX, int regionZ) {
        return overlaps(regionX << 9, (regionX << 9) + 511, regionZ << 9, (regionZ << 9) + 511);
    }

    private boolean overlaps(int x0, int x1, int z0, int z1) {
        int lowX = Math.max(x0, minX);
        int highX = Math.min(x1, maxX);
        int lowZ = Math.max(z0, minZ);
        int highZ = Math.min(z1, maxZ);
        if (lowX > highX || lowZ > highZ) {
            return false;
        }
        int farX = Math.max(Math.abs(lowX - centerX), Math.abs(highX - centerX));
        int farZ = Math.max(Math.abs(lowZ - centerZ), Math.abs(highZ - centerZ));
        return Math.max(farX, farZ) >= minRadius;
    }
}
