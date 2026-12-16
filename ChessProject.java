import java.util.Scanner;
import java.util.Arrays;
import java.util.Random;

interface Prunes {
    boolean DELTA = true;
    boolean ASPIRATION = true;
    boolean NULL_MOVE = true;
    boolean REVERSE_FUTILITY = true;
    boolean RAZORING = true;
    boolean FUTILITY = true;
    boolean EXTENDED_FUTILITY = true;
    boolean MULTI_CUT = true;
    boolean PVS = true;
    boolean LMR = true;
    boolean TT = true;
}
public class ChessProject {
    /*

    PASTE INTO TERMINAL:
    & "C:\Users\cbh5981\Documents\jdk-27\bin\java.exe" "C:\Users\cbh5981\Documents\Chess-project-in-java\ChessProject.java"

    */
    static enum NodeType {
        PV,
        CUT,
        ALL
    }
    static enum PasserType {
        BLOCKED,
        PASSED,
        CANDIDATE,
        HELPER
    }
    static long empty, whiteToMove, blackToMove, zobristWCS, zobristWCL, zobristBCS, zobristBCL, nodes = 0L;
    static final long rightBitsOnly = Integer.MAX_VALUE;
    static final long leftBitsOnly = (-1L) ^ Integer.MAX_VALUE;
    static final long baseLeftBit = Long.lowestOneBit(leftBitsOnly);
    static final int length = 0x800000; //around 8 million
    static final long[][] zobrist = new long[64][13]; //13th slot is for if the square is available for en passant
    //references
    static final byte[] getX = {
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8,
        1, 2, 3, 4, 5, 6, 7, 8
    };
    static final byte[] getY = {
        1, 1, 1, 1, 1, 1, 1, 1,
        2, 2, 2, 2, 2, 2, 2, 2,
        3, 3, 3, 3, 3, 3, 3, 3,
        4, 4, 4, 4, 4, 4, 4, 4,
        5, 5, 5, 5, 5, 5, 5, 5,
        6, 6, 6, 6, 6, 6, 6, 6,
        7, 7, 7, 7, 7, 7, 7, 7,
        8, 8, 8, 8, 8, 8, 8, 8
    };
    static final byte[] materialWorth = {0, 0, 0, 90, -90, 50, -50, 30, -30, 30, -30, 10, -10};
    static final long[] whitePassedPawnChecks = new long[64];
    static final long[] blackPassedPawnChecks = new long[64];
    static final byte[] quadrant = {
        3, 3, 3, 3, 4, 4, 4, 4,
        3, 3, 3, 3, 4, 4, 4, 4,
        3, 3, 3, 3, 4, 4, 4, 4,
        3, 3, 3, 3, 4, 4, 4, 4,
        2, 2, 2, 2, 1, 1, 1, 1,
        2, 2, 2, 2, 1, 1, 1, 1,
        2, 2, 2, 2, 1, 1, 1, 1,
        2, 2, 2, 2, 1, 1, 1, 1
    };
    static final long[] quadrantref = {0xf0f0f0f0L, 0xf0f0f0fL, 0xf0f0f0f00000000L, 0xf0f0f0f000000000L};
    static final float[] distanceToCenter = {
        4.94975f, 4.30116f, 3.80789f, 3.53553f, 3.53553f, 3.80789f, 4.30116f, 4.94975f, 
        4.30116f, 3.53553f, 2.91548f, 2.54951f, 2.54951f, 2.91548f, 3.53553f, 4.30116f, 
        3.80789f, 2.91548f, 2.12132f, 1.58114f, 1.58114f, 2.12132f, 2.91548f, 3.80789f, 
        3.53553f, 2.54951f, 1.58114f, 0.70711f, 0.70711f, 1.58114f, 2.54951f, 3.53553f, 
        3.53553f, 2.54951f, 1.58114f, 0.70711f, 0.70711f, 1.58114f, 2.54951f, 3.53553f, 
        3.80789f, 2.91548f, 2.12132f, 1.58114f, 1.58114f, 2.12132f, 2.91548f, 3.80789f, 
        4.30116f, 3.53553f, 2.91548f, 2.54951f, 2.54951f, 2.91548f, 3.53553f, 4.30116f, 
        4.94975f, 4.30116f, 3.80789f, 3.53553f, 3.53553f, 3.80789f, 4.30116f, 4.94975f
    };
    static float[][][] safetyMultipliers = new float[64][64][13];
    static int[][] translateSquare = new int[64][8];
    static final long[] rankref = {
        0xffL,
        0xff00L,
        0xff0000L,
        0xff000000L,
        0xff00000000L,
        0xff0000000000L,
        0xff000000000000L,
        0xff00000000000000L
    };
    static final long[] fileref = {
        0x1010101010100L,
        0x2020202020200L,
        0x4040404040400L,
        0x8080808080800L,
        0x10101010101000L,
        0x20202020202000L,
        0x40404040404000L,
        0x80808080808000L
    };
    static final byte[] knightBonus = {
        -12, -10, -8,  -8, -8, -8, -10, -12,
        -10, -10, -8,  -5, -5, -8, -10, -10,
        -5,   0,   5,   5,  5,  5,  0,  -5,
        -2,   0,   5,   5,  5,  5,  0,  -2,
        0,    2,   8,  10, 10, 10,  2,   0,
        -5,   0,   5,   8,  8,  5,  0,  -5,
        -8,  -8,  -5,  -5, -5, -5, -8,  -8,
        -12, -5,  -5,  -5, -5, -5, -5,  -12 
    };
    static final long[] whiteHoleRef = new long[65536];
    static final long[] blackHoleRef = new long[65536];
    static final long[] expandTemplate = new long[6];
    static final long[] rookRelevant = new long[64];
    static final long[] bishopRelevant = new long[64];
    static final int[] bishopDx = {1, 1, -1, -1};
    static final int[] bishopDy = {-1, 1, 1, -1};
    static final int[] rookDx = {1, 0, -1, 0};
    static final int[] rookDy = {0, 1, 0, -1};
    //bitboards
    static final long[][] bishopAttacks = new long[64][];
    static final long[][] rookAttacks = new long[64][];
    //non-magic bitboards
    static final long[] whitePawnVision = {
        0x200L, 0x500L, 0xa00L, 0x1400L, 0x2800L, 0x5000L, 0xa000L, 0x4000L, 0x20000L, 0x50000L, 0xa0000L, 0x140000L,
        0x280000L, 0x500000L, 0xa00000L, 0x400000L, 0x2000000L, 0x5000000L, 0xa000000L, 0x14000000L, 0x28000000L,
        0x50000000L, 0xa0000000L, 0x40000000L, 0x200000000L, 0x500000000L, 0xa00000000L, 0x1400000000L, 0x2800000000L,
        0x5000000000L, 0xa000000000L, 0x4000000000L, 0x20000000000L, 0x50000000000L, 0xa0000000000L, 0x140000000000L,
        0x280000000000L, 0x500000000000L, 0xa00000000000L, 0x400000000000L, 0x2000000000000L, 0x5000000000000L,
        0xa000000000000L, 0x14000000000000L, 0x28000000000000L, 0x50000000000000L, 0xa0000000000000L, 0x40000000000000L,
        0x200000000000000L, 0x500000000000000L, 0xa00000000000000L, 0x1400000000000000L, 0x2800000000000000L,
        0x5000000000000000L, 0xa000000000000000L, 0x4000000000000000L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L
    };
    static final long[] blackPawnVision = {
        0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0x2L, 0x5L, 0xaL, 0x14L, 0x28L, 0x50L, 0xa0L, 0x40L, 0x200L, 0x500L,
        0xa00L, 0x1400L, 0x2800L, 0x5000L, 0xa000L, 0x4000L, 0x20000L, 0x50000L, 0xa0000L, 0x140000L, 0x280000L,
        0x500000L, 0xa00000L, 0x400000L, 0x2000000L, 0x5000000L, 0xa000000L, 0x14000000L, 0x28000000L, 0x50000000L,
        0xa0000000L, 0x40000000L, 0x200000000L, 0x500000000L, 0xa00000000L, 0x1400000000L, 0x2800000000L, 0x5000000000L,
        0xa000000000L, 0x4000000000L, 0x20000000000L, 0x50000000000L, 0xa0000000000L, 0x140000000000L, 0x280000000000L,
        0x500000000000L, 0xa00000000000L, 0x400000000000L, 0x2000000000000L, 0x5000000000000L, 0xa000000000000L,
        0x14000000000000L, 0x28000000000000L, 0x50000000000000L, 0xa0000000000000L, 0x40000000000000L
    };
    static final long[] knightVision = {
        0x20400L, 0x50800L, 0xa1100L, 0x142200L, 0x284400L, 0x508800L, 0xa01000L, 0x402000L, 0x2040004L, 0x5080008L,
        0xa110011L, 0x14220022L, 0x28440044L, 0x50880088L, 0xa0100010L, 0x40200020L, 0x204000402L, 0x508000805L,
        0xa1100110aL, 0x1422002214L, 0x2844004428L, 0x5088008850L, 0xa0100010a0L, 0x4020002040L, 0x20400040200L,
        0x50800080500L, 0xa1100110a00L, 0x142200221400L, 0x284400442800L, 0x508800885000L, 0xa0100010a000L, 0x402000204000L,
        0x2040004020000L, 0x5080008050000L, 0xa1100110a0000L, 0x14220022140000L, 0x28440044280000L, 0x50880088500000L,
        0xa0100010a00000L, 0x40200020400000L, 0x204000402000000L, 0x508000805000000L, 0xa1100110a000000L, 0x1422002214000000L,
        0x2844004428000000L, 0x5088008850000000L, 0xa0100010a0000000L, 0x4020002040000000L, 0x400040200000000L,
        0x800080500000000L, 0x1100110a00000000L, 0x2200221400000000L, 0x4400442800000000L, 0x8800885000000000L,
        0x100010a000000000L, 0x2000204000000000L, 0x4020000000000L, 0x8050000000000L, 0x110a0000000000L, 0x22140000000000L,
        0x44280000000000L, 0x88500000000000L, 0x10a00000000000L, 0x20400000000000L
    };
    static final long[] kingVision = {
        0x302L, 0x705L, 0xe0aL, 0x1c14L, 0x3828L, 0x7050L, 0xe0a0L, 0xc040L, 0x30203L, 0x70507L, 0xe0a0eL, 0x1c141cL,
        0x382838L, 0x705070L, 0xe0a0e0L, 0xc040c0L, 0x3020300L, 0x7050700L, 0xe0a0e00L, 0x1c141c00L, 0x38283800L,
        0x70507000L, 0xe0a0e000L, 0xc040c000L, 0x302030000L, 0x705070000L, 0xe0a0e0000L, 0x1c141c0000L, 0x3828380000L,
        0x7050700000L, 0xe0a0e00000L, 0xc040c00000L, 0x30203000000L, 0x70507000000L, 0xe0a0e000000L, 0x1c141c000000L,
        0x382838000000L, 0x705070000000L, 0xe0a0e0000000L, 0xc040c0000000L, 0x3020300000000L, 0x7050700000000L,
        0xe0a0e00000000L, 0x1c141c00000000L, 0x38283800000000L, 0x70507000000000L, 0xe0a0e000000000L, 0xc040c000000000L,
        0x302030000000000L, 0x705070000000000L, 0xe0a0e0000000000L, 0x1c141c0000000000L, 0x3828380000000000L,
        0x7050700000000000L, 0xe0a0e00000000000L, 0xc040c00000000000L, 0x203000000000000L, 0x507000000000000L,
        0xa0e000000000000L, 0x141c000000000000L, 0x2838000000000000L, 0x5070000000000000L, 0xa0e0000000000000L,
        0x40c0000000000000L
    };
    //magic bitboards
    static final long[] bishopMagics = {
        0x0002020202020200L, 0x0002020202020000L, 0x0004010202000000L, 0x0004040080000000L,
        0x0001104000000000L, 0x0000821040000000L, 0x0000410410400000L, 0x0000104104104000L,
        0x0000040404040400L, 0x0000020202020200L, 0x0000040102020000L, 0x0000040400800000L,
        0x0000011040000000L, 0x0000008210400000L, 0x0000004104104000L, 0x0000002082082000L,
        0x0004000808080800L, 0x0002000404040400L, 0x0001000202020200L, 0x0000800802004000L,
        0x0000800400A00000L, 0x0000200100884000L, 0x0000400082082000L, 0x0000200041041000L,
        0x0002080010101000L, 0x0001040008080800L, 0x0000208004010400L, 0x0000404004010200L,
        0x0000840000802000L, 0x0000404002011000L, 0x0000808001041000L, 0x0000404000820800L,
        0x0001041000202000L, 0x0000820800101000L, 0x0000104400080800L, 0x0000020080080080L,
        0x0000404040040100L, 0x0000808100020100L, 0x0001010100020800L, 0x0000808080010400L,
        0x0000820820004000L, 0x0000410410002000L, 0x0000082088001000L, 0x0000002011000800L,
        0x0000080100400400L, 0x0001010101000200L, 0x0002020202000400L, 0x0001010101000200L,
        0x0000410410400000L, 0x0000208208200000L, 0x0000002084100000L, 0x0000000020880000L,
        0x0000001002020000L, 0x0000040408020000L, 0x0004040404040000L, 0x0002020202020000L,
        0x0000104104104000L, 0x0000002082082000L, 0x0000000020841000L, 0x0000000000208800L,
        0x0000000010020200L, 0x0000000404080200L, 0x0000040404040400L, 0x0002020202020200L
    };
    static final long[] rookMagics = {
        0x0080001020400080L, 0x0040001000200040L, 0x0080081000200080L, 0x0080040800100080L,
        0x0080020400080080L, 0x0080010200040080L, 0x0080008001000200L, 0x0080002040800100L,
        0x0000800020400080L, 0x0000400020005000L, 0x0000801000200080L, 0x0000800800100080L,
        0x0000800400080080L, 0x0000800200040080L, 0x0000800100020080L, 0x0000800040800100L,
        0x0000208000400080L, 0x0000404000201000L, 0x0000808010002000L, 0x0000808008001000L,
        0x0000808004000800L, 0x0000808002000400L, 0x0000010100020004L, 0x0000020000408104L,
        0x0000208080004000L, 0x0000200040005000L, 0x0000100080200080L, 0x0000080080100080L,
        0x0000040080080080L, 0x0000020080040080L, 0x0000010080800200L, 0x0000800080004100L,
        0x0000204000800080L, 0x0000200040401000L, 0x0000100080802000L, 0x0000080080801000L,
        0x0000040080800800L, 0x0000020080800400L, 0x0000020001010004L, 0x0000800040800100L,
        0x0000204000808000L, 0x0000200040008080L, 0x0000100020008080L, 0x0000080010008080L,
        0x0000040008008080L, 0x0000020004008080L, 0x0000010002008080L, 0x0000004081020004L,
        0x0000204000800080L, 0x0000200040008080L, 0x0000100020008080L, 0x0000080010008080L,
        0x0000040008008080L, 0x0000020004008080L, 0x0000800100020080L, 0x0000800041000080L,
        0x00FFFCDDFCED714AL, 0x007FFCDDFCED714AL, 0x003FFFCDFFD88096L, 0x0000040810002101L,
        0x0001000204080011L, 0x0001000204000801L, 0x0001000082000401L, 0x0001FFFAABFAD1A2L
    };
    static final int[] bishopShifts = {
        58, 59, 59, 59, 59, 59, 59, 58,
        59, 59, 59, 59, 59, 59, 59, 59,
        59, 59, 57, 57, 57, 57, 59, 59,
        59, 59, 57, 55, 55, 57, 59, 59,
        59, 59, 57, 55, 55, 57, 59, 59,
        59, 59, 57, 57, 57, 57, 59, 59,
        59, 59, 59, 59, 59, 59, 59, 59,
        58, 59, 59, 59, 59, 59, 59, 58
    };
    static final int[] rookShifts = {
        52, 53, 53, 53, 53, 53, 53, 52,
        53, 54, 54, 54, 54, 54, 54, 53,
        53, 54, 54, 54, 54, 54, 54, 53,
        53, 54, 54, 54, 54, 54, 54, 53,
        53, 54, 54, 54, 54, 54, 54, 53,
        53, 54, 54, 54, 54, 54, 54, 53,
        53, 54, 54, 54, 54, 54, 54, 53,
        52, 53, 53, 53, 53, 53, 53, 52
    };
    //moves
    static int[][] movesStorage = new int[100][218];
    static int[][] movesStorageQ = new int[5][218];
    static int[] legalMoveList = new int[218]; //most number of legal moves in a position is 218
    static int[] tacticalMoves = new int[218];
    static long[] movesWithScores = new long[218];
    static long[] tacticalMovesWithScores = new long[218];
    static long[] absolutePinRestrictions = new long[64];
    //position data
    static int[] position = new int[7];
    static long currentZobrist;
    static long[] pieceBoard = new long[12];
    static byte[] mailbox = new byte[64];
    static int maxDepth;
    //move ordering heuristics
    static boolean[][] killerMoves = new boolean[100][4096];
    static int[] history = new int[4096];
    static int historyStored = 0;
    //transposition table
    static boolean[] transpositionOccupied = new boolean[length];
    static long[] zobristStorage = new long[length];
    static int[] dataStorage = new int[length];
    //metrics
    static int[] pieceActivity = new int[64], material = new int[64], centralControl = new int[64],
    space = new int[64], rooksSeventh = new int[64], outposts = new int[64];
    static int[][][] undoStack = new int[100][7][64];
    static long[] undoStackActivePieces = new long[100];
    static int undoDeep = 0;
    //misc.
    static long pieceSquares = 0L, whitePieceSquares = 0L, blackPieceSquares = 0L,
    friendlyPieceSquares = 0L, enemyPieceSquares = 0L;
    static long opposingAttackMap = 0L;
    static long controlledByWhitePawns = 0L;
    static long controlledByBlackPawns = 0L;
    static float passedPawnsCurrentScore = 0.0f; 
    static float currentEndgamePercent = 0.0f;
    static long currentActivePieces = 0L;
    static int currentPawnStructureScore = 0;
    static long relevantRookMask(int square) {
        long mask = 0L;
        int x = square % 8;
        int y = square / 8;
        for (int direction = 0; direction < 4; direction++) {
            int currentX = x;
            int currentY = y;
            while (true) {
                int nextX = currentX + rookDx[direction];
                int nextY = currentY + rookDy[direction];
                if (nextX < 0 || nextX >= 8 || nextY < 0 || nextY >= 8) break;
                // The final square on each ray is not relevant to the hash.
                if (currentX != x || currentY != y) mask |= 1L << (currentX + 8 * currentY);
                currentX = nextX;
                currentY = nextY;
            }
        }
        return mask;
    }
    static long relevantBishopMask(int square) {
        long mask = 0L;
        int x = square % 8;
        int y = square / 8;

        for (int direction = 0; direction < 4; direction++) {
            int currentX = x;
            int currentY = y;

            while (true) {
                int nextX = currentX + bishopDx[direction];
                int nextY = currentY + bishopDy[direction];
                if (nextX < 0 || nextX >= 8 || nextY < 0 || nextY >= 8) break;

                // The final square on each ray is not relevant to the hash.
                if (currentX != x || currentY != y) {
                    mask |= 1L << (currentX + 8 * currentY);
                }

                currentX = nextX;
                currentY = nextY;
            }
        }
        return mask;
    }
    static long fillWithRook(int square, long pieces) {
        long output = 1L << square;
        for (int i = 0; i < 4; i++) {
            int currentX = square % 8 + rookDx[i];
            int currentY = square / 8 + rookDy[i];
            while (currentX >= 0 && currentX < 8 && currentY >= 0 && currentY < 8) {
                long addition = 1L << (currentX + 8 * currentY);
                output |= addition;
                if ((addition & pieces) != 0) break;
                currentX += rookDx[i];
                currentY += rookDy[i];
            }
        }
        return output & ~(1L << square);
    }
    static long fillWithBishop(int square, long pieces) {
        long output = 1L << square;
        for (int i = 0; i < 4; i++) {
            int currentX = square % 8 + bishopDx[i];
            int currentY = square / 8 + bishopDy[i];
            while (currentX >= 0 && currentX < 8 && currentY >= 0 && currentY < 8) {
                long addition = 1L << (currentX + 8 * currentY);
                output |= addition;
                if ((addition & pieces) != 0) break;
                currentX += bishopDx[i];
                currentY += bishopDy[i];
            }
        }
        return output & ~(1L << square);
    }
    static long buildCheckRay(int checkOrigin, int piece) {
        int king = Long.numberOfTrailingZeros(pieceBoard[1 - position[0]]);
        int deltaX = 0, deltaY = 0;
        switch (piece) {
            case 3: case 4:
                if (getX[king] == getX[checkOrigin-1] || getY[king] == getY[checkOrigin-1])
                return buildCheckRay(checkOrigin, piece + 2); //rook
                else return buildCheckRay(checkOrigin, piece + 4); //bishop
            case 5: case 6:
                if (getX[king] == getX[checkOrigin-1]) {
                    if (getY[king] > getY[checkOrigin-1]) deltaY = -1;
                    else if (getY[king] < getY[checkOrigin-1]) deltaY = 1;
                    else throw new IllegalArgumentException("that wasn't supposed to happen");
                } else if (getY[king] == getY[checkOrigin-1]) {
                    if (getX[king] > getX[checkOrigin-1]) deltaX = -1;
                    else if (getX[king] < getX[checkOrigin-1]) deltaX = 1;
                    else throw new IllegalArgumentException("that wasn't supposed to happen");
                } else throw new IllegalArgumentException("that wasn't supposed to happen");
                break;
            case 7: case 8:
                if (getX[king] > getX[checkOrigin-1]) {
                    if (getY[king] > getY[checkOrigin-1]) {deltaX = -1; deltaY = -1;}
                    else if (getY[king] < getY[checkOrigin-1]) {deltaX = -1; deltaY = 1;}
                    else throw new IllegalArgumentException("that wasn't supposed to happen");
                } else if (getX[king] < getX[checkOrigin-1]) {
                    if (getY[king] > getY[checkOrigin-1]) {deltaX = 1; deltaY = -1;}
                    else if (getY[king] < getY[checkOrigin-1]) {deltaX = 1; deltaY = 1;}
                    else throw new IllegalArgumentException("that wasn't supposed to happen");
                } else throw new IllegalArgumentException("that wasn't supposed to happen");
                break;
            case 9: case 10: case 11: case 12: return (1L << (checkOrigin - 1));
            default: break;
        }
        long output = 0L;
        int square = king + 1;
        while (square != checkOrigin) {
            square += 8 * deltaY + deltaX;
            output |= (1L << (square-1));
        }
        return output;
    }
    static int occupancyIndexRook(int squareid, long occupancy) {
        return (int) (((occupancy & rookRelevant[squareid]) * rookMagics[squareid]) >>> rookShifts[squareid]);
    }
    static int occupancyIndexBishop(int squareid, long occupancy) {
        return (int) (((occupancy & bishopRelevant[squareid]) * bishopMagics[squareid]) >>> bishopShifts[squareid]);
    }
    static long expand(long occupancy, long mask) {
        //Long.compress and Long.expand don't exist on some mobile apps for java
        long m0 = mask;
        long mk = ~mask << 1;
        for (int i = 0; i < 6; i++) {
            long mp = mk ^ (mk << 1);
            mp ^= mp << 2;
            mp ^= mp << 4;
            mp ^= mp << 8;
            mp ^= mp << 16;
            mp ^= mp << 32;
            long mv = mp & mask;
            expandTemplate[i] = mv;
            mask = (mask ^ mv) | (mv >>> (1 << i));
            mk &= ~mp;
        }
        for (int i = 5; i >= 0; i--) {
            long mv = expandTemplate[i];
            long t = occupancy << (1 << i);
            occupancy = (occupancy & ~mv) | (t & mv);
        }
        return occupancy & m0;
    }
    //attack maps
    static long getBitboard(int square, long allPieces, int piece) {
        switch (piece) {
            case 1: case 2: return kingVision[square];
            case 3: return getBitboard(square, allPieces, 5) | getBitboard(square, allPieces, 7);
            case 4: return getBitboard(square, allPieces, 6) | getBitboard(square, allPieces, 8);
            case 5: case 6: return rookAttacks[square][occupancyIndexRook(square, allPieces)];
            case 7: case 8: return bishopAttacks[square][occupancyIndexBishop(square, allPieces)];
            case 9: case 10: return knightVision[square];
            case 11: return whitePawnVision[square];
            case 12: return blackPawnVision[square];
            default: return 0L; //placeholder
        }
    }
    static long getCompositeBitboard(long squares, long allPieces) {
        long output = 0L;
        while (squares != 0) {
            int squareid = Long.numberOfTrailingZeros(squares);
            output |= getBitboard(squareid, allPieces, mailbox[squareid]);
            squares &= (squares - 1);
        }
        return output;
    }
    static int translate(int square, int x, int y) {
        if (getX[square-1] + x > 8 || getX[square-1] + x < 1) {
            return 0;
        }
        if (getY[square-1] + y > 8 || getY[square-1] + y < 1) {
            return 0;
        }
        return square + x + 8 * y;
    }
    static char getChar(int piece) {
        switch (piece) {
            case 1: return 'K';
            case 2: return 'k';
            case 3: return 'Q';
            case 4: return 'q';
            case 5: return 'R';
            case 6: return 'r';
            case 7: return 'B';
            case 8: return 'b';
            case 9: return 'N';
            case 10: return 'n';
            case 11: return 'P';
            case 12: return 'p';
            default: return '0';
        }
    }
    static int getId(char piece) {
        switch (piece) {
            case 'K': return 1;
            case 'k': return 2;
            case 'Q': return 3;
            case 'q': return 4;
            case 'R': return 5;
            case 'r': return 6;
            case 'B': return 7;
            case 'b': return 8;
            case 'N': return 9;
            case 'n': return 10;
            case 'P': return 11;
            case 'p': return 12;
            default: return 0;
        }
    }
    static boolean color(int piece) {
        return (piece % 2) == 1;
    }
    static void storeQuietMove(int move, int depth) {
        int moveStart = extractStart(move) - 1;
        int moveEnd = extractEnd(move) - 1;
        int requiredIndex = (moveStart << 6) | moveEnd;
        killerMoves[depth-1][requiredIndex] = true;
        history[requiredIndex] = Math.min(history[requiredIndex] + 1, 500); //store history
    }
    static void store(int evaluation, int bestMove, int depth, int bound) {
        int index = (int)(currentZobrist & (length - 1));
        int depthNow = extractTranspositionData(dataStorage[index], 2);
        if (depth >= depthNow) {
            zobristStorage[index] = currentZobrist;
            dataStorage[index] = compressTranspositionData(evaluation, bestMove, depth, bound);
            transpositionOccupied[index] = true;
        }
    }
    static int getTranspositionIndex() {
        int index = (int)(currentZobrist & (length - 1));
        if (transpositionOccupied[index] && currentZobrist == zobristStorage[index]) return index;
        return -1;
    }
    static int compress(int start, int end) {
        //only takes up 12 bits
        return ((start - 1) << 6) | (end - 1);
    }
    static int extractStart(int compressed) {
        return (compressed >> 6) + 1;
    }
    static int extractEnd(int compressed) {
        return (compressed & 0x3f) + 1;
    }
    static int compressTranspositionData(int eval, int move, int depth, int bound) {
        /*
        Eval: 14 bits
        Move: 12 bits
        Depth: 4 bits (max 15)
        Bound: 2 bits
        Total: 32 bits
        */
        return (bound + 1) | ((depth & 15) << 2) | (move << 6) | ((eval + 8192) << 18);
    }
    static int extractTranspositionData(int compressedData, int what) {
        switch (what) {
            case 0: return (compressedData >>> 18) - 8192;
            case 1: return (compressedData >>> 6) & 4095;
            case 2: return (compressedData >>> 2) & 15;
            case 3: return (compressedData & 3) - 1;
            default: throw new IllegalArgumentException("Unknown transposition-data field: " + what);
        }
    }
    static int bishopPairBonus(boolean tactical) {
        int whiteBishops = Long.bitCount(pieceBoard[6]);
        int blackBishops = Long.bitCount(pieceBoard[7]);
        int whiteBonus = (whiteBishops >= 2 && tactical) ? 2 : (whiteBishops >= 2 && !tactical) ? 1 : 0;
        int blackBonus = (blackBishops >= 2 && tactical) ? -2 : (blackBishops >= 2 && !tactical) ? -1 : 0;
        return whiteBonus + blackBonus;
    }
    static int currentCount() {
        int whiteKingSquare = Long.numberOfTrailingZeros(pieceBoard[0]);
        int blackKingSquare = Long.numberOfTrailingZeros(pieceBoard[1]);
        float whiteKingDistance = distanceToCenter[whiteKingSquare];
        float blackKingDistance = distanceToCenter[blackKingSquare];
        float whiteKingActivity = 2 * (10 - whiteKingDistance * 1.7f) * currentEndgamePercent;
        float blackKingActivity = -2 * (10 - blackKingDistance * 1.7f) * currentEndgamePercent;
        float whiteKingSafety = 2 * (10 - whiteKingDistance * 1.7f) * (1 - currentEndgamePercent);
        float blackKingSafety = -2 * (10 - blackKingDistance * 1.7f) * (1 - currentEndgamePercent);
        long blackPiecesClose = blackPieceSquares & quadrantref[quadrant[whiteKingSquare]-1];
        long whitePiecesClose = whitePieceSquares & quadrantref[quadrant[blackKingSquare]-1];
        //only include super close pieces
        while (blackPiecesClose != 0) {
            int squareid = Long.numberOfTrailingZeros(blackPiecesClose);
            int newPiece = mailbox[squareid];
            long thatPieceVision = getBitboard(squareid, pieceSquares, newPiece);
            while (thatPieceVision != 0) {
                int squareSeen = Long.numberOfTrailingZeros(thatPieceVision);
                //factor in how far away squareSeen is to the king and how powerful the seeing piece is
                whiteKingSafety -= safetyMultipliers[whiteKingSquare][squareSeen][newPiece];
                thatPieceVision &= (thatPieceVision - 1);
            }
            blackPiecesClose &= (blackPiecesClose - 1);
        }
        while (whitePiecesClose != 0) {
            int squareid = Long.numberOfTrailingZeros(whitePiecesClose);
            int newPiece = mailbox[squareid];
            long thatPieceVision = getBitboard(squareid, pieceSquares, newPiece);
            while (thatPieceVision != 0) {
                int squareSeen = Long.numberOfTrailingZeros(thatPieceVision);
                //factor in how far away squareSeen is to the king and how powerful the seeing piece is
                blackKingSafety += safetyMultipliers[blackKingSquare][squareSeen][newPiece];
                thatPieceVision &= (thatPieceVision - 1);
            }
            whitePiecesClose &= (whitePiecesClose - 1);
        }
        int outputTactical = 0;
        int outputNontactical = 0;
        int materialDifferential = 0;
        float activePiecesModifier = Math.min(Long.bitCount(currentActivePieces), 4) / 4.0f;
        long pieceSquaresCopy = pieceSquares;
        while (pieceSquaresCopy != 0) {
            int s = Long.numberOfTrailingZeros(pieceSquaresCopy);
            outputTactical += pieceActivity[s] + centralControl[s]
            + rooksSeventh[s] + (space[s] + outposts[s]) / 3;
            outputNontactical += centralControl[s] + space[s] + outposts[s]
            + (pieceActivity[s] + rooksSeventh[s]) / 3;
            materialDifferential += material[s];
            pieceSquaresCopy &= (pieceSquaresCopy - 1);
        }
        int tacticalOutput = outputTactical + Math.round(whiteKingActivity + whiteKingSafety + blackKingActivity + blackKingSafety)
        + ((position[0] == 1) ? 1 : -1) + bishopPairBonus(true);
        int nontacticalOutput = outputNontactical + Math.round((whiteKingActivity + whiteKingSafety + blackKingActivity + blackKingSafety) / 3.0f)
        + ((position[0] == 1) ? 1 : -1) + bishopPairBonus(false);
        //material matters more in the endgame
        float materialModifier = 1 + currentEndgamePercent;
        if ((pieceBoard[2] | pieceBoard[3] | pieceBoard[4] | pieceBoard[5]) == 0) {
            if ((pieceBoard[6] | pieceBoard[7] | pieceBoard[8] | pieceBoard[9]) == 0) {
                //pawn endgame, any material advantage is practically decisive
                materialModifier = 5;
            }
            //minor piece endgame, any material advantage is very important
            else materialModifier = 3;
        }
        float subtotal = activePiecesModifier * tacticalOutput
        + (1 - activePiecesModifier) * nontacticalOutput + materialDifferential * materialModifier + currentPawnStructureScore;
        return Math.round(subtotal + passedPawnsCurrentScore);
    }
    static long getWhiteHoles(long whitePawns) {
        //en passant doesn't affect holes
        long whiteHoles = 0L;
        //third rank holes
        if ((whitePawns & 0x200L) == 0) whiteHoles |= 0x10000L;
        if ((whitePawns & 0x500L) == 0) whiteHoles |= 0x20000L;
        if ((whitePawns & 0xa00L) == 0) whiteHoles |= 0x40000L;
        if ((whitePawns & 0x1400L) == 0) whiteHoles |= 0x80000L;
        if ((whitePawns & 0x2800L) == 0) whiteHoles |= 0x100000L;
        if ((whitePawns & 0x5000L) == 0) whiteHoles |= 0x200000L;
        if ((whitePawns & 0xa000L) == 0) whiteHoles |= 0x400000L;
        if ((whitePawns & 0x4000L) == 0) whiteHoles |= 0x800000L;
        //fourth rank holes
        if ((whitePawns & 0x20200L) == 0) whiteHoles |= 0x1000000L;
        //pawn on b2 still has the POTENTIAL to control a4, even if it doesn't right now
        //a hole is a square that can't ever be controlled by a pawn without pawn-captures
        if ((whitePawns & 0x50500L) == 0) whiteHoles |= 0x2000000L;
        if ((whitePawns & 0xa0a00L) == 0) whiteHoles |= 0x4000000L;
        if ((whitePawns & 0x1414000L) == 0) whiteHoles |= 0x8000000L;
        if ((whitePawns & 0x2828000L) == 0) whiteHoles |= 0x10000000L;
        if ((whitePawns & 0x5050000L) == 0) whiteHoles |= 0x20000000L;
        if ((whitePawns & 0xa0a0000L) == 0) whiteHoles |= 0x40000000L;
        if ((whitePawns & 0x4040000L) == 0) whiteHoles |= 0x80000000L;
        return whiteHoles;
    }
    static long getBlackHoles(long blackPawns) {
        long blackHoles = 0L;
        //third rank holes
        if ((blackPawns & 0x2000000000000L) == 0) blackHoles |= 0x10000000000L;
        if ((blackPawns & 0x5000000000000L) == 0) blackHoles |= 0x20000000000L;
        if ((blackPawns & 0xa000000000000L) == 0) blackHoles |= 0x40000000000L;
        if ((blackPawns & 0x14000000000000L) == 0) blackHoles |= 0x80000000000L;
        if ((blackPawns & 0x28000000000000L) == 0) blackHoles |= 0x100000000000L;
        if ((blackPawns & 0x50000000000000L) == 0) blackHoles |= 0x200000000000L;
        if ((blackPawns & 0xa0000000000000L) == 0) blackHoles |= 0x400000000000L;
        if ((blackPawns & 0x40000000000000L) == 0) blackHoles |= 0x800000000000L;
        //fourth rank holes
        if ((blackPawns & 0x2020000000000L) == 0) blackHoles |= 0x100000000L;
        if ((blackPawns & 0x5050000000000L) == 0) blackHoles |= 0x200000000L;
        if ((blackPawns & 0xa0a0000000000L) == 0) blackHoles |= 0x400000000L;
        if ((blackPawns & 0x141400000000000L) == 0) blackHoles |= 0x800000000L;
        if ((blackPawns & 0x282800000000000L) == 0) blackHoles |= 0x1000000000L;
        if ((blackPawns & 0x505000000000000L) == 0) blackHoles |= 0x2000000000L;
        if ((blackPawns & 0xa0a000000000000L) == 0) blackHoles |= 0x4000000000L;
        if ((blackPawns & 0x404000000000000L) == 0) blackHoles |= 0x8000000000L;
        return blackHoles;
    }
    static void update(int square) {
        pieceActivity[square-1] = 0;
        material[square-1] = 0;
        centralControl[square-1] = 0;
        space[square-1] = 0;
        rooksSeventh[square-1] = 0;
        outposts[square-1] = 0;
        int piece = mailbox[square-1];
        if (piece == 0) return;
        int modifier = (piece % 2 == 1) ? 1 : -1;
        long controlledByEnemyPawns = (piece % 2 == 1) ? controlledByBlackPawns : controlledByWhitePawns;
        long pieceVision = getBitboard(square-1, pieceSquares, piece);
        if ((pieceVision & (1L << 27)) != 0 && piece != 1 && piece != 2)
        centralControl[square-1] = centralControl[square-1] + modifier;
        if ((pieceVision & (1L << 28)) != 0 && piece != 1 && piece != 2)
        centralControl[square-1] = centralControl[square-1] + modifier;
        if ((pieceVision & (1L << 35)) != 0 && piece != 1 && piece != 2)
        centralControl[square-1] = centralControl[square-1] + modifier;
        if ((pieceVision & (1L << 36)) != 0 && piece != 1 && piece != 2)
        centralControl[square-1] = centralControl[square-1] + modifier;
        material[square-1] = materialWorth[piece];
        int equivalentY = 9 - getY[square-1];
        int equivalent = getX[square-1] + 8 * (equivalentY - 1);
        int addition;
        switch (piece) {
            case 3:
            case 4:
                pieceActivity[square-1] = modifier * (Long.bitCount(pieceVision & (~controlledByEnemyPawns)) / 2);
                break;
            case 5:
                pieceActivity[square-1] = modifier * Long.bitCount(pieceVision & (~controlledByEnemyPawns));
                if (getY[square-1] == 7) rooksSeventh[square-1] = 15;
                if (getY[square-1] == 6 || getY[square-1] == 8) rooksSeventh[square-1] = 5;
                break;
            case 6:
                pieceActivity[square-1] = modifier * Long.bitCount(pieceVision & (~controlledByEnemyPawns));
                if (getY[square-1] == 2) rooksSeventh[square-1] = -15;
                if (getY[square-1] == 3 || getY[square-1] == 1) rooksSeventh[square-1] = -5;
                break;
            case 7:
                pieceActivity[square-1] = modifier * Long.bitCount(pieceVision & (~controlledByEnemyPawns));
                if ((square == 36 || square == 37) && ((1L << (square - 1))
                & blackHoleRef[(int)((pieceBoard[11] & 0xffff0000000000L) >>> 40)]) != 0) {
                    if (piecePresent(11, translateSquare[square-1][7])
                    || piecePresent(11, translateSquare[square-1][5]))
                    outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? 4 : 2;
                }
                break;
            case 8:
                pieceActivity[square-1] = modifier * Long.bitCount(pieceVision & (~controlledByEnemyPawns));
                if ((square == 28 || square == 29) && ((1L << (square - 1))
                & whiteHoleRef[(int)((pieceBoard[10] & 0xffff00L) >>> 8)]) != 0) {
                    if (piecePresent(12, translateSquare[square-1][1])
                    || piecePresent(12, translateSquare[square-1][3]))
                    outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? -4 : -2;
                }
                break;
            case 9:
                pieceActivity[square-1] = modifier * knightBonus[square-1];
                if (((1L << (square - 1)) & blackHoleRef[(int)((pieceBoard[11] & 0xffff0000000000L) >>> 40)]) != 0) {
                    if (piecePresent(11, translateSquare[square-1][7])
                    || piecePresent(11, translateSquare[square-1][5]))
                    outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? 10 : 5;
                    else outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? 5 : 3;
                }
                break;
            case 10:
                pieceActivity[square-1] = modifier * knightBonus[equivalent-1];
                if (((1L << (square - 1)) & whiteHoleRef[(int)((pieceBoard[10] & 0xffff00L) >>> 8)]) != 0) {
                    if (piecePresent(12, translateSquare[square-1][1])
                    || piecePresent(12, translateSquare[square-1][3]))
                    outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? -10 : -5;
                    else outposts[square-1] = (getX[square-1] >= 3 && getX[square-1] <= 6) ? -5 : -3;
                }
                break;
            case 11:
                addition = getY[square-1] * getY[square-1];
                if (currentEndgamePercent > 0.9) {
                    //outside passed pawns are super valuable in the endgame
                    if (getX[square-1] == 3 || getX[square-1] == 6) space[square-1] = Math.round(addition / 12.0f);
                    else if (getX[square-1] == 4 || getX[square-1] == 5) space[square-1] = Math.round(addition / 7.0f);
                    else space[square-1] = Math.round(addition / 4.0f);
                } else {
                    //central space is more valuable in the middlegame
                    if (getX[square-1] == 3 || getX[square-1] == 6) space[square-1] = Math.round(addition / 4.0f);
                    else if (getX[square-1] == 4 || getX[square-1] == 5) space[square-1] = Math.round(addition / 7.0f);
                    else space[square-1] = Math.round(addition / 12.0f);
                }
                break;
            case 12:
                addition = -1 * (9 - getY[square-1]) * (9 - getY[square-1]);
                if (currentEndgamePercent > 0.9) {
                    //outside passed pawns are super valuable in the endgame
                    if (getX[square-1] == 3 || getX[square-1] == 6) space[square-1] = Math.round(addition / 12.0f);
                    else if (getX[square-1] == 4 || getX[square-1] == 5) space[square-1] = Math.round(addition / 7.0f);
                    else space[square-1] = Math.round(addition / 4.0f);
                } else {
                    //central space is more valuable in the middlegame
                    if (getX[square-1] == 3 || getX[square-1] == 6) space[square-1] = Math.round(addition / 4.0f);
                    else if (getX[square-1] == 4 || getX[square-1] == 5) space[square-1] = Math.round(addition / 7.0f);
                    else space[square-1] = Math.round(addition / 12.0f);
                }
                break;
            default: break;
        }
        if ((piece % 2 == 1) ? (pieceActivity[square-1] >= 8) : (pieceActivity[square-1] <= -8))
        currentActivePieces |= 1L << (square - 1);
        else currentActivePieces &= ~(1L << (square - 1));
    }
    static void updateEvaluation(long squares) {
        while (squares != 0) {
            update(Long.numberOfTrailingZeros(squares) + 1);
            squares &= (squares - 1);
        }
    }
    static long occupiedSquares(boolean color) {
        return (color ? (
            pieceBoard[0] | pieceBoard[2] | pieceBoard[4] | pieceBoard[6] | pieceBoard[8] | pieceBoard[10]
        ) : (
            pieceBoard[1] | pieceBoard[3] | pieceBoard[5] | pieceBoard[7] | pieceBoard[9] | pieceBoard[11]
        ));
    }
    static boolean isEmpty(int square) {
        return (pieceSquares & (1L << (square-1))) == 0;
    }
    static boolean piecePresent(int piece, int square) {
        if (square == 0) return false;
        return (pieceBoard[piece-1] & (1L << (square-1))) != 0;
    }
    static int sizeOfKingBox(int checkmateMode) {
        if ((checkmateMode > 0) != (position[0] == 1)) return 0;
        int enemyKing = Long.numberOfTrailingZeros(pieceBoard[1-position[0]]);
        long heavyPieces = (checkmateMode > 0) ? (pieceBoard[2] | pieceBoard[4]) : (pieceBoard[3] | pieceBoard[5]);
        long controlledBits = 0L;
        long heavyCopy = heavyPieces;
        while (heavyCopy != 0) {
            controlledBits |= getBitboard(Long.numberOfTrailingZeros(heavyCopy), pieceSquares, 5);
            heavyCopy &= (heavyCopy-1);
        }
        int currentX, currentY, currentSquare, sizeX = 1, sizeY = 1;
        long currentBit;
        int kingX = getX[enemyKing]-1;
        int kingY = getY[enemyKing]-1;
        for (int i = 0; i < 4; i++) {
            currentX = kingX;
            currentY = kingY;
            currentSquare = currentY * 8 + currentX;
            currentBit = 1L << currentSquare;
            while (currentX >= 0 && currentX < 8 && currentY >= 0 && currentY < 8 && (currentBit & controlledBits) == 0) {
                if (currentSquare != enemyKing) {
                    if (i % 2 == 0) sizeX++;
                    else sizeY++;
                }
                currentX += rookDx[i];
                currentY += rookDy[i];
                currentSquare = currentY * 8 + currentX;
                currentBit = 1L << currentSquare;
            }
        }
        return sizeX * sizeY;
    }
    static void display() {
        char[] output = new char[64];
        for (int i = 0; i < 12; i++) {
            long bitboardCopy = pieceBoard[i];
            while (bitboardCopy != 0) {
                output[Long.numberOfTrailingZeros(bitboardCopy)] = getChar(i+1);
                bitboardCopy &= (bitboardCopy-1);
            }
        }
        for (int i = 7; i >= 0; i--) {
            for (int j = 0; j < 8; j++) {
                System.out.print((output[i * 8 + j] == 0) ? " " : output[i * 8 + j]);
                System.out.print(" ");
            }
            System.out.println("");
        }
    }
    static void displayStats() {
        int materialCount = 0, pieceActivityCount = 0, centralControlCount = 0,
        spaceCount = 0, rookCount = 0, outpostsCount = 0;
        for (int s = 0; s < 64; s++) {
            materialCount += material[s];
            pieceActivityCount += pieceActivity[s];
            centralControlCount += centralControl[s];
            spaceCount += space[s];
            rookCount += rooksSeventh[s];
            outpostsCount += outposts[s];
        }
        System.out.print("Current zobrist hash: ");
        System.out.println(currentZobrist);
        System.out.println("In check? " + ((inCheck()) ? "yes" : "no"));
        System.out.print("Legal moves: ");
        int quantity = generateMoves();
        for (int i = 0; i < quantity; i++) {
            int start = extractStart(legalMoveList[i]);
            int end = extractEnd(legalMoveList[i]);
            int x1 = getX[start-1];
            int y1 = getY[start-1];
            int x2 = getX[end-1];
            int y2 = getY[end-1];
            System.out.printf("%c%d%c%d", ((char)(x1 + 96)), y1, ((char)(x2 + 96)), y2);
            System.out.print(", ");
        }
        sortMoves(quantity, 99);
        System.out.println("");
        System.out.print("After move ordering: ");
        for (int i = 0; i < quantity; i++) {
            int start = extractStart(legalMoveList[i]);
            int end = extractEnd(legalMoveList[i]);
            int x1 = getX[start-1];
            int y1 = getY[start-1];
            int x2 = getX[end-1];
            int y2 = getY[end-1];
            System.out.printf("%c%d%c%d", ((char)(x1 + 96)), y1, ((char)(x2 + 96)), y2);
            System.out.print(", ");
        }
        System.out.println("");
        System.out.println("Checkmate algorithm activated? " + ((simpleCheckmate() == 0) ? "no" : "yes"));
        System.out.print("Material count: ");
        System.out.println(materialCount);
        System.out.print("Piece activity differential: ");
        System.out.println(pieceActivityCount);
        System.out.print("Central control differential: ");
        System.out.println(centralControlCount);
        System.out.print("Space differential: ");
        System.out.println(spaceCount);
        System.out.print("Advanced rook differential: ");
        System.out.println(rookCount);
        System.out.print("Outposts: ");
        System.out.println(outpostsCount);
        System.out.print("Number of really active pieces: ");
        System.out.println(Long.bitCount(currentActivePieces));
        System.out.printf("Endgame multiplier: %f\n", currentEndgamePercent);
        System.out.print("Static evaluation: ");
        System.out.println(currentCount());
    }
    static long legalMovesBasic(int square, boolean checkCastling) {
        long output = 0L;
        int piece = mailbox[square-1];
        boolean color = color(piece);
        if (piece == 11) {
            //pawn
            int candidate = translateSquare[square-1][1];
            int occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied != 0 && color(occupied) != color && occupied != 2) {
                output |= (1L << (candidate-1));
            }
            candidate = translateSquare[square-1][3];
            occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied != 0 && color(occupied) != color && occupied != 2) {
                output |= (1L << (candidate-1));
            }
            candidate = translateSquare[square-1][2];
            occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied == 0) {
                output |= (1L << (candidate-1));
                candidate = translateSquare[candidate-1][2];
                occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
                if (candidate != 0 && occupied == 0 && square > 8 && square <= 16) {
                    output |= (1L << (candidate-1));
                }
            }
            if (position[5] != 0 && (pieceSquares & (1L << (position[5]-1))) == 0 &&
                    (position[5] == translateSquare[square-1][1] || position[5] == translateSquare[square-1][3])) {
                output |= (1L << (position[5]-1));
            }
        } else if (piece == 12) {
            //pawn
            int candidate = translateSquare[square-1][7];
            int occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied != 0 && color(occupied) != color && occupied != 1) {
                output |= (1L << (candidate-1));
            }
            candidate = translateSquare[square-1][5];
            occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied != 0 && color(occupied) != color && occupied != 1) {
                output |= (1L << (candidate-1));
            }
            candidate = translateSquare[square-1][6];
            occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
            if (candidate != 0 && occupied == 0) {
                output |= (1L << (candidate-1));
                candidate = translateSquare[candidate-1][6];
                occupied = (candidate == 0) ? 0 : mailbox[candidate-1];
                if (occupied == 0 && square > 48 && square <= 56) {
                    output |= (1L << (candidate-1));
                }
            }
            if (position[5] != 0 && (pieceSquares & (1L << (position[5]-1))) == 0 &&
                    (position[5] == translateSquare[square-1][7] || position[5] == translateSquare[square-1][5])) {
                output |= (1L << (position[5]-1));
            }
        } else {
            long squares = getBitboard(square-1, pieceSquares, piece);
            while (squares != 0) {
                int p = mailbox[Long.numberOfTrailingZeros(squares)];
                if (p == 0 || (color(p) != color && p != 1 && p != 2)) {
                    output |= squares & (-squares);
                }
                squares &= (squares-1);
            }
        }
        if (checkCastling && (piece == 1 || piece == 2)) {
            if (square == 5) {
                if (position[1] == 1 && ((pieceBoard[4] & (1L << 7)) != 0) && isEmpty(6) && isEmpty(7)) {
                    if ((opposingAttackMap & 32L) == 0 && (opposingAttackMap & 64L) == 0)
                    output |= (1L << 6);
                }
                if (position[2] == 1 && ((pieceBoard[4] & 1L) != 0) && isEmpty(4) && isEmpty(3) && isEmpty(2)) {   
                    if ((opposingAttackMap & 8L) == 0 && (opposingAttackMap & 4L) == 0)
                    output |= 4L;
                }
            }
            if (square == 61) {
                if (position[3] == 1 && ((pieceBoard[5] & (1L << 63)) != 0) && isEmpty(62) && isEmpty(63)) {
                    if ((opposingAttackMap & (1L << 61)) == 0 && (opposingAttackMap & (1L << 62)) == 0)
                    output |= (1L << 62);
                }
                if (position[4] == 1 && ((pieceBoard[5] & (1L << 56)) != 0) && isEmpty(60) && isEmpty(59) && isEmpty(58)) {
                    if ((opposingAttackMap & (1L << 59)) == 0 && (opposingAttackMap & (1L << 58)) == 0)
                    output |= (1L << 58);
                }
            }
        }
        return output;
    }
    static void makeMove(int move) {
        System.arraycopy(pieceActivity, 0, undoStack[undoDeep][0], 0, 64);
        System.arraycopy(material, 0, undoStack[undoDeep][1], 0, 64);
        System.arraycopy(centralControl, 0, undoStack[undoDeep][2], 0, 64);
        System.arraycopy(space, 0, undoStack[undoDeep][4], 0, 64);
        System.arraycopy(rooksSeventh, 0, undoStack[undoDeep][5], 0, 64);
        System.arraycopy(outposts, 0, undoStack[undoDeep][6], 0, 64);
        undoStackActivePieces[undoDeep] = currentActivePieces;
        undoDeep++;
        int start = extractStart(move);
        int end = extractEnd(move);
        int piece = mailbox[start-1];
        int captured = mailbox[end-1];
        int epSquare = position[5];
        boolean tacticalMove = isTacticalMove(move);
        if (position[5] != 0 && piece != 11 && piece != 12) {
            currentZobrist ^= zobrist[position[5]-1][12];
            position[5] = 0;
        }
        boolean pawnStructureChanged = piece == 11 || piece == 12 || captured == 11 || captured == 12;
        position[6]++;
        if (captured != 0) {
            position[6] = 0;
            if (end == 1 && captured == 5 && position[2] != 0) {
                position[2] = 0;
                currentZobrist ^= zobristWCL;
            }
            if (end == 8 && captured == 5 && position[1] != 0) {
                position[1] = 0;
                currentZobrist ^= zobristWCS;
            }
            if (end == 57 && captured == 6 && position[4] != 0) {
                position[4] = 0;
                currentZobrist ^= zobristBCL;
            }
            if (end == 64 && captured == 6 && position[3] != 0) {
                position[3] = 0;
                currentZobrist ^= zobristBCS;
            }
            pieceBoard[captured-1] ^= (1L << (end - 1));
            currentZobrist ^= zobrist[end-1][captured-1];
        }
        pieceBoard[piece-1] |= (1L << (end - 1));
        pieceBoard[piece-1] ^= (1L << (start - 1));
        mailbox[end-1] = (byte) piece;
        mailbox[start-1] = 0;
        currentZobrist ^= zobrist[start-1][piece-1];
        currentZobrist ^= zobrist[end-1][piece-1];
        switch (piece) {
            case 1:
                if (position[1] != 0) {
                    position[1] = 0;
                    currentZobrist ^= zobristWCS;
                }
                if (position[2] != 0) {
                    position[2] = 0;
                    currentZobrist ^= zobristWCL;
                }
                if (start == 5 && end == 3) {
                    //white castle long
                    pieceBoard[4] |= (1L << 3);
                    pieceBoard[4] ^= 1L;
                    mailbox[3] = 5;
                    mailbox[0] = 0;
                    currentZobrist ^= zobrist[3][4];
                    currentZobrist ^= zobrist[0][4];
                }
                if (start == 5 && end == 7) {
                    //white castle short
                    pieceBoard[4] |= (1L << 5);
                    pieceBoard[4] ^= (1L << 7);
                    mailbox[5] = 5;
                    mailbox[7] = 0;
                    currentZobrist ^= zobrist[5][4];
                    currentZobrist ^= zobrist[7][4];
                }
                break;
            case 2:
                if (position[3] != 0) {
                    position[3] = 0;
                    currentZobrist ^= zobristBCS;
                }
                if (position[4] != 0) {
                    position[4] = 0;
                    currentZobrist ^= zobristBCL;
                }
                if (start == 61 && end == 59) {
                    //black castle long
                    pieceBoard[5] |= (1L << 59);
                    pieceBoard[5] ^= (1L << 56);
                    mailbox[59] = 6;
                    mailbox[56] = 0;
                    currentZobrist ^= zobrist[59][5];
                    currentZobrist ^= zobrist[56][5];
                }
                if (start == 61 && end == 63) {
                    //black castle short
                    pieceBoard[5] |= (1L << 61);
                    pieceBoard[5] ^= (1L << 63);
                    mailbox[61] = 6;
                    mailbox[63] = 0;
                    currentZobrist ^= zobrist[61][5];
                    currentZobrist ^= zobrist[63][5];
                }
                break;
            case 5:
                if (start == 1 && position[2] != 0) {
                    //a1
                    position[2] = 0;
                    currentZobrist ^= zobristWCL;
                } else if (start == 8 && position[1] != 0) {
                    //h1
                    position[1] = 0;
                    currentZobrist ^= zobristWCS;
                }
                break;
            case 6:
                if (start == 57 && position[4] != 0) {
                    //a8
                    position[4] = 0;
                    currentZobrist ^= zobristBCL;
                } else if (start == 64 && position[3] != 0) {
                    //h8
                    position[3] = 0;
                    currentZobrist ^= zobristBCS;
                }
                break;
            case 11:
                //white pawn
                //worry about en passant and promotion, assume all promotions go to queens
                if (end == position[5]) {
                    //en passant!
                    int squareid = translateSquare[end-1][6] - 1;
                    pieceBoard[11] ^= (1L << squareid);
                    mailbox[squareid] = 0;
                    currentZobrist ^= zobrist[squareid][11];
                }
                if (position[5] != 0) {
                    currentZobrist ^= zobrist[position[5]-1][12];
                    position[5] = 0;
                }
                if (start > 8 && start <= 16 && end > 24 && end <= 32) {
                    //pawn move 2 squares, check for en passant
                    if (piecePresent(12, translateSquare[end-1][0]) || piecePresent(12, translateSquare[end-1][4])) {
                        position[5] = translateSquare[start-1][2];
                        currentZobrist ^= zobrist[position[5]-1][12];
                    }
                }
                if (start > 48 && start <= 56) {
                    //promotion
                    pieceBoard[10] ^= (1L << (end - 1));
                    pieceBoard[2] |= (1L << (end - 1));
                    mailbox[end-1] = 3;
                    currentZobrist ^= zobrist[end-1][10];
                    currentZobrist ^= zobrist[end-1][2];
                }
                position[6] = 0;
                break;
            case 12:
                //black pawn
                if (end == position[5]) {
                    //en passant!
                    int squareid = translateSquare[end-1][2] - 1;
                    pieceBoard[10] ^= (1L << squareid);
                    mailbox[squareid] = 0;
                    currentZobrist ^= zobrist[squareid][10];
                }
                if (position[5] != 0) {
                    currentZobrist ^= zobrist[position[5]-1][12];
                    position[5] = 0;
                }
                if (start > 48 && start <= 56 && end > 32 && end <= 40) {
                    //pawn move 2 squares, check for en passant
                    if (piecePresent(11, translateSquare[end-1][0]) || piecePresent(11, translateSquare[end-1][4])) {
                        position[5] = translateSquare[start-1][6];
                        currentZobrist ^= zobrist[position[5]-1][12];
                    }
                }
                if (start > 8 && start <= 16) {
                    //promotion
                    pieceBoard[11] ^= (1L << (end - 1));
                    pieceBoard[3] |= (1L << (end - 1));
                    mailbox[end-1] = 4;
                    currentZobrist ^= zobrist[end-1][11];
                    currentZobrist ^= zobrist[end-1][3];
                }
                position[6] = 0;
                break;
            default:
                break;
        }
        position[0] = 1 - position[0];
        currentZobrist ^= whiteToMove;
        currentZobrist ^= blackToMove;
        whitePieceSquares = occupiedSquares(true);
        blackPieceSquares = occupiedSquares(false);
        friendlyPieceSquares = occupiedSquares(position[0] == 1);
        enemyPieceSquares = occupiedSquares(position[0] == 0);
        pieceSquares = whitePieceSquares | blackPieceSquares;
        long worthUpdatingHorizontal = 0L;
        long worthUpdatingDiagonal = 0L;
        if (pawnStructureChanged) {
            long criticalSquares = 0L;
            int startX = getX[start-1];
            int endX = getX[end-1];
            if (piece == 11) {
                if (startX != 1) criticalSquares |= 1L << (start + 6);
                if (startX != 8) criticalSquares |= 1L << (start + 8);
            }
            if (piece == 11 || captured == 11) {
                if (endX != 1) criticalSquares |= 1L << (end + 6);
                if (endX != 8) criticalSquares |= 1L << (end + 8);
            }
            if (piece == 12) {
                if (startX != 1) criticalSquares |= 1L << (start - 10);
                if (startX != 8) criticalSquares |= 1L << (start - 8);
            }
            if (piece == 12 || captured == 12) {
                if (endX != 1) criticalSquares |= 1L << (end - 10);
                if (endX != 8) criticalSquares |= 1L << (end - 8);
            }
            if (end == epSquare) {
                if (piece == 11) {
                    //knight's distance from the end square, so -15 and -17 for white, +15 and +17 for black
                    if (endX != 1) criticalSquares |= 1L << (end - 18);
                    if (endX != 8) criticalSquares |= 1L << (end - 16);
                    worthUpdatingHorizontal |= getBitboard(end - 9, pieceSquares, 5);
                    worthUpdatingDiagonal |= getBitboard(end - 9, pieceSquares, 7);
                }
                if (piece == 12) {
                    if (endX != 1) criticalSquares |= 1L << (end + 14);
                    if (endX != 8) criticalSquares |= 1L << (end + 16);
                    worthUpdatingHorizontal |= getBitboard(end + 7, pieceSquares, 5);
                    worthUpdatingDiagonal |= getBitboard(end + 7, pieceSquares, 7);
                }
            }
            updateEvaluation(criticalSquares & (pieceBoard[6] | pieceBoard[7] | pieceBoard[8] | pieceBoard[9]));
            while (criticalSquares != 0) {
                int criticalSquare = Long.numberOfTrailingZeros(criticalSquares);
                worthUpdatingHorizontal |= getBitboard(criticalSquare, pieceSquares, 5);
                worthUpdatingDiagonal |= getBitboard(criticalSquare, pieceSquares, 7);
                criticalSquares &= (criticalSquares - 1);
            }
        }
        update(start);
        update(end);
        if (start == 5 && end == 3) {
            update(1);
            update(4);
            worthUpdatingHorizontal |= getBitboard(0, pieceSquares, 5);
            worthUpdatingHorizontal |= getBitboard(3, pieceSquares, 5);
            worthUpdatingDiagonal |= getBitboard(0, pieceSquares, 7);
            worthUpdatingDiagonal |= getBitboard(3, pieceSquares, 7);
        }
        if (start == 5 && end == 7) {
            update(6);
            update(8);
            worthUpdatingHorizontal |= getBitboard(5, pieceSquares, 5);
            worthUpdatingHorizontal |= getBitboard(7, pieceSquares, 5);
            worthUpdatingDiagonal |= getBitboard(5, pieceSquares, 7);
            worthUpdatingDiagonal |= getBitboard(7, pieceSquares, 7);
        }
        if (start == 61 && end == 59) {
            //black castle long
            update(57);
            update(60);
            worthUpdatingHorizontal |= getBitboard(56, pieceSquares, 5);
            worthUpdatingHorizontal |= getBitboard(59, pieceSquares, 5);
            worthUpdatingDiagonal |= getBitboard(56, pieceSquares, 7);
            worthUpdatingDiagonal |= getBitboard(59, pieceSquares, 7);
        }
        if (start == 61 && end == 63) {
            //black castle short
            update(62);
            update(64);
            worthUpdatingHorizontal |= getBitboard(61, pieceSquares, 5);
            worthUpdatingHorizontal |= getBitboard(63, pieceSquares, 5);
            worthUpdatingDiagonal |= getBitboard(61, pieceSquares, 7);
            worthUpdatingDiagonal |= getBitboard(63, pieceSquares, 7);
        }
        worthUpdatingHorizontal |= getBitboard(start - 1, pieceSquares, 5);
        worthUpdatingHorizontal |= getBitboard(end - 1, pieceSquares, 5);
        worthUpdatingDiagonal |= getBitboard(start - 1, pieceSquares, 7);
        worthUpdatingDiagonal |= getBitboard(end - 1, pieceSquares, 7);
        updateEvaluation(worthUpdatingHorizontal & (pieceBoard[2] | pieceBoard[3] | pieceBoard[4] | pieceBoard[5]));
        updateEvaluation(worthUpdatingDiagonal & (pieceBoard[2] | pieceBoard[3] | pieceBoard[6] | pieceBoard[7]));
        if (tacticalMove) {
            updateEndgamePercent();
        }
        if (pawnStructureChanged) {
            updatePassedPawns();
            updatePawnAttackMap();
            updatePawnStructure();
        }
    }
    static void undoMove(int move, int movedPiece, int captured, boolean wcsBefore, boolean wclBefore,
    boolean bcsBefore, boolean bclBefore, int enPassantSquareBefore, int halfmoveBefore, long zobristBefore,
    float endgamePercentBefore, float passedPawnsScoreBefore, long whitePawnAttacksBefore, long blackPawnAttacksBefore, int pawnStructureBefore) {
        undoDeep--;
        System.arraycopy(undoStack[undoDeep][0], 0, pieceActivity, 0, 64);
        System.arraycopy(undoStack[undoDeep][1], 0, material, 0, 64);
        System.arraycopy(undoStack[undoDeep][2], 0, centralControl, 0, 64);
        System.arraycopy(undoStack[undoDeep][4], 0, space, 0, 64);
        System.arraycopy(undoStack[undoDeep][5], 0, rooksSeventh, 0, 64);
        System.arraycopy(undoStack[undoDeep][6], 0, outposts, 0, 64);
        currentActivePieces = undoStackActivePieces[undoDeep];
        int start = extractStart(move);
        int end = extractEnd(move);
        int pieceAfter = mailbox[end-1];
        boolean enPassantCapture = end == enPassantSquareBefore && (movedPiece == 11 || movedPiece == 12);
        boolean promotion = (movedPiece == 11 && end >= 57) || (movedPiece == 12 && end <= 8);
        boolean tacticalMove = captured != 0 || enPassantCapture || promotion;
        boolean pawnStructureChanged = movedPiece == 11 || movedPiece == 12 || captured == 11 || captured == 12;
        long changedSquares = (1L << (start - 1)) | (1L << (end - 1));
        if (enPassantCapture) changedSquares |= 1L << ((movedPiece == 11) ? end - 9 : end + 7);
        if (movedPiece == 1 && start == 5) {
            if (end == 3) changedSquares |= 1L | (1L << 3);
            if (end == 7) changedSquares |= (1L << 7) | (1L << 5);
        }
        if (movedPiece == 2 && start == 61) {
            if (end == 59) changedSquares |= (1L << 56) | (1L << 59);
            if (end == 63) changedSquares |= (1L << 63) | (1L << 61);
        }
        position[0] = 1 - position[0];
        position[5] = enPassantSquareBefore;
        position[6] = halfmoveBefore;
        if (enPassantCapture) {
            if (movedPiece == 11) {
                pieceBoard[11] |= (1L << (end - 9));
                mailbox[end-9] = 12;
            } else {
                pieceBoard[10] |= (1L << (end + 7));
                mailbox[end+7] = 11;
            }
        }
        pieceBoard[pieceAfter-1] ^= (1L << (end - 1));
        pieceBoard[movedPiece-1] |= (1L << (start - 1));
        mailbox[end-1] = 0;
        mailbox[start-1] = (byte) movedPiece;
        if (position[1] == 0 && wcsBefore) {
            position[1] = 1;
        }
        if (position[2] == 0 && wclBefore) {
            position[2] = 1;
        }
        if (position[3] == 0 && bcsBefore) {
            position[3] = 1;
        }
        if (position[4] == 0 && bclBefore) {
            position[4] = 1;
        }
        if (captured != 0) {
            pieceBoard[captured-1] |= (1L << (end - 1));
            mailbox[end-1] = (byte) captured;
        }
        if (movedPiece == 1 && start == 5) {
            if (end == 7) {
                pieceBoard[4] |= 128L;
                pieceBoard[4] ^= 32L;
                mailbox[5] = 0;
                mailbox[7] = 5;
            }
            if (end == 3) {
                pieceBoard[4] |= 1L;
                pieceBoard[4] ^= 8L;
                mailbox[3] = 0;
                mailbox[0] = 5;
            }
        }
        if (movedPiece == 2 && start == 61) {
            if (end == 63) {
                pieceBoard[5] |= (1L << 63);
                pieceBoard[5] ^= (1L << 61);
                mailbox[61] = 0;
                mailbox[63] = 6;
            }
            if (end == 59) {
                pieceBoard[5] |= (1L << 56);
                pieceBoard[5] ^= (1L << 59);
                mailbox[59] = 0;
                mailbox[56] = 6;
            }
        }
        whitePieceSquares = occupiedSquares(true);
        blackPieceSquares = occupiedSquares(false);
        friendlyPieceSquares = occupiedSquares(position[0] == 1);
        enemyPieceSquares = occupiedSquares(position[0] == 0);
        pieceSquares = whitePieceSquares | blackPieceSquares;
        currentZobrist = zobristBefore;
        currentEndgamePercent = endgamePercentBefore;
        passedPawnsCurrentScore = passedPawnsScoreBefore;
        controlledByWhitePawns = whitePawnAttacksBefore;
        controlledByBlackPawns = blackPawnAttacksBefore;
        currentPawnStructureScore = pawnStructureBefore;
    }
    static long legalMoves(int square, long checkingPieces) {
        int piece = mailbox[square-1];
        int checkStatus = Long.bitCount(checkingPieces);
        if (checkStatus > 1) {
            if (piece != 1 && piece != 2) return 0L;
            return getBitboard(square-1, pieceSquares, piece) & (~opposingAttackMap);
        }
        long basic;
        if (piece == 1 || piece == 2) {
            pieceSquares ^= (1L << (square - 1));
            pieceSquares |= (1L << (square - 1));
            basic = legalMovesBasic(square, checkStatus == 0);
            return basic & (~opposingAttackMap);
        }
        int origin = Long.numberOfTrailingZeros(checkingPieces);
        basic = legalMovesBasic(square, checkStatus == 0);
        long out = basic & absolutePinRestrictions[square-1];
        if (checkStatus == 1) out &= buildCheckRay(origin + 1, mailbox[origin]);
        if (position[5] != 0 && (basic & (1L << (position[5]-1))) != 0) {
            //dealing with the "en passant bug"
            //for example rnb1kbnr/ppp1pppp/8/2KpPq2/8/8/PPPP1PPP/RNBQ1BNR w kq - 0 1
            if (piece == 11) {
                pieceBoard[10] ^= 1L << (square-1);
                pieceBoard[10] |= 1L << (position[5]-1);
                pieceBoard[11] ^= 1L << (position[5]-9);
                pieceSquares ^= 1L << (square-1);
                pieceSquares |= 1L << (position[5]-1);
                pieceSquares ^= 1L << (position[5]-9);
                mailbox[square-1] = 0;
                mailbox[position[5]-1] = 11;
                mailbox[position[5]-9] = 0;
                if (inCheck()) out &= (~(1L << (position[5]-1)));
                else out |= 1L << (position[5]-1);
                pieceBoard[10] |= 1L << (square-1);
                pieceBoard[10] ^= 1L << (position[5]-1);
                pieceBoard[11] |= 1L << (position[5]-9);
                pieceSquares |= 1L << (square-1);
                pieceSquares ^= 1L << (position[5]-1);
                pieceSquares |= 1L << (position[5]-9);
                mailbox[square-1] = 11;
                mailbox[position[5]-1] = 0;
                mailbox[position[5]-9] = 12;
            }
            if (piece == 12) {
                pieceBoard[11] ^= 1L << (square-1);
                pieceBoard[11] |= 1L << (position[5]-1);
                pieceBoard[10] ^= 1L << (position[5]+7);
                pieceSquares ^= 1L << (square-1);
                pieceSquares |= 1L << (position[5]-1);
                pieceSquares ^= 1L << (position[5]+7);
                mailbox[square-1] = 0;
                mailbox[position[5]-1] = 12;
                mailbox[position[5]+7] = 0;
                if (inCheck()) out &= (~(1L << (position[5]-1)));
                else out |= 1L << (position[5]-1);
                pieceBoard[11] |= 1L << (square-1);
                pieceBoard[11] ^= 1L << (position[5]-1);
                pieceBoard[10] |= 1L << (position[5]+7);
                pieceSquares |= 1L << (square-1);
                pieceSquares ^= 1L << (position[5]-1);
                pieceSquares |= 1L << (position[5]+7);                
                mailbox[square-1] = 12;
                mailbox[position[5]-1] = 0;
                mailbox[position[5]+7] = 11;
            }
        }
        return out;
    }
    static boolean inCheck() {
        int kingSquare = Long.numberOfTrailingZeros(pieceBoard[1 - position[0]]);
        if (position[0] == 1) {
            if ((getBitboard(kingSquare, pieceSquares, 6) & (pieceBoard[5] | pieceBoard[3])) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 8) & (pieceBoard[7] | pieceBoard[3])) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 10) & pieceBoard[9]) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 11) & pieceBoard[11]) != 0) return true;
        } else {
            if ((getBitboard(kingSquare, pieceSquares, 5) & (pieceBoard[4] | pieceBoard[2])) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 7) & (pieceBoard[6] | pieceBoard[2])) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 9) & pieceBoard[8]) != 0) return true;
            if ((getBitboard(kingSquare, pieceSquares, 12) & pieceBoard[10]) != 0) return true;
        }
        return false;
    }
    static long checkPieces() {
        //returns checking pieces
        long output = 0L;
        long opposingPieces = enemyPieceSquares;
        long kingBit = pieceBoard[1 - position[0]];
        while (opposingPieces != 0) {
            int squareid = Long.numberOfTrailingZeros(opposingPieces);
            if ((getBitboard(squareid, pieceSquares, mailbox[squareid]) & kingBit) != 0) output |= Long.lowestOneBit(opposingPieces);
            opposingPieces &= (opposingPieces - 1);
        }
        return output;
    }
    static int calculateScore(int move, int depth) {
        int start = extractStart(move);
        int end = extractEnd(move);
        int piece = mailbox[start-1];
        boolean pieceColor = color(piece);
        int modifier = (pieceColor) ? 1 : -1;
        int pieceModifier = 10; //helps prioritize certain pieces over others
        switch (piece) {
            case 1: case 2: pieceModifier = 7; break;
            case 3: case 4: pieceModifier = 8; break;
            case 7: case 8: case 9: case 10: pieceModifier = 12; break;
            case 11: case 12: pieceModifier = 9; break;
        }
        int captured = mailbox[end-1];
        boolean capture = captured != 0 || ((piece == 11 || piece == 12) && end == position[5]);
        boolean promotion = (piece == 11 && end >= 57) || (piece == 12 && end <= 8);
        //capture/promotion
        if (capture || promotion) {
            int difference = 0;
            if (capture) {
                //most valuable victim, least valuable attacker
                int victimWorth = (captured == 0) ? 10 : Math.abs(materialWorth[captured]);
                difference += (piece == 1 || piece == 2) ? 0 : 100 + victimWorth - Math.abs(materialWorth[piece]);
            }
            if (promotion) {
                difference += 180;
            }
            //max of difference is 360, for "pawn takes queen promotes to queen"
            return Integer.MAX_VALUE - 361 + difference;
        }
        int neededIndex = ((start - 1) << 6) | (end - 1);
        //killer moves heuristic
        if (killerMoves[depth][neededIndex]) return Integer.MAX_VALUE - 362;
        //history heuristic
        int timesAppeared = history[neededIndex];
        if (timesAppeared != 0) return (Integer.MAX_VALUE - 373) + timesAppeared;
        //quiet moves not principal or in killer moves or in history,
        //counting up from 0 as opposed to counting down from 2147483647
        int cumulative = 0;
        //reward center-seeking moves
        float startProximity = distanceToCenter[start-1];
        float endProximity = distanceToCenter[end-1];
        int centerGain = Math.round(startProximity - endProximity);
        if (piece != 1 && piece != 2) cumulative += centerGain;
        //reward forward moves
        cumulative += (pieceColor) ? getY[end-1] - getY[start-1] : getY[start-1] - getY[end-1];
        if (piece == 11 || piece == 12) {
            //reward pawn moves close to promotion
            boolean farAdvanced = (pieceColor) ? getY[end-1] >= 6 : getY[end-1] <= 3;
            if (farAdvanced) cumulative += 20;
        }
        if (piece == 5 || piece == 6) {
            if (getY[end-1] == ((pieceColor) ? 7 : 2)) cumulative += 25;
            if (getY[end-1] == ((pieceColor) ? 8 : 1) || getY[end-1] == ((pieceColor) ? 6 : 3)) cumulative += 10;
        }
        return cumulative * pieceModifier;
    }
    static int generateTacticalMoves() {
        long squares = friendlyPieceSquares;
        long friendlyPieces = squares & (~(pieceBoard[0] | pieceBoard[1]));
        long enemyPieces = enemyPieceSquares;
        long check = checkPieces();
        Arrays.fill(absolutePinRestrictions, -1L);
        if (check == 0) {
            long enemyPiecesCopy = enemyPieces;
            while (enemyPiecesCopy != 0) {
                int pieceSquare = Long.numberOfTrailingZeros(enemyPiecesCopy);
                int pieceid = mailbox[pieceSquare];
                long fullVisionPotential = getBitboard(pieceSquare, enemyPieces, pieceid);
                if (mailbox[pieceSquare] >= 3 && mailbox[pieceSquare] <= 8) {
                    long intercepting = fullVisionPotential & friendlyPieces;
                    if (Long.bitCount(intercepting) == 1) {
                        long pinRay = getBitboard(pieceSquare, pieceSquares ^ intercepting, pieceid);
                        if ((pinRay & pieceBoard[1 - position[0]]) != 0) {
                            absolutePinRestrictions[Long.numberOfTrailingZeros(intercepting)] = (pinRay
                            | (1L << pieceSquare)) & (~(pieceBoard[0] | pieceBoard[1]));
                        }
                    }
                }
                enemyPiecesCopy &= (enemyPiecesCopy - 1);
            }
        }
        int quantity = 0;
        opposingAttackMap = getCompositeBitboard(enemyPieceSquares, pieceSquares);
        while (squares != 0) {
            int square = Long.numberOfTrailingZeros(squares);
            long allMoves = legalMoves(square+1, check);
            while (allMoves != 0) {
                int candidate = compress(square+1, Long.numberOfTrailingZeros(allMoves)+1);
                if (isTacticalMove(candidate)) tacticalMoves[quantity++] = candidate;
                allMoves &= (allMoves - 1);
            }
            squares &= (squares - 1);
        }
        return quantity;
    }
    static int generateMoves() {
        long squares = friendlyPieceSquares;
        long friendlyPieces = squares & (~(pieceBoard[0] | pieceBoard[1]));
        long enemyPieces = enemyPieceSquares;
        long check = checkPieces();
        Arrays.fill(absolutePinRestrictions, -1L);
        if (check == 0) {
            long enemyPiecesCopy = enemyPieces;
            while (enemyPiecesCopy != 0) {
                int pieceSquare = Long.numberOfTrailingZeros(enemyPiecesCopy);
                int pieceid = mailbox[pieceSquare];
                long fullVisionPotential = getBitboard(pieceSquare, enemyPieces, pieceid);
                if (mailbox[pieceSquare] >= 3 && mailbox[pieceSquare] <= 8) {
                    long intercepting = fullVisionPotential & friendlyPieces;
                    if (Long.bitCount(intercepting) == 1) {
                        long pinRay = getBitboard(pieceSquare, pieceSquares ^ intercepting, pieceid);
                        if ((pinRay & pieceBoard[1 - position[0]]) != 0) {
                            absolutePinRestrictions[Long.numberOfTrailingZeros(intercepting)] = (pinRay
                            | (1L << pieceSquare)) & (~(pieceBoard[0] | pieceBoard[1]));
                        }
                    }
                }
                enemyPiecesCopy &= (enemyPiecesCopy - 1);
            }
        }
        int quantity = 0;
        opposingAttackMap = getCompositeBitboard(enemyPieceSquares, pieceSquares);
        while (squares != 0) {
            int square = Long.numberOfTrailingZeros(squares);
            long allMoves = legalMoves(square+1, check);
            while (allMoves != 0) {
                legalMoveList[quantity++] = compress(square+1, Long.numberOfTrailingZeros(allMoves)+1);
                allMoves &= (allMoves - 1);
            }
            squares &= (squares - 1);
        }
        return quantity;
    }
    static void sortMoves(int quantity, int depth) {
        int t = getTranspositionIndex();
        int hashedMove = (t == -1) ? 0 : extractTranspositionData(dataStorage[t], 1);
        for (int j = 0; j < quantity; j++) {
            if (t >= 0 && hashedMove == legalMoveList[j]) {
                movesWithScores[j] = (((long) (Integer.MIN_VALUE)) << 32) | (hashedMove & 0xffffffffL);
                continue;
            }
            int score = calculateScore(legalMoveList[j], depth);
            movesWithScores[j] = (((long) (~score)) << 32) | (legalMoveList[j] & 0xffffffffL);
        }
        Arrays.sort(movesWithScores, 0, quantity);
        for (int j = 0; j < quantity; j++) legalMoveList[j] = (int) movesWithScores[j];
    }
    static void sortTacticalMoves(int quantity) {
        for (int i = 0; i < quantity; i++) {
            int move = tacticalMoves[i];
            int start = extractStart(move);
            int end = extractEnd(move);
            int piece = mailbox[start-1];
            int captured = mailbox[end-1];
            int materialGain = (captured == 0) ? 0 : Math.abs(materialWorth[captured]);
            materialGain -= (piece == 1 || piece == 2) ? 180 : Math.abs(materialWorth[piece]);
            if ((piece == 11 && end >= 57) || (piece == 12 && end <= 8)) materialGain += 80;
            materialGain += 180;
            tacticalMovesWithScores[i] = (((long) (~materialGain)) << 32) | (move & 0xffffffffL);
        }
        Arrays.sort(tacticalMovesWithScores, 0, quantity);
        for (int i = 0; i < quantity; i++) tacticalMoves[i] = (int) tacticalMovesWithScores[i];
    }
    static boolean isTacticalMove(int move) {
        int start = extractStart(move);
        int end = extractEnd(move);
        int piece = mailbox[start-1];
        return !isEmpty(end) || ((piece == 11 || piece == 12) && end == position[5])
        || (piece == 11 && end >= 57) || (piece == 12 && end <= 8);
    }
    static boolean sufficientMaterial() {
        int whiteKnights = Long.bitCount(pieceBoard[8]), blackKnights = Long.bitCount(pieceBoard[9]),
        whitePieces = Long.bitCount(whitePieceSquares ^ pieceBoard[0]), blackPieces = Long.bitCount(blackPieceSquares ^ pieceBoard[1]);
        if ((pieceBoard[2] | pieceBoard[3] | pieceBoard[4] | pieceBoard[5] | pieceBoard[10] | pieceBoard[11]) != 0) return true;
        if (whitePieces == 2 && whiteKnights < 2) return true;
        if (blackPieces == 2 && blackKnights < 2) return true;
        return false;
    }
    static boolean pawnEndgame() {
        //if true, zugzwang may happen at some point -> cancel the null move prune
        return (pieceBoard[2] | pieceBoard[3] | pieceBoard[4] | pieceBoard[5]
        | pieceBoard[6] | pieceBoard[7] | pieceBoard[8] | pieceBoard[9]) == 0;
    }
    static void updateEndgamePercent() {
        int endgameScore = 0;
        endgameScore += Long.bitCount(pieceBoard[2] | pieceBoard[3]) * 400; //queens
        endgameScore += Long.bitCount(pieceBoard[4] | pieceBoard[5]) * 200; //rooks
        endgameScore += Long.bitCount(pieceBoard[6] | pieceBoard[7] | pieceBoard[8] | pieceBoard[9]) * 50; //bishops and knights
        currentEndgamePercent = 1.0f - Math.min(1000.0f, endgameScore) / 1000.0f;
    }
    static PasserType pawnPassed(int square, boolean original) {
        if (color(mailbox[square-1])) {
            long blockers = pieceBoard[11] & whitePassedPawnChecks[square-1];
            if (blockers == 0) return PasserType.PASSED;
            long helpers = 0L;
            if (getX[square-1] != 1) helpers |= pieceBoard[10] & fileref[getX[square-1]-2];
            if (getX[square-1] != 8) helpers |= pieceBoard[10] & fileref[getX[square-1]];
            boolean blockedDirectly = false;
            if (Long.bitCount(helpers) > Long.bitCount(blockers)) {
                while (blockers != 0) {
                    int blockerSquare = Long.numberOfTrailingZeros(blockers) + 1;
                    if (getX[blockerSquare-1] == getX[square-1]) break;
                    blockers &= (blockers - 1);
                }
                return PasserType.CANDIDATE;
            }
            if (original) {
                if (getX[square-1] != 1) {
                    long left = pieceBoard[10] & fileref[getX[square-1]-2];
                    while (left != 0) {
                        int neighbor = Long.numberOfTrailingZeros(left) + 1;
                        PasserType neighborType = pawnPassed(neighbor, false);
                        if (neighborType == PasserType.PASSED || neighborType == PasserType.CANDIDATE) return PasserType.HELPER;
                        left &= (left - 1);
                    }
                }
                if (getX[square-1] != 8) {
                    long right = pieceBoard[10] & fileref[getX[square-1]];
                    while (right != 0) {
                        int neighbor = Long.numberOfTrailingZeros(right) + 1;
                        PasserType neighborType = pawnPassed(neighbor, false);
                        if (neighborType == PasserType.PASSED || neighborType == PasserType.CANDIDATE) return PasserType.HELPER;
                        right &= (right - 1);
                    }
                }
            }
        } else {
            long blockers = pieceBoard[10] & blackPassedPawnChecks[square-1];
            if (blockers == 0) return PasserType.PASSED;
            long helpers = 0L;
            if (getX[square-1] != 1) helpers |= pieceBoard[11] & fileref[getX[square-1]-2];
            if (getX[square-1] != 8) helpers |= pieceBoard[11] & fileref[getX[square-1]];
            boolean blockedDirectly = false;
            if (Long.bitCount(helpers) > Long.bitCount(blockers)) {
                while (blockers != 0) {
                    int blockerSquare = Long.numberOfTrailingZeros(blockers) + 1;
                    if (getX[blockerSquare-1] == getX[square-1]) {
                        blockedDirectly = true;
                        break;
                    }
                    blockers &= (blockers - 1);
                }
                return PasserType.CANDIDATE;
            }
            if (original) {
                if (getX[square-1] != 1) {
                    long left = pieceBoard[11] & fileref[getX[square-1]-2];
                    while (left != 0) {
                        int neighbor = Long.numberOfTrailingZeros(left) + 1;
                        PasserType neighborType = pawnPassed(neighbor, false);
                        if (neighborType == PasserType.PASSED || neighborType == PasserType.CANDIDATE) return PasserType.HELPER;
                        left &= (left - 1);
                    }
                }
                if (getX[square-1] != 8) {
                    long right = pieceBoard[11] & fileref[getX[square-1]];
                    while (right != 0) {
                        int neighbor = Long.numberOfTrailingZeros(right) + 1;
                        PasserType neighborType = pawnPassed(neighbor, false);
                        if (neighborType == PasserType.PASSED || neighborType == PasserType.CANDIDATE) return PasserType.HELPER;
                        right &= (right - 1);
                    }
                }
            }
        }
        return PasserType.BLOCKED;
    }
    static void updatePassedPawns() {
        passedPawnsCurrentScore = 0.0f;
        long whitePawns = pieceBoard[10], blackPawns = pieceBoard[11];
        while (whitePawns != 0) {
            int square = Long.numberOfTrailingZeros(whitePawns) + 1;
            PasserType type = pawnPassed(square, true);
            if (type == PasserType.PASSED) passedPawnsCurrentScore += 0.5f * getY[square-1] * getY[square-1] * currentEndgamePercent;
            if (type == PasserType.CANDIDATE) passedPawnsCurrentScore += 0.3f * getY[square-1] * getY[square-1] * currentEndgamePercent;
            if (type == PasserType.HELPER) passedPawnsCurrentScore += 0.2f * getY[square-1] * getY[square-1] * currentEndgamePercent;
            whitePawns &= (whitePawns - 1);
        }
        while (blackPawns != 0) {
            int square = Long.numberOfTrailingZeros(blackPawns) + 1;
            PasserType type = pawnPassed(square, true);
            if (type == PasserType.PASSED) passedPawnsCurrentScore -= 0.5f * (9 - getY[square-1]) * (9 - getY[square-1]) * currentEndgamePercent;
            if (type == PasserType.CANDIDATE) passedPawnsCurrentScore -= 0.3f * (9 - getY[square-1]) * (9 - getY[square-1]) * currentEndgamePercent;
            if (type == PasserType.HELPER) passedPawnsCurrentScore -= 0.2f * (9 - getY[square-1]) * (9 - getY[square-1]) * currentEndgamePercent;
            blackPawns &= (blackPawns - 1);
        }
    }
    static void updatePawnStructure() {
        currentPawnStructureScore = 0;
        for (int i = 0; i < 8; i++) {
            int whitePawnStack = Long.bitCount(pieceBoard[10] & fileref[i]);
            int blackPawnStack = Long.bitCount(pieceBoard[11] & fileref[i]);
            if (whitePawnStack == 2) currentPawnStructureScore -= 3;
            else if (whitePawnStack >= 3) currentPawnStructureScore -= 7;
            if (blackPawnStack == 2) currentPawnStructureScore += 3;
            else if (blackPawnStack >= 3) currentPawnStructureScore += 7;
        }
        long whitePawnsToConsider = pieceBoard[10] & 0x3c3c3c3c0000L;
        long blackPawnsToConsider = pieceBoard[11] & 0x3c3c3c3c0000L;
        while (whitePawnsToConsider != 0) {
            int square = Long.numberOfTrailingZeros(whitePawnsToConsider) + 1;
            int file = getX[square-1];
            //will NEVER throw array index out of bounds exception because only central files are considered
            if ((pieceBoard[10] & fileref[file]) == 0 && (pieceBoard[10] & fileref[file-2]) == 0) {
                if ((pieceBoard[9] & (1L << (square + 7))) == 0) currentPawnStructureScore -= 5;
                else currentPawnStructureScore -= 2;
            }
            whitePawnsToConsider &= (whitePawnsToConsider - 1);
        }
        while (blackPawnsToConsider != 0) {
            int square = Long.numberOfTrailingZeros(blackPawnsToConsider) + 1;
            int file = getX[square-1];
            if ((pieceBoard[11] & fileref[file]) == 0 && (pieceBoard[11] & fileref[file-2]) == 0) {
                if ((pieceBoard[8] & (1L << (square - 9))) == 0) currentPawnStructureScore += 5;
                else currentPawnStructureScore += 2;
            }
            blackPawnsToConsider &= (blackPawnsToConsider - 1);
        }
        if ((pieceBoard[10] & (1L << 27)) != 0 && (pieceBoard[10] & (1L << 28)) != 0) currentPawnStructureScore += 6;
        if ((pieceBoard[11] & (1L << 35)) != 0 && (pieceBoard[11] & (1L << 36)) != 0) currentPawnStructureScore -= 6;
        
    }
    static void updatePawnAttackMap() {
        controlledByWhitePawns = getCompositeBitboard(pieceBoard[10], 0L);
        controlledByBlackPawns = getCompositeBitboard(pieceBoard[11], 0L);
    }
    static int simpleCheckmate() {
        /*
        0 = no, 1 = ladder - white, 2 = white with queen, 3 = white with rook,
        -1 = ladder - black, -2 = black with queen, -3 = black with rook
        */
        int whiteQueens = Long.bitCount(pieceBoard[2]), whiteRooks = Long.bitCount(pieceBoard[4]),
        blackQueens = Long.bitCount(pieceBoard[3]), blackRooks = Long.bitCount(pieceBoard[5]);
        int whiteHeavyPieces = whiteQueens + whiteRooks, blackHeavyPieces = blackQueens + blackRooks;
        if ((pieceBoard[6] | pieceBoard[7] | pieceBoard[8]
        | pieceBoard[9] | pieceBoard[10] | pieceBoard[11]) != 0) return 0;
        if (whiteHeavyPieces > 0 && blackHeavyPieces > 0) return 0;
        if (whiteHeavyPieces > 1) return 1;
        if (blackHeavyPieces > 1) return -1;
        if (whiteQueens == 1) return 2;
        if (whiteRooks == 1) return 3;
        if (blackQueens == 1) return -2;
        if (blackRooks == 1) return -3;
        return 0;
    }
    static int evalQ(int alpha, int beta, int depth) {
        int checkmateMode = simpleCheckmate();
        if (checkmateMode != 0) {
            return (checkmateMode > 0)
                ? (4000 - sizeOfKingBox(checkmateMode))
                : (-4000 + sizeOfKingBox(checkmateMode));
        } //the smaller the box, the better
        nodes++;
        boolean maximizing = position[0] == 1;
        boolean checked = inCheck();
        int best = checked ? (maximizing ? -8191 : 8192) : currentCount();
        if (!checked) {
            if (maximizing) {
                if (best >= beta) return best;
                alpha = Math.max(alpha, best);
            } else {
                if (best <= alpha) return best;
                beta = Math.min(beta, best);
            }
        }
        if (depth >= 5) return best;
        //if checked, consider all legal moves, if not, only consider tactical moves
        int quantity;
        if (checked) {
            quantity = generateMoves();
            sortMoves(quantity, 99);
            System.arraycopy(legalMoveList, 0, movesStorageQ[depth], 0, quantity);
            for (int i = 0; i < quantity; i++) {
                if (movesStorageQ[depth][i] == 0) break;
                int move = movesStorageQ[depth][i];
                int movedPiece = mailbox[extractStart(move) - 1];
                int captured = mailbox[extractEnd(move) - 1];
                boolean wcsBefore = position[1] == 1;
                boolean wclBefore = position[2] == 1;
                boolean bcsBefore = position[3] == 1;
                boolean bclBefore = position[4] == 1;
                int enPassantSquareBefore = position[5];
                int halfmoveBefore = position[6];
                long zobristBefore = currentZobrist;
                float endgamePercentBefore = currentEndgamePercent;
                float passedPawnsScoreBefore = passedPawnsCurrentScore;
                long whitePawnAttacksBefore = controlledByWhitePawns;
                long blackPawnAttacksBefore = controlledByBlackPawns;
                int pawnStructureBefore = currentPawnStructureScore;
                makeMove(move);
                int potential;
                potential = evalQ(alpha, beta, depth + 1);
                undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                if (maximizing) {
                    best = Math.max(best, potential);
                    alpha = Math.max(alpha, best);
                } else {
                    best = Math.min(best, potential);
                    beta = Math.min(beta, best);
                }
                if (alpha >= beta) break;
            }
        } else {
            quantity = generateTacticalMoves();
            sortTacticalMoves(quantity);
            System.arraycopy(tacticalMoves, 0, movesStorageQ[depth], 0, quantity);
            moveLoop:
            for (int i = 0; i < quantity; i++) {
                if (movesStorageQ[depth][i] == 0) break;
                int move = movesStorageQ[depth][i];
                int movedPiece = mailbox[extractStart(move) - 1];
                int captured = mailbox[extractEnd(move) - 1];
                //delta pruning, prune if current score + material worth + a margin is still unable to raise alpha
                if (Prunes.DELTA) {
                    if (extractEnd(move) == position[5] && (movedPiece == 11 || movedPiece == 12)) {
                        if (maximizing ? (best + 20 > alpha) : (best - 20 > beta)) continue;
                    } else {
                        if (captured != 0) {
                            //look at all less valuable enemy pieces to see if the square is controlled
                            for (int counter = movedPiece + ((movedPiece % 2 == 1) ? 1 : -1); counter <= 12; counter += 2) {
                                long reverseVision = getBitboard(extractEnd(move) - 1, pieceSquares, (
                                    (counter == 11)
                                    ? 12 : (counter == 12)
                                    ? 11 : counter
                                ));
                                if ((reverseVision & pieceBoard[counter - 1]) != 0) continue moveLoop;
                            }
                            if (maximizing
                            ? (best + Math.abs(materialWorth[captured]) + 10 < alpha)
                            : (best - Math.abs(materialWorth[captured]) - 10 > beta)) continue;
                        }
                    }
                }
                boolean wcsBefore = position[1] == 1;
                boolean wclBefore = position[2] == 1;
                boolean bcsBefore = position[3] == 1;
                boolean bclBefore = position[4] == 1;
                int enPassantSquareBefore = position[5];
                int halfmoveBefore = position[6];
                long zobristBefore = currentZobrist;
                float endgamePercentBefore = currentEndgamePercent;
                float passedPawnsScoreBefore = passedPawnsCurrentScore;
                long whitePawnAttacksBefore = controlledByWhitePawns;
                long blackPawnAttacksBefore = controlledByBlackPawns;
                int pawnStructureBefore = currentPawnStructureScore;
                makeMove(move);
                int potential;
                potential = evalQ(alpha, beta, depth + 1);
                undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                if (maximizing) {
                    best = Math.max(best, potential);
                    alpha = Math.max(alpha, best);
                } else {
                    best = Math.min(best, potential);
                    beta = Math.min(beta, best);
                }
                if (alpha >= beta) break;
            }
        }
        return best;
    }
    static NodeType nodeSequence(NodeType nodeType) {
        if (nodeType == NodeType.CUT) return NodeType.ALL;
        if (nodeType == NodeType.ALL) return NodeType.CUT;
        return NodeType.PV;
    }
    static long evalDepth(int depth, int alpha, int beta, long previousResult, NodeType nodeType) {
        if (Prunes.ASPIRATION && previousResult != baseLeftBit && depth == maxDepth) {
            //aspiration window loop
            int evalOnly = (int)(previousResult >> 32);
            int increment = 1;
            int counter = 3;
            while (increment < 5 && evalOnly - counter > alpha && evalOnly + counter < beta) {
                //exponentially increase window a max of 4 times
                int lower = evalOnly - counter;
                int higher = evalOnly + counter;
                long shallowSearch = evalDepth(depth, lower, higher, baseLeftBit, nodeType);
                if ((shallowSearch >> 32) < higher && (shallowSearch >> 32) > lower) return shallowSearch;
                counter *= (3 + (increment++));
            }
        }
        int alphaOriginal = alpha;
        int betaOriginal = beta;
        int bound = 0;
        int t = getTranspositionIndex();
        if (t != -1) {
            if (extractTranspositionData(dataStorage[t], 2) >= depth) {
                int eval = extractTranspositionData(dataStorage[t], 0);
                int move = extractTranspositionData(dataStorage[t], 1);
                int boundFound = extractTranspositionData(dataStorage[t], 3);
                if (boundFound == 0) return (((long)eval) << 32) | (move & rightBitsOnly);
                if (boundFound == -1) {
                    if (eval >= beta) return (((long)eval) << 32) | (move & rightBitsOnly);
                    alpha = Math.max(alpha, eval);
                }
                if (boundFound == 1) {
                    if (eval <= alpha) return (((long)eval) << 32) | (move & rightBitsOnly);
                    beta = Math.min(beta, eval);
                }
                if (alpha >= beta) {
                    if (!isTacticalMove(move)) storeQuietMove(move, depth);
                    return (((long)eval) << 32) | (move & rightBitsOnly);
                }
            }
        }
        nodes++;
        boolean maximizing = position[0] == 1;
        boolean alphaBetaReduced = maximizing ? beta < 8191 : alpha > -8192;
        boolean checked = inCheck();
        if (Prunes.NULL_MOVE && depth > 2 && alphaBetaReduced && !pawnEndgame()
        && !checked && depth < maxDepth && Long.bitCount(currentActivePieces) > 2 && nodeType != NodeType.PV) { //don't want to do this at the root node
            //null move pruning, pass the move and if the position is stil really good, return beta
            long evalPass;
            int enPassantSquare = position[5];
            position[0] = 1 - position[0]; //make a null move
            position[5] = 0;
            long temp = friendlyPieceSquares;
            friendlyPieceSquares = enemyPieceSquares;
            enemyPieceSquares = temp;
            currentZobrist ^= whiteToMove;
            currentZobrist ^= blackToMove;
            if (enPassantSquare != 0) currentZobrist ^= zobrist[enPassantSquare-1][12];
            int nullDepth = depth - 3;
            evalPass = maximizing
            ? evalDepth(nullDepth, beta - 1, beta, baseLeftBit, NodeType.CUT)
            : evalDepth(nullDepth, alpha, alpha + 1, baseLeftBit, NodeType.CUT);
            position[0] = 1 - position[0]; //restore original position
            position[5] = enPassantSquare;
            temp = friendlyPieceSquares;
            friendlyPieceSquares = enemyPieceSquares;
            enemyPieceSquares = temp;
            currentZobrist ^= whiteToMove;
            currentZobrist ^= blackToMove;
            if (enPassantSquare != 0) currentZobrist ^= zobrist[enPassantSquare-1][12];
            if (maximizing ? (evalPass >> 32) >= beta : (evalPass >> 32) <= alpha) {
                return ((long)(maximizing ? beta : alpha)) << 32;
            }
        }
        int staticEval = currentCount();
        if (Prunes.REVERSE_FUTILITY && (depth == 2 || depth == 3) && alphaBetaReduced && !checked && nodeType != NodeType.PV && depth < maxDepth) {
            //reverse futility pruning, return beta if static evaluation is so much higher than beta
            if (maximizing) {
                if (staticEval - 20 > beta) return ((long) beta) << 32;
            } else {
                if (staticEval + 20 < alpha) return ((long) alpha) << 32;
            }
        }
        if (depth == 0) return ((long)evalQ(alpha, beta, 0)) << 32;
        //razoring, drop to quiescence search if static evaluation is so much lower than alpha
        if (Prunes.RAZORING && depth == 1 && alphaBetaReduced && !checked && nodeType == NodeType.ALL && depth < maxDepth) {
            if (maximizing) {
                if (staticEval + 20 < alpha) return ((long)evalQ(alpha, beta, 0)) << 32;
            } else {
                if (staticEval - 20 > beta) return ((long)evalQ(alpha, beta, 0)) << 32;
            }
        }
        int quantity = generateMoves();
        if (quantity == 0) {
            if (checked) return (position[0] == 1) ? (-4000L << 32) : (4000L << 32);
            return 0;
        }
        sortMoves(quantity, depth);
        System.arraycopy(legalMoveList, 0, movesStorage[depth - 1], 0, quantity);
        int evaluation = maximizing ? -8192 : 8191;
        int bestMove = 0;
        boolean zeroWindow = beta - alpha == 1;
        int crushingMoves = 0;
        for (int i = 0; i < quantity; i++) {
            if (movesStorage[depth - 1][i] == 0) break;
            int move = movesStorage[depth - 1][i];
            int movedPiece = mailbox[extractStart(move) - 1];
            int captured = mailbox[extractEnd(move) - 1];
            boolean tacticalMove = isTacticalMove(move);
            boolean wcsBefore = position[1] == 1;
            boolean wclBefore = position[2] == 1;
            boolean bcsBefore = position[3] == 1;
            boolean bclBefore = position[4] == 1;
            int enPassantSquareBefore = position[5];
            int halfmoveBefore = position[6];
            long zobristBefore = currentZobrist;
            float endgamePercentBefore = currentEndgamePercent;
            float passedPawnsScoreBefore = passedPawnsCurrentScore;
            long whitePawnAttacksBefore = controlledByWhitePawns;
            long blackPawnAttacksBefore = controlledByBlackPawns;
            int pawnStructureBefore = currentPawnStructureScore;
            makeMove(move);
            boolean givesCheck = inCheck();
            staticEval = currentCount();
            //futility pruning, prune if static evaluation is so much lower than alpha
            if (Prunes.FUTILITY && depth == 1 && alphaBetaReduced && !checked && nodeType == NodeType.ALL && depth < maxDepth) {
                if (maximizing) {
                    if (staticEval + 20 < alpha) {
                        undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                        bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                        endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                        continue;
                    }
                } else {
                    if (staticEval - 20 > beta) {
                        undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                        bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                        endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                        continue;
                    }
                }
            }
            //extended futility pruning, prune if static evaluation is a ton less than alpha
            if (Prunes.EXTENDED_FUTILITY && depth == 2 && alphaBetaReduced && !checked && nodeType == NodeType.ALL && depth < maxDepth) {
                if (maximizing) {
                    if (staticEval + 40 < alpha) {
                        undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                        bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                        endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                        continue;
                    }
                } else {
                    if (staticEval - 40 > beta) {
                        undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                        bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                        endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                        continue;
                    }
                }
            }
            //multi-cut, search the first 6 moves at super shallow depth, if 3 or more beat beta, return beta
            if (Prunes.MULTI_CUT && zeroWindow && i < 6 && depth > 3) {
                int shallow = (int)(evalDepth(depth - 3, alpha, beta, baseLeftBit, NodeType.CUT) >> 32);
                if (nodeType != NodeType.PV) {
                    if (maximizing) {
                        if (shallow > beta) {
                            if (++crushingMoves == 3) {
                                undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                                bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                                endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                                return ((long) beta) << 32;
                            }
                        }
                    } else {
                        if (shallow < alpha) {
                            if (++crushingMoves == 3) {
                                undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
                                bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
                                endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
                                return ((long) alpha) << 32;
                            }
                        }
                    }
                }
            }
            int potential;
            //principal variation search, search the first move fully, then search subsequent moves with zero window and do a full search if it performs well
            if (!Prunes.PVS || i == 0) {
                potential = (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, nodeSequence(nodeType)) >> 32);
            } else {
                if (depth >= 4 && Prunes.LMR) {
                    //late move reductions, near leaf nodes, search at reduced depth first, and if it performs well search at depth - 1
                    int reduction = i >= 8 ? 2 : 1;
                    int reducedDepth = Math.max(1, depth - 1 - reduction);
                    if (maximizing) {
                        int trial = (!checked && !tacticalMove && !givesCheck)
                        ? (int)(evalDepth(reducedDepth, alpha, alpha + 1, baseLeftBit, NodeType.CUT) >> 32)
                        : (int)(evalDepth(depth - 1, alpha, alpha + 1, baseLeftBit, NodeType.CUT) >> 32);
                        potential = (trial > alpha) ? (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.CUT) >> 32) : trial;
                    } else {
                        int trial = (!checked && !tacticalMove && !givesCheck)
                        ? (int)(evalDepth(reducedDepth, beta - 1, beta, baseLeftBit, NodeType.CUT) >> 32)
                        : (int)(evalDepth(depth - 1, beta - 1, beta, baseLeftBit, NodeType.CUT) >> 32);
                        potential = (trial < beta) ? (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.CUT) >> 32) : trial;
                    }
                } else {
                    if (zeroWindow) {
                        // alpha + 1 = beta, so second search does the exact same thing
                        if (maximizing) potential = (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.CUT) >> 32);
                        else potential = (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.CUT) >> 32);
                    } else {
                        if (maximizing) {
                            int trial = (int)(evalDepth(depth - 1, alpha, alpha + 1, baseLeftBit, NodeType.CUT) >> 32);
                            potential = (trial > alpha) ? (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.PV) >> 32) : trial;
                        } else {
                            int trial = (int)(evalDepth(depth - 1, beta - 1, beta, baseLeftBit, NodeType.CUT) >> 32);
                            potential = (trial < beta) ? (int)(evalDepth(depth - 1, alpha, beta, baseLeftBit, NodeType.PV) >> 32) : trial;
                        }
                    }
                }
            }
            undoMove(move, movedPiece, captured, wcsBefore, wclBefore, bcsBefore,
            bclBefore, enPassantSquareBefore, halfmoveBefore, zobristBefore,
            endgamePercentBefore, passedPawnsScoreBefore, whitePawnAttacksBefore, blackPawnAttacksBefore, pawnStructureBefore);
            if (maximizing) {
                if (potential > evaluation) {
                    evaluation = potential;
                    bestMove = movesStorage[depth - 1][i];
                }
                alpha = Math.max(alpha, evaluation);
            } else {
                if (potential < evaluation) {
                    evaluation = potential;
                    bestMove = movesStorage[depth - 1][i];
                }
                beta = Math.min(beta, evaluation);
            }
            if (alpha >= beta) {
                if (!isTacticalMove(movesStorage[depth - 1][i]))
                storeQuietMove(movesStorage[depth - 1][i], depth);
                break;
            }
        }
        bound = evaluation <= alphaOriginal ? 1 : evaluation >= betaOriginal ? -1 : 0;
        if (Prunes.TT) store(evaluation, bestMove, depth, bound);
        return (((long) evaluation) << 32) | bestMove;
    }
    public static void main(String[] args) {
        System.out.print("Initializing... ");
        Random generator = new Random(-0x382E4DFBA50BC32FL);
        for (int i = 0; i < 64; i++) {
            rookRelevant[i] = relevantRookMask(i);
            bishopRelevant[i] = relevantBishopMask(i);
            long[] rookAddition = new long[1 << (64 - rookShifts[i])];
            long[] bishopAddition = new long[1 << (64 - bishopShifts[i])];
            int rookSubsets = 1 << Long.bitCount(rookRelevant[i]);
            for (int subset = 0; subset < rookSubsets; subset++) {
                long blockers = expand(subset, rookRelevant[i]);
                int index = (int) ((blockers * rookMagics[i]) >>> rookShifts[i]);
                rookAddition[index] = fillWithRook(i, blockers); //remove the square the rook is on
            }
            int bishopSubsets = 1 << Long.bitCount(bishopRelevant[i]);
            for (int subset = 0; subset < bishopSubsets; subset++) {
                long blockers = expand(subset, bishopRelevant[i]);
                int index = (int) ((blockers * bishopMagics[i]) >>> bishopShifts[i]);
                bishopAddition[index] = fillWithBishop(i, blockers); //remove the square the bishop is on
            }

            rookAttacks[i] = rookAddition;
            bishopAttacks[i] = bishopAddition;
            for (int j = 0; j < 64; j++) {
                int x1 = getX[i];
                int y1 = getY[i];
                int x2 = getX[j];
                int y2 = getY[j];
                float hypotenuse = (float) Math.hypot(x2 - x1, y2 - y1);
                for (int k = 0; k < 13; k++)
                safetyMultipliers[i][j][k] = (i == j || hypotenuse > 3) ? 0.0f : Math.abs(materialWorth[k]) * 0.1f / hypotenuse;
            }
            translateSquare[i][0] = translate(i+1, 1, 0);
            translateSquare[i][1] = translate(i+1, 1, 1);
            translateSquare[i][2] = translate(i+1, 0, 1);
            translateSquare[i][3] = translate(i+1, -1, 1);
            translateSquare[i][4] = translate(i+1, -1, 0);
            translateSquare[i][5] = translate(i+1, -1, -1);
            translateSquare[i][6] = translate(i+1, 0, -1);
            translateSquare[i][7] = translate(i+1, 1, -1);
            //zobrist
            for (int j = 0; j < 13; j++) zobrist[i][j] = generator.nextLong();
        }
        empty = generator.nextLong();
        whiteToMove = generator.nextLong();
        blackToMove = generator.nextLong();
        zobristWCS = generator.nextLong(); //white castle short
        zobristWCL = generator.nextLong(); //white castle long
        zobristBCS = generator.nextLong(); //black castle short
        zobristBCL = generator.nextLong();
        currentZobrist = empty;
        long whiteMask, blackMask;
        for (int i = 0; i < 65536; i++) {
            whiteMask = ((long) (i)) << 8;
            blackMask = ((long) (i)) << 40;
            whiteHoleRef[i] = getWhiteHoles(whiteMask);
            blackHoleRef[i] = getBlackHoles(blackMask);
        }
        for (int i = 0; i < 64; i++) {
            if (getX[i] == 1) {
                int currentY = getY[i];
                while (currentY < 8) {
                    int currentSquareId = ((++currentY) - 1) * 8;
                    whitePassedPawnChecks[i] |= (1L << currentSquareId);
                    whitePassedPawnChecks[i] |= (1L << (currentSquareId + 1));
                }
                currentY = getY[i];
                while (currentY > 1) {
                    int currentSquareId = ((--currentY) - 1) * 8;
                    blackPassedPawnChecks[i] |= (1L << currentSquareId);
                    blackPassedPawnChecks[i] |= (1L << (currentSquareId + 1));
                }
            } else if (getX[i] == 8) {
                int currentY = getY[i];
                while (currentY < 8) {
                    int currentSquareId = ((++currentY) - 1) * 8 + 7;
                    whitePassedPawnChecks[i] |= (1L << currentSquareId);
                    whitePassedPawnChecks[i] |= (1L << (currentSquareId - 1));
                }
                currentY = getY[i];
                while (currentY > 1) {
                    int currentSquareId = ((--currentY) - 1) * 8 + 7;
                    blackPassedPawnChecks[i] |= (1L << currentSquareId);
                    blackPassedPawnChecks[i] |= (1L << (currentSquareId - 1));
                }
            } else {
                int currentY = getY[i];
                while (currentY < 8) {
                    int currentSquareId = ((++currentY) - 1) * 8 + (getX[i] - 1);
                    whitePassedPawnChecks[i] |= (1L << currentSquareId);
                    whitePassedPawnChecks[i] |= (1L << (currentSquareId - 1));
                    whitePassedPawnChecks[i] |= (1L << (currentSquareId + 1));
                }
                currentY = getY[i];
                while (currentY > 1) {
                    int currentSquareId = ((--currentY) - 1) * 8 + (getX[i] - 1);
                    blackPassedPawnChecks[i] |= (1L << currentSquareId);
                    blackPassedPawnChecks[i] |= (1L << (currentSquareId - 1));
                    blackPassedPawnChecks[i] |= (1L << (currentSquareId + 1));
                }
            }
        }
        Scanner scanner = new Scanner(System.in);
        System.out.println("done");
        System.out.print("FEN: ");
        char[] fen = new char[256];

        String input = scanner.nextLine(); input.getChars(0, input.length(), fen, 0);

        int i = 0, element = 1, row = 8, column = 1;
        char current = fen[i];
        do {
            if (current == ' ') {
                element++;
                current = fen[++i];
                continue;
            }
            if (current == '\0') {
                current = fen[++i];
                continue;
            }
            switch (element) {
                case 1:
                    if (current == '/') {
                        row--;
                        column = 1;
                    } else if (Character.isDigit(current)) {
                        column += (int)(current - '0');
                    } else {
                        int id = getId(current);
                        if (id == 0) {
                            System.out.println("Invalid FEN element 1");
                            return;
                        }
                        int square = (row - 1) * 8 + column;
                        mailbox[square-1] = (byte) id;
                        pieceBoard[id-1] |= (1L << (square-1));
                        currentZobrist ^= zobrist[square-1][id-1];
                        column++;
                    }
                    break;
                case 2:
                    if (current == 'w') {
                        position[0] = 1;
                        currentZobrist ^= whiteToMove;
                    } else if (current == 'b') {
                        position[0] = 0;
                        currentZobrist ^= blackToMove;
                    } else {
                        System.out.println("Invalid FEN element 2");
                        return;
                    }
                    break;
                case 3:
                    switch (current) {
                        case '-': break;
                        case 'K': position[1] = 1; currentZobrist ^= zobristWCS; break;
                        case 'Q': position[2] = 1; currentZobrist ^= zobristWCL; break;
                        case 'k': position[3] = 1; currentZobrist ^= zobristBCS; break;
                        case 'q': position[4] = 1; currentZobrist ^= zobristBCL; break;
                        default: System.out.println("Invalid FEN element 3"); return;
                    }
                    break;
                case 4:
                    switch (current) {
                        case '-': break;
                        case 'a': case 'b': case 'c': case 'd':
                        case 'e': case 'f': case 'g': case 'h':
                            position[5] = (int)(current - '`');
                            current = fen[++i];
                            if (current == '3') position[5] += 16;
                            else if (current == '6') position[5] += 40;
                            else {
                                System.out.println("Invalid FEN element 4");
                                return;
                            }
                            currentZobrist ^= zobrist[position[5]-1][12];
                            break;
                        default: System.out.println("Invalid FEN element 4"); return;
                    }
                    break;
                case 5:
                    if (!Character.isDigit(current)) {
                        System.out.println("Invalid FEN element 5");
                        return;
                    }
                    if (fen[i+1] == ' ') position[6] = (int)(current - '0');
                    else {
                        position[6] = (int)(current - '0');
                        position[6] *= 10;
                        current = fen[++i];
                        if (fen[i+1] == ' ') position[6] += (int)(current - '0');
                        else {
                            //triple digit halfmove counter means the game is already over
                            System.out.println("Game already over by 50 move rule");
                            return;
                        } 
                    }
                    break;
                default: break;
            }
            current = fen[++i];
        } while (current != '\0');
        whitePieceSquares = occupiedSquares(true);
        blackPieceSquares = occupiedSquares(false);
        friendlyPieceSquares = occupiedSquares(position[0] == 1);
        enemyPieceSquares = occupiedSquares(position[0] == 0);
        pieceSquares = whitePieceSquares | blackPieceSquares;
        updateEvaluation(pieceSquares);
        updateEndgamePercent();
        updatePassedPawns();
        updatePawnAttackMap();
        updatePawnStructure();
        Arrays.fill(absolutePinRestrictions, -1L);
        System.out.print("Show stats? ");
        if (scanner.nextInt() != 0) {
            display();
            displayStats();    
        }
        if (!sufficientMaterial()) {
            System.out.println("Game already over by insufficient material");
            return;
        }
        int quantity = generateMoves();
        if (quantity == 0) {
            System.out.println("Game already over");
            return;
        }
        System.out.print("Depth: ");
        int endDepth = scanner.nextInt();
        long lastCompleted = baseLeftBit;
        if (endDepth >= 0) {
            for (int j = 0; j <= endDepth; j++){
                System.out.printf("Running at depth: %d\n", j);
                System.out.println("Calculating...");
                long start = System.nanoTime();
                nodes = 0L;
                maxDepth = j;
                lastCompleted = evalDepth(j, -8192, 8191, lastCompleted, NodeType.PV);
                float timeTaken = (System.nanoTime() - start) / 1000000000.0f;
                int raw = (int)(lastCompleted >> 32);
                float rawEval = raw;
                float evaluation = rawEval / 10.0f; // convert decipawns (1/10 pawn) to pawns
                if (evaluation > 800 || evaluation < -800) {
                    System.out.print("\u001b[33m");
                    System.out.printf("Evaluation: %f", evaluation);
                    System.out.print("\u001b[0m");
                    System.out.print("\n");
                }
                else System.out.printf("Evaluation: %f\n", evaluation);
                int bestMove = (int)(lastCompleted & 0xffffffffL);
                int moveStart = extractStart(bestMove);
                int moveEnd = extractEnd(bestMove);
                int x1 = getX[moveStart-1];
                int y1 = getY[moveStart-1];
                int x2 = getX[moveEnd-1];
                int y2 = getY[moveEnd-1];
                System.out.printf("Best move: %c%d%c%d\n", ((char)(x1 + 96)), y1, ((char)(x2 + 96)), y2);
                System.out.printf("in %f seconds\n", timeTaken);
                System.out.printf("Total nodes searched: %d\n", nodes);
                System.out.printf("Nodes per second: %f\n\n", (nodes / timeTaken));
            }
        }
    }
}