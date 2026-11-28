/*****************************************************************************
 *   File: Structure.java
 *   Author: Adam Gonzalez
 *   Class: CS 4450 - Computer Graphics
 *
 *   Assignment: Final Program
 *   Date last modified: 11/27/2026
 *
 *   Purpose: Loads a structure from a text blueprint and places it on the terrain.
 **************************************************************************** */

package Main.structures;

import Main.render.Block;
import Main.render.Block.BlockType;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Structure {
    private Structure() {
    }

    /** Places a classpath blueprint at chunk-local X and Z coordinates. */
    public static void placeOnTerrain(Block[][][] blocks, String blueprintName, int startX, int startZ) {
        String warning = "Skipping structure " + blueprintName + ": ";
        BlockType[][][] blueprint;
        try {
            blueprint = loadBlueprint(blueprintName);
        } catch (IOException e) {
            System.err.println(warning + e.getMessage());
            return;
        }

        int height = blueprint.length;
        int depth = blueprint[0].length;
        int width = blueprint[0][0].length;
        if (startX < 0 || startZ < 0 || startX > blocks.length - width
                || blocks[0].length == 0 || startZ > blocks[0][0].length - depth) {
            System.err.println(warning + "footprint extends outside the chunk.");
            return;
        }

        // Place the floor above the highest block under the footprint.
        int[][] ground = new int[width][depth];
        int floorY = 0;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int y = blocks[0].length - 1;
                while (y >= 0 && blocks[startX + x][y][startZ + z] == null) {
                    y--;
                }
                ground[x][z] = y;
                floorY = Math.max(floorY, y + 1);
            }
        }
        if (floorY > blocks[0].length - height) {
            System.err.println(warning + "structure extends above the chunk.");
            return;
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                for (int y = ground[x][z] + 1; y < floorY; y++) {
                    blocks[startX + x][y][startZ + z] = new Block(BlockType.BlockType_Stone);
                }
                for (int y = 0; y < height; y++) {
                    BlockType type = blueprint[y][z][x];
                    if (type != null) {
                        blocks[startX + x][floorY + y][startZ + z] = new Block(type);
                    }
                }
            }
        }
    }

    private static BlockType[][][] loadBlueprint(String blueprintName) throws IOException {
        InputStream stream = Structure.class.getResourceAsStream(blueprintName);
        if (stream == null) {
            throw new IOException("blueprint resource not found");
        }

        // Read bottom to top: each blank line ends a layer, and each row runs along X.
        List<List<BlockType[]>> layers = new ArrayList<>();
        List<BlockType[]> rows = null;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    rows = null;
                    continue;
                }
                if (rows == null) {
                    rows = new ArrayList<>();
                    layers.add(rows);
                }
                BlockType[] row = new BlockType[line.length()];
                for (int x = 0; x < line.length(); x++) {
                    switch (line.charAt(x)) {
                        case 'S':
                            row[x] = BlockType.BlockType_Stone;
                            break;
                        case 'G':
                            row[x] = BlockType.BlockType_Grass;
                            break;
                        case '.':
                            break;
                        default:
                            throw new IOException("unknown block symbol: " + line.charAt(x));
                    }
                }
                rows.add(row);
            }
        }
        if (layers.isEmpty()) {
            throw new IOException("blueprint is empty");
        }

        int depth = layers.get(0).size();
        int width = layers.get(0).get(0).length;
        BlockType[][][] blueprint = new BlockType[layers.size()][][];
        for (int y = 0; y < layers.size(); y++) {
            List<BlockType[]> layer = layers.get(y);
            if (layer.size() != depth) {
                throw new IOException("layers must have the same number of rows");
            }
            for (BlockType[] row : layer) {
                if (row.length != width) {
                    throw new IOException("rows must have the same width");
                }
            }
            blueprint[y] = layer.toArray(new BlockType[depth][]);
        }
        return blueprint;
    }
}
