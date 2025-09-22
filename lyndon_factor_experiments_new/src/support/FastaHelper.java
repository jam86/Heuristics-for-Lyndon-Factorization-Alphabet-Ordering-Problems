package support;

import java.io.*;
import java.util.HashMap;

/**
 * Read fasta format files to hashmaps
 */
public class FastaHelper {

    public static HashMap<String, String> fastaToMap(String path) throws FileNotFoundException {
        File file = new File(path);
        BufferedReader reader = null;
        reader = new BufferedReader(new FileReader(file));

        return fastaToMap(reader);
    }

    public static HashMap<String, String> fastaToMap(Reader _reader) {
        return fastaToMap(new BufferedReader(_reader));
    }

    /**
     * Read a fasta file and return a map of gene names and proteins
     * @param reader A reader instance of an open file
     * @return A hashmap of gene names and proteins
     */
    public static HashMap<String, String> fastaToMap(BufferedReader reader) {
        HashMap<String, String> out = new HashMap<>();
        try {
            String read;
            String proteinName = "";
            StringBuilder buf = new StringBuilder();
            boolean collecting = false;
            while ((read = reader.readLine()) != null) {
                if (read.startsWith(">")) {
                    if (collecting) {
                        out.put(proteinName, buf.toString());
                    }

                    collecting = true;
                    proteinName = read.substring(1);
                    buf = new StringBuilder();
                } else {
                    buf.append(read);
                }
            }
            out.put(proteinName, buf.toString());
        } catch (IOException e) {
            e.printStackTrace();
        }

        return out;
    }
}
