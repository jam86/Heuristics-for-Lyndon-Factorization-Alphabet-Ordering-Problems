package org.example;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;

import org.json.*;
import org.apache.commons.cli.*;


class Main {
    private static Pattern fname_matcher;

    private int max_threads = 96;
    private String output_threshold_directory;
    private String input_file_directory;
    private String over_time_output_directory;
    private String final_only_output_directory;


    static class FlnameSeedSplit {
        String fname;
        Long seed;

        public FlnameSeedSplit(String fname, long seed) {
            this.fname = fname;
            this.seed = seed;
        }
    }


    FlnameSeedSplit get_flname_unseeded_part(String flname) {
        Matcher o_matches = fname_matcher.matcher(flname);
        o_matches.find();

        return new FlnameSeedSplit(o_matches.group(1) + o_matches.group(2) + o_matches.group(3), Long.parseLong(o_matches.group(4)));
    }

    void run(String[] args) {
        try {
            this.parse_commandline(args);
        } catch (MissingNeededOptionException e) {
            System.err.println("Failed to start");
            return;
        } catch (ExitOptionsException e) {
            return;
        }

        File[] files = Path.of(this.input_file_directory).toFile().listFiles((file, s) -> s.endsWith(".txt.gz"));
        ArrayList<String> already_processed_fnames = new ArrayList<>();


        ThreadPoolExecutor thread_pool =
                (ThreadPoolExecutor) Executors.newFixedThreadPool(max_threads);

        HashMap<String, ProcessingThresholdResult> results_per_method = new HashMap<>();

        boolean should_process_threshold = this.output_threshold_directory != null;
        boolean should_process_over_time = this.over_time_output_directory != null;
        boolean should_process_final_only = this.final_only_output_directory != null;

        process_data(files, already_processed_fnames, thread_pool, results_per_method, this.over_time_output_directory, should_process_threshold, should_process_over_time, should_process_final_only, this.final_only_output_directory);

        output_threshold_result(this.output_threshold_directory, results_per_method);
    }

    private static class MissingNeededOptionException extends Exception {}
    private static class ExitOptionsException extends Exception {}

    private void parse_commandline(String[] args) throws ExitOptionsException, MissingNeededOptionException {
        Options options = new Options();
        options.addOption(new Option("h", "help", false, "Show this help"));
        options.addOption(new Option("threads", true, String.format("Number of threads to use, default %d", max_threads)));
        options.addOption(new Option("input", true, "Input file directory"));
        options.addOption(new Option("threshold_out", true, "Threshold output directory"));
        options.addOption(new Option("overtime_out", true, "Overtime output directory"));
        options.addOption(new Option("final_only_out", true, "Final value only overtime output directory"));

        CommandLineParser parser = new DefaultParser();
        CommandLine cmd;
        try {
            cmd = parser.parse(options, args);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }

        if (cmd.hasOption("h")) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("Processing", options);
            throw new ExitOptionsException();
        }

        if (cmd.hasOption("threads")) {
            this.max_threads = Integer.parseInt(cmd.getOptionValue("threads"));
            System.err.printf("Using %d threads%n", this.max_threads);
        }

        if (cmd.hasOption("input")) {
            this.input_file_directory = cmd.getOptionValue("input");
        } else {
            throw new MissingNeededOptionException();
        }

        if (cmd.hasOption("threshold_out")) {
            this.output_threshold_directory = cmd.getOptionValue("threshold_out");
        }

        if (cmd.hasOption("overtime_out")) {
            this.over_time_output_directory = cmd.getOptionValue("overtime_out");
        }

        if (cmd.hasOption("final_only_out")) {
            this.final_only_output_directory = cmd.getOptionValue("final_only_out");
        }

    }

    private void output_threshold_result(String out_dir_path, HashMap<String, ProcessingThresholdResult> resultsPerMethod) {
        /*
            output files in the format:

            {
                method name: {
                    threshold: {
                        data []
                    }
                }
            }

            or

            {
                method name: {
                    final values []
                }
            }
         */

        Path.of(out_dir_path).toFile().mkdir();

        // need 1 object base for each output file, we write them individually to make plotting easier
        JSONObject fitness_base = new JSONObject();
        JSONObject time_base = new JSONObject();
        JSONObject final_base = new JSONObject();

        for (String method_name : resultsPerMethod.keySet()) {
            ProcessingThresholdResult method_results = resultsPerMethod.get(method_name);

            add_array_data(method_results.fitness_at_threshold, fitness_base, method_name);
            add_array_data(method_results.time_to_threshold, time_base, method_name);
            add_list_data(method_results.final_values, final_base, method_name);
        }

        HashMap<String, JSONObject> filename_data = new HashMap<>();
        filename_data.put("fitness", fitness_base);
        filename_data.put("time", time_base);
        filename_data.put("final", final_base);

        for (String fname : filename_data.keySet()) {
            JSONObject data = filename_data.get(fname);

            BufferedWriter output_file;
            try {
                GZIPOutputStream os = new GZIPOutputStream(new FileOutputStream(Path.of(out_dir_path, String.format("%s.json.gz", fname)).toFile()));
                output_file = new BufferedWriter(new OutputStreamWriter(os));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            try {
                output_file.write(data.toString(4));
                output_file.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void output_overtime_result(String fname, ProcessOverTimeResult factorsResult,
                                        ProcessOverTimeResult fitnessResult, String overtime_base_dir) {
        Path.of(overtime_base_dir).toFile().mkdir();

        JSONObject factor_obj = make_data_obj(factorsResult);
        JSONObject fitness_obj = make_data_obj(fitnessResult);

        String[] out_names = new String[]{"factor", "fitness"};
        JSONObject[] out_data = new JSONObject[]{factor_obj, fitness_obj};
        for (int i = 0; i < out_data.length; i++) {
            JSONObject o = out_data[i];
            String out_name = out_names[i];

            BufferedWriter output_file;
            try {
                Path.of(overtime_base_dir, out_name).toFile().mkdir();
                GZIPOutputStream os = new GZIPOutputStream(new FileOutputStream(Path.of(overtime_base_dir, out_name, String.format("%s.json.gz", fname)).toFile()));
                output_file = new BufferedWriter(new OutputStreamWriter(os));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            try {
                output_file.write(o.toString(4));
                output_file.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private static JSONObject make_data_obj(ProcessOverTimeResult result) {
        JSONObject base_object = new JSONObject();
        base_object.put("expected_iters", result.getMax_iters());

        JSONObject stat_object = new JSONObject();

        add_stat_obj("max", stat_object, result.max_over_time_xs, result.max_over_time_ys);
        add_stat_obj("min", stat_object, result.min_over_time_xs, result.min_over_time_ys);
        add_stat_obj("median", stat_object, result.median_over_time_xs, result.median_over_time_ys);
        add_stat_obj("mean", stat_object, result.mean_over_time_xs, result.mean_over_time_ys);
        add_stat_obj("stdev", stat_object, result.stdev_over_time_xs, result.stdev_over_time_ys);

        base_object.put("data", stat_object);

        return base_object;
    }

    private static void add_stat_obj(String stat, JSONObject stat_object, ArrayList<Integer> xs, ArrayList<Double> ys) {
        JSONObject obj = new JSONObject();
        JSONArray xs_obj = new JSONArray();
        xs_obj.putAll(xs);
        obj.put("xs", xs_obj);
        JSONArray ys_obj = new JSONArray();
        ys_obj.putAll(ys);
        obj.put("ys", ys_obj);

        stat_object.put(stat, obj);
    }

    private void add_list_data(ArrayList<Double> values, JSONObject base, String method_name) {
        JSONArray data = new JSONArray();
        data.putAll(values);
        base.put(method_name, data);
    }

    private static <T> void add_array_data(HashMap<String, ArrayList<T>> input, JSONObject base, String method_name) {
        JSONObject file_object = new JSONObject();
        for (String result_name : input.keySet()) {
            JSONArray data = new JSONArray();
            data.putAll(input.get(result_name));
            file_object.put(result_name, data);
        }
        base.put(method_name, file_object);
    }

    private void process_data(File[] files, ArrayList<String> already_processed_fnames, ThreadPoolExecutor thread_pool,
                              HashMap<String, ProcessingThresholdResult> results_per_method, String overtime_base_dir,
                              boolean should_process_threshold, boolean should_process_over_time, boolean should_process_final_only,
                              String final_only_output_directory) {
        assert files != null;
        int file_index = 0;
        ArrayList<File> checked_files = new ArrayList<>();
        for (Iterator<File> it = Arrays.stream(files).iterator(); it.hasNext(); ) {
            System.gc();
            File file = it.next();
            if (checked_files.contains(file)) {
                continue;
            }
            System.err.printf("File: %d%n", file_index);
            file_index += 1;

            HashMap<Long, File> other_seeds_for_this_fname = new HashMap<>();

            String fname = file.getName();
            FlnameSeedSplit fname_split = get_flname_unseeded_part(fname);
            String flname_name = fname_split.fname;

            if (already_processed_fnames.contains(fname)) {
                continue;
            }

            other_seeds_for_this_fname.put(fname_split.seed, file);
            checked_files.add(file);
            for (Iterator<File> o_it = Arrays.stream(files).iterator(); o_it.hasNext(); ) {
                File o_file = o_it.next();

                if (!get_flname_unseeded_part(file.getName()).fname
                        .equals(get_flname_unseeded_part(o_file.getName()).fname)) {
                    continue;
                }

                String o_flname = o_file.getName();

                FlnameSeedSplit o_flname_split = get_flname_unseeded_part(o_flname);
                String o_flname_name = o_flname_split.fname;

                if (!Objects.equals(o_flname_name, flname_name)) {
                    continue;
                }

                other_seeds_for_this_fname.put(o_flname_split.seed, o_file);
                checked_files.add(o_file);
            }

            PriorityQueue<ParseThreadJob> parse_thread_jobs = new PriorityQueue<>();
            int seq = 0;

            for (Long seed : other_seeds_for_this_fname.keySet()) {
                ParseThreadJob job = new ParseThreadJob(other_seeds_for_this_fname.get(seed), seq);
                seq += 1;
                parse_thread_jobs.add(job);
                job.setFuture(thread_pool.submit(job));
            }

            ArrayList<ParseResult> results = new ArrayList<>();
            PriorityQueue<ProcessThresholdJob> process_thread_jobs = new PriorityQueue<>();
            while (!parse_thread_jobs.isEmpty()) {
                assert parse_thread_jobs.peek() != null;
                try {
                    parse_thread_jobs.peek().futureGet();
                } catch (ExecutionException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
                assert parse_thread_jobs.peek() != null;
                if (parse_thread_jobs.peek().completed) {
                    ParseThreadJob job = parse_thread_jobs.remove();

                    //FlnameSeedSplit fname_parts = get_flname_unseeded_part(job.file.getName());
                    already_processed_fnames.add(job.file.getName());

                    process_thread_jobs.add(new ProcessThresholdJob(job.get_result(), job.seq));
                    results.add(job.get_result());
                    System.gc();
                }
            }
            System.gc();

            if (should_process_threshold) {
                process_threshold(thread_pool, results_per_method, process_thread_jobs, flname_name);
            }
            if (should_process_over_time || should_process_final_only) {
                process_over_time(thread_pool, results, overtime_base_dir, should_process_final_only,
                        final_only_output_directory);
            }
        }
        System.gc();
        thread_pool.shutdown();
    }

    private void process_over_time(ThreadPoolExecutor thread_pool, ArrayList<ParseResult> results,
                                   String overtime_base_dir, boolean should_process_final_only, String final_only_output_directory) {
        ParseResult[] results_native_array = new ParseResult[results.size()];
        results_native_array = results.toArray(results_native_array);
        results.clear();
        ProcessOverTimeJob job = new ProcessOverTimeJob(results_native_array, 0, thread_pool, should_process_final_only);
        job.setFuture(thread_pool.submit(job));

        while (!job.completed) {
            try {
                job.futureGet();
            } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        String fname = this.get_flname_unseeded_part(results_native_array[0].flname).fname;
        if (should_process_final_only) {
            this.output_overtime_result(fname, job.get_factors_result(), job.get_fitness_result(), final_only_output_directory);
        } else {
            this.output_overtime_result(fname, job.get_factors_result(), job.get_fitness_result(), overtime_base_dir);
        }

        System.gc();
    }

    private static void process_threshold(ThreadPoolExecutor thread_pool, HashMap<String, ProcessingThresholdResult> results_per_method, PriorityQueue<ProcessThresholdJob> process_thread_jobs, String flname_name) {
        for (ProcessThresholdJob job : process_thread_jobs) {
            job.setFuture(thread_pool.submit(job));
        }

        while (!process_thread_jobs.isEmpty()) {
            assert process_thread_jobs.peek() != null;
            try {
                process_thread_jobs.peek().futureGet();
            } catch (ExecutionException | InterruptedException e) {
                throw new RuntimeException(e);
            }
            assert process_thread_jobs.peek() != null;
            if (process_thread_jobs.peek().completed) {
                ProcessThresholdJob job = process_thread_jobs.remove();

                ProcessingThresholdResult result = job.get_result();
                if (results_per_method.containsKey(flname_name)) {
                    results_per_method.get(flname_name).combine(result);
                } else {
                    results_per_method.put(flname_name, result);
                }

                System.gc();
            }
        }
    }


    public Main() {
        fname_matcher = Pattern.compile("^(.*)_(.*)_(.*)_(.*).txt");
    }

    public static void main(String[] args) {
        (new Main()).run(args);
    }
}

