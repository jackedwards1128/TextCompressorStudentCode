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
 *  @author Zach Blick, YOUR NAME HERE
 */
public class TextCompressor {

    private static int RADIX = 28;

    private static void compress() {

        while (!BinaryStdIn.isEmpty()) {

            long hash = 0;
            for (int i = 0; i < 13; i++) {

                char nextChar = BinaryStdIn.readChar();
                nextChar = Character.toUpperCase(nextChar);

                int charValue;

                if (Character.isAlphabetic(nextChar))
                    charValue = (nextChar - 'A');
                else if (nextChar == ' ')
                    charValue = 26;
                else if (nextChar == '\r') {
                    i--;
                    continue;
                } else
                    charValue = 27;

//                } else if (nextChar == '\'')
//                    charValue = 27;

                hash *= RADIX;
                hash += charValue;
            }
            BinaryStdOut.write(hash);
        }

        BinaryStdOut.close();
    }

    private static void expand() {


        while (!BinaryStdIn.isEmpty()) {

            long hash = BinaryStdIn.readLong();

            int[] nextString = new int[13];

            // going from 16 (base 10) to 0121 (base 3)
            // is 16 bigger than or equal to 3^3 (27) ? No
            // is 16 bigger than or equal to 3^2 (9) ? Yes
            // Okay, is 16 bigger than or equal to (3^2)*2  (18) ? No
            // Is 16 bigger than or equal to (3^2)*1 (9) ? Yes
            // Okay, there's a 1 in the (3^2) place.
            // Now our number is 16 - (3^2)*1, which is 7

            // is 7 bigger than or equal to (3^1) ? Yes
            // Okay, is 7 bigger than or equal to (3^1)*2  (6) ? Yes
            // Okay, there's a 2 in the (3^1) place.
            // Now our number is 7 - (3^1)*2, which is 1

            // is 1 bigger than or equal to (3^0) (1) ? Yes
            // Okay, is 1 bigger than or equal to (3^0)*2 (2) ? No
            // Okay, is 1 bigger than or equal to (3^0)*1 (1) ? Yes
            // Okay, there's a 1 in the (3^0) place.
            // Now our number is 1 - (3^0)*1, which is 0

            // currentDigit will go from 13 to 1, not 12 to 0

//            for (int i = 0; i < 13; i++) {

                int currentDigit = 13;

                while (hash > 0) {
                    if (hash >= myPow(RADIX, currentDigit-1)) {
                        int coefficient = RADIX - 1;

                        // while loop ends when hash is bigger than or equal to (r ^ cD) * c
                        while (hash < coefficient * myPow(RADIX, currentDigit-1)) {
                            coefficient--;
                        }

                        nextString[currentDigit-1] = coefficient;

                        hash -= coefficient * myPow(RADIX, currentDigit-1);
                    }

                    currentDigit--;
                }
//            }

            String finalNewString = "";

            for (int j = 12; j >= 0; j--) {
                finalNewString = finalNewString + intToChar(nextString[j]);
            }

            BinaryStdOut.write(finalNewString);
        }

        BinaryStdOut.close();
    }

    public static char intToChar(int n) {
        if (n <= 25) {
            return (char)(n + 'a');
        } else if (n == 26) {
            return ' ';
        }
//        else if (n == 27) {
//            return '\'';
//        }
        return '\n';
    }

    // Returns x^n
    public static long myPow(int x, int n) {
        if (n == 0)
            return 1;

        long answer = x;

        for (int i = 0; i < n-1; i++) {
            answer *= x;
        }
        return answer;
    }

    public static void main(String[] args) {
        if      (args[0].equals("-")) compress();
        else if (args[0].equals("+")) expand();
        else throw new IllegalArgumentException("Illegal command line argument");
    }
}
