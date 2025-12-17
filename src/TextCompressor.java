/******************************************************************************
 *  Compilation:  javac TextCompressor.java
 *  Execution:    java TextCompressor - < input.txt   (compress)
 *  Execution:    java TextCompressor + < input.txt   (expand)
 *  Dependencies: BinaryIn.java BinaryOut.java
 *  Data files:   abra.txt
 *                jabberwocky.txt
 *                shakespeare.txt
 *                virus.txt
 *
 *  % java DumpBinary 0 < abra.txt
 *  136 bits
 *
 *  % java TextCompressor - < abra.txt | java DumpBinary 0
 *  104 bits    (when using 8-bit codes)
 *
 *  % java DumpBinary 0 < alice.txt
 *  1104064 bits
 *  % java TextCompressor - < alice.txt | java DumpBinary 0
 *  480760 bits
 *  = 43.54% compression ratio!
 ******************************************************************************/

/**
 *  The {@code TextCompressor} class provides static methods for compressing
 *  and expanding natural language through textfile input.
 *
 *  @author Zach Blick, Jack Edwards
 */
public class TextCompressor {

    private static final int RADIX = 28;
    private static final int CODE_FOR_EOF = 128;

    private static void compress() {

        // Read in text and declare variable for the amount of bits allocated to each code. This
        // is not a final variable (constant) since my code-length optimizer must change it until
        // finding an optimal value
        String text = BinaryStdIn.readString();
        int BITS_PER_CODE = 15;

//         I've commented out my code-size optimizer, because it takes a very long time for
//         shakespeare, and I don't want you to have to wait for this to run for you to test
//         my code. In the future I may implement a sort of searching method for this optimizer,
//         where it doesn't just increment by one each time, but instead takes educated guesses
//         until it finds the optimal length.

//        int size = Integer.MAX_VALUE;
//        int lastSize;

//        do {
//            lastSize = size;
//            size = LZWSizeGauge(text, BITS_PER_CODE) * BITS_PER_CODE;
//            map[BITS_PER_CODE] = size;
//            BITS_PER_CODE += 5;
//        } while (size < lastSize);

        // Compress text
        LZWCompress(text, BITS_PER_CODE);
    }

    // Uses Lempel-Ziv-Welch Compression to compress UTF-8 text
    private static void LZWCompress(String text, int BITS_PER_CODE) {

        // File header which establishes the amount of bits allocated to each code
        BinaryStdOut.write((byte)BITS_PER_CODE);

        // Use a TST to store codes, since TSTs allow lookups of strings with
        // logarithmic time complexity
        TST tst = new TST();

        // Fill TST with the first 128 characters from ASCII
        for (int i = 0; i < CODE_FOR_EOF; i++) {
            tst.insert("" + (char) i, i);
        }

        // Code 128 is reserved for the end-of-file escape character
        int nextAvailableCode = CODE_FOR_EOF + 1;

        while (true) {
            // Find the longest code we have to represent the text we are looking at
            String prefix = tst.getLongestPrefix(text);

            // Find the number of this code and write it out to the file
            int code = tst.lookup(prefix);
            BinaryStdOut.write(code, BITS_PER_CODE);

            // Check whether there is another available code using wonderful bitwise knowledge
            // acquired from Mr. Blick's informative Jeopardy game
            if (nextAvailableCode < (1 << BITS_PER_CODE) && text.length() > prefix.length()) {
                // If there is, add the new code (which is our prefix with the next letter
                // in the text) to the TST
                String newCode = prefix + text.charAt(prefix.length());
                tst.insert(newCode, nextAvailableCode++);
            }

            // Check if we have reached the end of the text, and if so, write the
            // end-of-file escape character
            if (prefix.length() >= text.length()) {
                BinaryStdOut.write(CODE_FOR_EOF, BITS_PER_CODE);
                break;
            }

            // Use substring to move forward in the text, past our prefix
            text = text.substring(prefix.length());
        }

        BinaryStdOut.close();
    }

    // Used for determining the compressed size of a LZW-algorithm that uses a given amount of
    // bits for each code
    private static int LZWSizeGauge(String text, int BITS_PER_CODE) {
        // Initialize variable used to determine amount of compressed codes
        int codeCount = 0;

        // Use a TST to store codes, since TSTs allow lookups of strings with
        // logarithmic time complexity
        TST tst = new TST();

        // Fill TST with the first 128 characters from ASCII
        for (int i = 0; i < CODE_FOR_EOF; i++) {
            tst.insert("" + (char) i, i);
        }

        // Code 128 is reserved for the end-of-file escape character
        int nextAvailableCode = CODE_FOR_EOF + 1;


        while (true) {
            // Find the longest code we have to represent the text we are looking at
            String prefix = tst.getLongestPrefix(text);

            // Check whether there is another available code using wonderful bitwise knowledge
            // acquired from Mr. Blick's informative Jeopardy game
            if (nextAvailableCode < (1 << BITS_PER_CODE) && text.length() > prefix.length()) {
                // If there is, add the new code (which is our prefix with the next letter
                // in the text) to the TST
                String newCode = prefix + text.charAt(prefix.length());
                tst.insert(newCode, nextAvailableCode++);
            }

            // Check if we have reached the end of the text, and if so, write the
            // end-of-file escape character
            if (prefix.length() >= text.length()) {
                BinaryStdOut.write(CODE_FOR_EOF, BITS_PER_CODE);
                break;
            }

            // Use substring to move forward in the text, past our prefix
            text = text.substring(prefix.length());

            codeCount++;
        }

        return codeCount;
    }

    // Function that is given a compressed text file, compressed using Lempel-Ziv-Welch
    // compression, and expands it to UTF-8 text
    private static void expand() {

        // Read file header which stores the number of bits allocated to store each code
        int BITS_PER_CODE = BinaryStdIn.readByte();

        // Initialize map, which will store all of our codes that we acquire as we expand
        // the file
        String[] map = new String[(1 << BITS_PER_CODE)];

        // Fill the first 128 places in the map with the first 128 characters of ASCII
        for (int i = 0; i < CODE_FOR_EOF; i++) {
            map[i] = "" + (char)i;
        }

        // Code 128 is reserved for the end-of-file escape character
        int nextAvailableCode = CODE_FOR_EOF + 1;

        // Read in the first code
        int currentCode = 0;
        for(int i = 0; i < BITS_PER_CODE; i++) {
            currentCode <<= 1;
            if (BinaryStdIn.readBoolean()) {
                currentCode++;
            }
        }

        while (true) {
            // Read in the following code
            int nextCode = 0;
            for(int i = 0; i < BITS_PER_CODE; i++) {
                nextCode <<= 1;
                if (BinaryStdIn.readBoolean()) {
                    nextCode++;
                }
            }

            // Write out the expanded counterpart to the read code
            BinaryStdOut.write(map[currentCode]);

            // Cease expansion once end-of-file escape character is reached
            if (nextCode == CODE_FOR_EOF)
                break;

            // Use the next code in the text to determine the code to add to the map
            String codeToAdd;
            if (nextCode < nextAvailableCode) {
                codeToAdd = map[currentCode] + map[nextCode].charAt(0);
            } else {
                // For the edge case in which a code was used directly after being added
                // to the collection of codes (during compression), we know the first letter
                // of the next code MUST be the first letter of the current code
                codeToAdd = map[currentCode] + map[currentCode].charAt(0);
            }

            // Add the code itself to the map
            if (nextAvailableCode < (1 << BITS_PER_CODE))
                map[nextAvailableCode++] = codeToAdd;

            currentCode = nextCode;
        }

        BinaryStdOut.close();
    }

    public static void main(String[] args) {
        if      (args[0].equals("-")) compress();
        else if (args[0].equals("+")) expand();
        else throw new IllegalArgumentException("Illegal command line argument");
    }
}
