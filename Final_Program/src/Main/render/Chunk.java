/*****************************************************************************
 *   File: Chunk.java
 *   Author: 
 *   Contributors: Keanu Arao, Adam Gonzalez
 *   Class: CS 4450 - Computer Graphics
 *
 *   Assignment: Final Program 
 *   Date last modified: 11/27/2026
 *
 *   Purpose: Represents a 30x30x30 chunk of voxel blocks.
 *              Procedurally generates 3D terrain using Simplex noise,
 *              manages block types, generates texture coordinate mappings from
 *              terrain atlas, and builds and renders Vertex Buffer Objects for
 *              vertices, colors, and textures
 **************************************************************************** */

package Main.render;
import Main.structures.Structure;
import java.nio.FloatBuffer;
import java.util.Random;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

//Added to enable texture 
import org.newdawn.slick.opengl.Texture;
import org.newdawn.slick.opengl.TextureLoader;
import org.newdawn.slick.util.ResourceLoader;

public class Chunk {
    
    static final int CHUNK_SIZE = 30;
    static final int CUBE_LENGTH = 2;
    
    private Block[][][] Blocks;
    private int VBOVertexHandle;
    private int VBOColorHandle;
    private int VBOTextureHandle;
    private int VBONormalHandle;
    private int vboWaterVertexHandle;
    private int vboWaterColorHandle;
    private int vboWaterTextureHandle;
    private int vboWaterNormalHandle;
    private int waterVertexCount;
    private int seed;
    
    private Texture texture;
    
    private int vertexCount;
    
    private int StartX;
    private int StartY;
    private int StartZ;
    
    // Public Method: Render
    // Purpose: binds vertex, color, and texture VBO buffers, configures
    //          the corresponding OpenGL pointers, and renders the chunk geometry
    public void render(){
        glPushMatrix();
        glBindBuffer(GL_ARRAY_BUFFER, VBOVertexHandle);
        glVertexPointer(3,GL_FLOAT,0,0L);
        glBindBuffer(GL_ARRAY_BUFFER,VBOColorHandle);
        glColorPointer(3,GL_FLOAT,0,0L);
        
        // Added for texture mapping
        glBindBuffer(GL_ARRAY_BUFFER, VBOTextureHandle);
        glBindTexture(GL_TEXTURE_2D, 1);
        glTexCoordPointer(2, GL_FLOAT, 0, 0L);
        
        glBindBuffer(GL_ARRAY_BUFFER, VBONormalHandle);
        glNormalPointer(GL_FLOAT, 0, 0L);

        glDrawArrays(GL_QUADS, 0, vertexCount);
        glPopMatrix();
    }
    
    // Public Method: rebuildMesh
    // Purpose: iterates through all non-air blocks in the chunk, populates
    //          position, color, and texture coordinate float buffers, and binds them
    //          to their respective OpenGL VBO handles
    public void rebuildMesh(float startX, float startY, float startZ){
        VBONormalHandle = glGenBuffers();
        VBOColorHandle = glGenBuffers();
        VBOVertexHandle = glGenBuffers();
        VBOTextureHandle = glGenBuffers();
        
        FloatBuffer VertexPositionData = 
                BufferUtils.createFloatBuffer(CHUNK_SIZE * CHUNK_SIZE * CHUNK_SIZE * 6 * 12);
        FloatBuffer VertexColorData = 
                BufferUtils.createFloatBuffer(CHUNK_SIZE * CHUNK_SIZE * CHUNK_SIZE * 6 * 12);
        FloatBuffer VertexTextureData =
                BufferUtils.createFloatBuffer(CHUNK_SIZE * CHUNK_SIZE * CHUNK_SIZE * 6 * 12);
        
        FloatBuffer normalData =
                BufferUtils.createFloatBuffer(CHUNK_SIZE * CHUNK_SIZE * CHUNK_SIZE * 6 * 12);

        vertexCount = 0;

        for (int x = 0; x < CHUNK_SIZE; x++) {
            for (int z = 0; z < CHUNK_SIZE; z++) {
                for (int y = 0; y < CHUNK_SIZE; y++) {

                    Block block = Blocks[x][y][z];

                    // null represents air, so don't create a cube.
                    if (block == null) {
                        continue;
                    }

                    VertexPositionData.put(createCube(
                            startX + x * CUBE_LENGTH,
                            startY + y * CUBE_LENGTH + (int) (CHUNK_SIZE * 0.8),
                            startZ + z * CUBE_LENGTH
                    ));

                    VertexColorData.put(
                            createCubeVertexCol(getCubeColor(block))
                    );

                    VertexTextureData.put(
                            createTexCube(0, 0, block)
                    );

                    normalData.put(createCubeNormals());

                    // Six faces with four vertices each.
                    vertexCount += 24;
                }
            }
        }
        
        
        VertexPositionData.flip();
        VertexColorData.flip();
        VertexTextureData.flip();
        normalData.flip();
        
        glBindBuffer(GL_ARRAY_BUFFER, VBOVertexHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexPositionData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ARRAY_BUFFER, VBOColorHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexColorData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        
        glBindBuffer(GL_ARRAY_BUFFER, VBONormalHandle);
        glBufferData(GL_ARRAY_BUFFER, normalData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        // Bind texture buffers
        glBindBuffer(GL_ARRAY_BUFFER, VBOTextureHandle);
        glBufferData(GL_ARRAY_BUFFER, VertexTextureData, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }
    
    private float[] createCubeNormals() {
        float[][] faceNormals = {
            {0, 1, 0},
            {0, -1, 0},
            {0, 0, -1},
            {0, 0, 1},
            {-1, 0, 0},
            {1, 0, 0}
        };

        float[] normals = new float[72];
        int index = 0;

        for (float[] normal : faceNormals) {
            for (int vertex = 0; vertex < 4; vertex++) {
                for (float component : normal) {
                    normals[index++] = component;
                }
            }
        }

        return normals;
    }

    // Private Method: createCubeVertexCol
    // Purpose: duplicates a single RGB color triple across all 24 vertices
    //          of a cube's six quad faces
    private float[] createCubeVertexCol(float[] CubeColorArray){
        float[] cubeColors = new float [CubeColorArray.length * 4 * 6];
        for (int i = 0; i < cubeColors.length; i++){
            cubeColors[i] = CubeColorArray[i % CubeColorArray.length];
        }
        return cubeColors;
    }
    
    // Public Method: createCube
    // Purpose: generates and returns the 3D vertex coordinates array for all
    //          six quad faces of a single cube
    public static float[] createCube(float x, float y, float z){
        int offset = CUBE_LENGTH / 2;
        return new float[]{
            
            // TOP QUAD
            x + offset, y + offset, z,
            x - offset, y + offset, z,
            x - offset, y + offset, z - CUBE_LENGTH,
            x + offset, y + offset, z - CUBE_LENGTH,

            // BOTTOM QUAD
            x + offset, y - offset, z - CUBE_LENGTH,
            x - offset, y - offset, z - CUBE_LENGTH,
            x - offset, y - offset, z,
            x + offset, y - offset, z,

            // FRONT QUAD
            x + offset, y + offset, z - CUBE_LENGTH,
            x - offset, y + offset, z - CUBE_LENGTH,
            x - offset, y - offset, z - CUBE_LENGTH,
            x + offset, y - offset, z - CUBE_LENGTH,

            // BACK QUAD
            x + offset, y - offset, z,
            x - offset, y - offset, z,
            x - offset, y + offset, z,
            x + offset, y + offset, z,

            // LEFT QUAD
            x - offset, y + offset, z - CUBE_LENGTH,
            x - offset, y + offset, z,
            x - offset, y - offset, z,
            x - offset, y - offset, z - CUBE_LENGTH,

            // RIGHT QUAD
            x + offset, y + offset, z,
            x + offset, y + offset, z - CUBE_LENGTH,
            x + offset, y - offset, z - CUBE_LENGTH,
            x + offset, y - offset, z
        };
    } 
    
    // Private Method: getCubeColor
    // Purpose: returns default white RGB color for textured blocks
    private float[] getCubeColor(Block block){
        return new float[] {1, 1, 1};
    }
    
    // Private Method: generateTerrain
    // Purpose: samples 2D Simplex noise to determine surface elevations and
    //          populates the 3D block array with the different block types
    private void generateTerrain(int startX, int startZ, int chunkSeed) {
        // Arguments: largest feature, persistence, seed.
        SimplexNoise noise = new SimplexNoise(32, 0.5, this.seed);

        int baseHeight = 16;
        int heightVariation = 12;
        int waterLevel = 13;

        for (int x = 0; x < CHUNK_SIZE; x++) {
            for (int z = 0; z < CHUNK_SIZE; z++) {

                // Convert the chunk's start position to block coordinates.
                int worldX = startX / CUBE_LENGTH + x;
                int worldZ = startZ / CUBE_LENGTH + z;

                double noiseValue = noise.getNoise(worldX, worldZ);

                int surfaceHeight = baseHeight
                        + (int) Math.round(noiseValue * heightVariation);

                // Keep the surface within this chunk.
                surfaceHeight = Math.max(
                        1,
                        Math.min(surfaceHeight, CHUNK_SIZE - 1)
                );

                for (int y = 0; y < CHUNK_SIZE; y++) {
                    if (y == 0) {
                        Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Bedrock);
                    } else if (y < surfaceHeight) {
                        // Subsurface layers: dirt on top, stone under
                        if (y >= surfaceHeight - 3) {
                            Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Dirt);
                        } else {
                            Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Stone);
                        }
                    } else if (y == surfaceHeight) {
                        if (surfaceHeight <= waterLevel + 1) {
                            // Top solid ground: sand if under water and along shore, else grass
                            Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Sand);
                        } else {
                            Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Grass);
                        }
                    } else if (y <= waterLevel) {
                        // Fill low valleys above sea level with water up to sea level
                        Blocks[x][y][z] = new Block(Block.BlockType.BlockType_Water);
                    } else {
                        Blocks[x][y][z] = null;
                    }
                }
            }
        }
    }
    
    // Public Method: Chunk
    // Purpose: Constructor that loads the terrain texture sheet, initializes
    //          the 3D block array, procedurally generates terrain, generates VBO handles
    //          and triggers the initial mesh build
    public Chunk(int startX, int startY, int startZ, int seed){
        try{
            texture = TextureLoader.getTexture("PNG", ResourceLoader.getResourceAsStream("lib/terrain.png"));
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        this.seed = seed;
        Blocks = new Block[CHUNK_SIZE][CHUNK_SIZE][CHUNK_SIZE];
        int chunkSeed = seed; //new Random().nextInt();
        generateTerrain(startX, startZ, chunkSeed);

        // Pick a spot near the middle of the chunk, in front of the starting camera.
        Random random = new Random(chunkSeed);
        int houseX = 8 + random.nextInt(10);
        int houseZ = 3 + random.nextInt(3);
        Structure.placeOnTerrain(Blocks, "house.txt", houseX, houseZ);
            
        VBOColorHandle = glGenBuffers();
        VBOVertexHandle = glGenBuffers();
        VBOTextureHandle = glGenBuffers();
        
        vboWaterVertexHandle = glGenBuffers();
        vboWaterColorHandle = glGenBuffers();
        vboWaterTextureHandle = glGenBuffers();
        vboWaterNormalHandle = glGenBuffers();
        
        StartX = startX;
        StartY = startY;
        StartZ = startZ;

        rebuildMesh(startX, startY, startZ);
    }
    
    // Public Method: createTexCube
    // Purpose: Maps and returns UV texture coordinates from the 16x16 terrain
    //          sprite sheet for each face of a cube based on the block's type ID
    public static float[] createTexCube(float x, float y, Block block){
        float offset = (1024/16)/1024f;
        
        switch (block.getID()){
            case 0: // Grass texture
                return new float[]{
                    // Bottom Quad (DOWN =+ y)
                    x + offset * 3, y + offset * 10,
                    x + offset * 2, y + offset * 10, 
                    x + offset * 2, y + offset * 9,
                    x + offset * 3, y + offset * 9,
                    // Top
                    x + offset * 3, y + offset * 1, 
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 0, 
                    x + offset * 3, y + offset * 0,
                    // Front Quad
                    x + offset * 3, y + offset * 0, 
                    x + offset * 4, y + offset * 0, 
                    x + offset * 4, y + offset * 1, 
                    x + offset * 3, y + offset * 1, 
                    // Back Quad
                    x + offset * 4, y + offset * 1, 
                    x + offset * 3, y + offset * 1, 
                    x + offset * 3, y + offset * 0, 
                    x + offset * 4, y + offset * 0,
                    // Left Quad
                    x + offset * 3, y + offset * 0,
                    x + offset * 4, y + offset * 0, 
                    x + offset * 4, y + offset * 1, 
                    x + offset * 3, y + offset * 1,
                    // Right Quad
                    x + offset * 3, y + offset * 0,
                    x + offset * 4, y + offset * 0, 
                    x + offset * 4, y + offset * 1, 
                    x + offset * 3, y + offset * 1
                };
            case 1: // Sand texture
                return new float[] {
                    // Bottom 
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12,
                    // Top
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12, 
                    // Front
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12,
                    // Back
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12,
                    // Left
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12,
                    // Left 
                    x + offset * 0, y + offset * 11,
                    x + offset * 1, y + offset * 11,
                    x + offset * 1, y + offset * 12,
                    x + offset * 0, y + offset * 12,        
                };
            case 2: // water
                return new float[] {
                    // Top
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 0, y + offset * 10,
                    x + offset * 1, y + offset * 10,
                    // Bottom
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 1, y + offset * 10,
                    x + offset * 0, y + offset * 10,
                    // Front
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 1, y + offset * 10,
                    x + offset * 0, y + offset * 10,
                    // Back
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 1, y + offset * 10,
                    x + offset * 0, y + offset * 10,
                    // Left
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 1, y + offset * 10,
                    x + offset * 14, y + offset * 10,
                    // Right
                    x + offset * 0, y + offset * 9,
                    x + offset * 1, y + offset * 9,
                    x + offset * 1, y + offset * 10,
                    x + offset * 0, y + offset * 10,    
                }; 
            case 3: // Dirt Texture
                return new float[] {
                    // Bottom
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                    // Top
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                    // Front
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                    // Back
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                    // Left
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                    // Right
                    x + offset * 2, y + offset * 0,
                    x + offset * 3, y + offset * 0, 
                    x + offset * 3, y + offset * 1,
                    x + offset * 2, y + offset * 1,
                };
            case 4: // Stone
                return new float[] {
                    // Top
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1,

                    // Bottom
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1,

                    // Front
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1,

                    // Back
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1,

                    // Left
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1,

                    // Right
                    x + offset * 1, y + offset * 0,
                    x + offset * 2, y + offset * 0,
                    x + offset * 2, y + offset * 1,
                    x + offset * 1, y + offset * 1
                };
            default: // Bedrock
                return new float[]{
                    // Bottom Quad (DOWN =+ y)
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2,
                    // Top
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2,
                    // Front Quad
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2,
                    // Back Quad
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2,
                    // Left Quad
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2,
                    // Right Quad
                    x + offset * 1, y + offset * 1,
                    x + offset * 2, y + offset * 1, 
                    x + offset * 2, y + offset * 2,
                    x + offset * 1, y + offset * 2
                };                
        }
        
    }
}
