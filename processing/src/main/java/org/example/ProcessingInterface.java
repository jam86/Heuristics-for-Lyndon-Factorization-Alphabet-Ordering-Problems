package org.example;


import java.util.ArrayList;
import java.util.PriorityQueue;

public interface ProcessingInterface {
    void process(ArrayList<ParseResult> results, PriorityQueue<ProcessThresholdJob> process_thread_jobs, String flname_name, String flname_orig, String method);
}
