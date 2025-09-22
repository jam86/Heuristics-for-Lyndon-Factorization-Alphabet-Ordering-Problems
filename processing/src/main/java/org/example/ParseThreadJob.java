package org.example;

import java.io.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.zip.GZIPInputStream;

class ParseThreadJob implements Runnable, Comparable<ParseThreadJob> {
    final File file;
    final int seq;
    private final DataFileParser parser;
    public boolean completed;

    private Future<?> future;
    private ParseResult result;

    public ParseThreadJob(File file, int seq) {
        this.file = file;
        this.seq = seq;
        this.parser = new DataFileParser();
        this.completed = false;
    }

    @Override
    public void run() {
        try {
            String input_path = file.getAbsolutePath();
            String flname = file.getName();
            if (input_path.endsWith(".gz")) {
                GZIPInputStream gzip;
                try {
                    gzip = new GZIPInputStream(new FileInputStream(input_path));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                BufferedReader reader = new BufferedReader(new InputStreamReader(gzip));

                this.result = parser.parse(reader, flname);

                gzip.close();
                System.gc();
                this.completed = true;
            } else {
                throw new Exception("Wrong file type, need gz input");
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public int compareTo(ParseThreadJob other) {
        return Integer.compare(this.seq, other.seq);
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }

    public void futureGet() throws ExecutionException, InterruptedException {
        future.get();
    }

    public ParseResult get_result() {
        return this.result;
    }
}
