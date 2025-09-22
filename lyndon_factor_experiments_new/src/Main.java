import duval.Bytes;
import duval.Duval;
import duval.FlexiDuval;
import ea.EA;
import ea.fitness.FitnessFunction;
import ea.fitness.MaxMinDiffFitness;
import ea.fitness.StandardDeviationFitness;
import ea.fitness.MinFactorFitness;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import ea.mutation.*;
import org.apache.commons.cli.*;
import org.apache.commons.math3.distribution.PoissonDistribution;
import support.AlphabetOrderingProvider;
import support.FastaHelper;
import support.RandomHelper;

public class Main {
    private int ea_iters = 10_000;

    private final HashMap<String, Callable<Integer>> k_providers;

    private Bytes text;
    private HashMap<String, String> fasta_data;
    private BufferedWriter output_file;

    private Class<? extends Mutation<Byte>> mutation_function_class;
    private Class<? extends FitnessFunction<Byte>> fitness_function_class;
    private Callable<Integer> ea_k;
    private String ea_k_str;

    private boolean run_FDA, run_DA, use_protein_freq, use_genome_freq, run_count;
    private String output_file_note;

    private int max_fasta_threads;

    private Boolean sparse_output_file;
    private String output_file_name;
    private boolean reverse_freq;

    private static class EA_thread_job implements Runnable, Comparable<EA_thread_job> {
        private final Bytes text;
        private final String protein_name;
        public boolean completed = false;
        private final int seq;
        private Future<?> future;
        private final int ea_iters;
        private final Callable<Integer> ea_k;
        private final Class<? extends Mutation<Byte>> mutation;
        private final Class<? extends FitnessFunction<Byte>> fitness;
        private EA.Result result;

        public EA_thread_job(Bytes text, int seq, int eaIters, Callable<Integer> eaK,
                             Class<? extends Mutation<Byte>> mutation, Class<? extends FitnessFunction<Byte>> fitness,
                             String protein_name) {
            this.text = text;
            this.seq = seq;
            ea_iters = eaIters;
            ea_k = eaK;
            this.mutation = mutation;
            this.fitness = fitness;
            this.protein_name = protein_name;
        }

        @Override
        public void run() {
            Bytes data = new Bytes(this.text);

            try {
                this.result = runEA(data, this.ea_iters, this.ea_k, this.mutation, this.fitness);
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                completed = true;
            }
        }

        @Override
        public int compareTo(EA_thread_job other) {
            return Integer.compare(this.seq, other.seq);
        }

        public void setFuture(Future<?> future) {
            this.future = future;
        }

        public void futureGet() throws ExecutionException, InterruptedException {
            future.get();
        }

        public String getProtein_name() {
            return protein_name;
        }

        public EA.Result get_result() {
            return result;
        }
    }

    private static EA.Result runEA(Bytes input_text, int ea_iters, Callable<Integer> ea_k,
                                   Class<? extends Mutation<Byte>> mutation_function_class,
                                   Class<? extends FitnessFunction<Byte>> fitness_function_class) {
        Mutation<Byte> mutation_function;
        FitnessFunction<Byte> fitness_function;
        try {
            // mod duvals mutation also needs the text, just give all mutation access to it
            mutation_function = mutation_function_class.getDeclaredConstructor(Bytes.class).newInstance(input_text);
            fitness_function = fitness_function_class.getDeclaredConstructor(Bytes.class).newInstance(input_text);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                 NoSuchMethodException e) {
            throw new RuntimeException(e);
        }

        ArrayList<Byte> initial_ordering = AlphabetOrderingProvider.ordering_ascii(input_text);
        EA ea = new EA(mutation_function, fitness_function);

        return ea.run(ea_iters, initial_ordering, ea_k);
    }

    private void handle_result_output(String part_name, EA.Result result, FlexiDuval.Result fda_result,
                                      Integer da_result) {
        try {
            if (result != null) {
                output_file.write(String.format("#EA fitness=%s,mutation=%s,k=%s,max_iter=%d\n",
                        this.fitness_function_class.toString(), this.mutation_function_class.toString(),
                        this.ea_k_str, this.ea_iters));
                if (part_name != null) {
                    output_file.write(String.format("#Part: %s\n", part_name));
                } else {
                    output_file.write("#Whole file\n");
                }
                if (this.output_file_note != null) {
                    output_file.write(String.format("#Note: %s\n", this.output_file_note));
                }

                if (this.sparse_output_file) {
                    output_file.write("#Sparse\n");
                }
                for (EA.OverTimeData data : result.overTimeData) {
                    if (data.is_final) {
                        output_file.write(String.format("#*%d\n", data.prev_non_improved_iters));
                        if (data.fully_exhausted_search_space) {
                            output_file.write("#Search space exhausted\n");
                        }
                    } else {
                        if (data.prev_non_improved_iters != 0) {
                            output_file.write(String.format("*%d\n", data.prev_non_improved_iters));
                        }

                        String ordering_output_str;
                        if (sparse_output_file) {
                            ordering_output_str = "";
                        } else {
                            ordering_output_str = Bytes.byteToRepresentableHex(data.order);
                        }

                        output_file.write(String.format("%s:%f,factors=%d\n", ordering_output_str,
                                data.fitness.fitness, data.fitness.factoring_size));
                    }
                }

                output_file.write(String.format("Final %s:%f,factors=%d\nTotal %d steps, %dns\n",
                        Bytes.byteToRepresentableHex(result.order), result.fitness, result.factors, result.iters, result.time_ns));
            } else if (fda_result != null) {
                output_file.write("#FDA\n");

                if (part_name != null) {
                    output_file.write(String.format("#Part: %s\n", part_name));
                } else {
                    output_file.write("#Whole file\n");
                }
                if (this.output_file_note != null) {
                    output_file.write(String.format("#Note: %s\n", this.output_file_note));
                }

                output_file.write(String.format("%s / %s: %d\n", Bytes.byteToRepresentableHex(fda_result.ordering.flatten()),
                        fda_result.ordering, fda_result.factors.size()));
            } else if (da_result != null) {
                output_file.write("#DA\n");

                if (part_name != null) {
                    output_file.write(String.format("#Part: %s\n", part_name));
                } else {
                    output_file.write("#Whole file\n");
                }
                if (this.output_file_note != null) {
                    output_file.write(String.format("#Note: %s\n", this.output_file_note));
                }

                output_file.write(String.format("factors: %d\n", da_result));
            }

            output_file.flush();
        } catch (IOException e) {
            System.err.printf("Failed to write data file for %s%n", this.output_file_name);
            throw new RuntimeException(e);
        }
    }

    public void run(String[] args) {
        try {
            this.parse_commandline(args);
        } catch (MissingNeededOptionException e) {
            System.err.println("Failed to start");
            return;
        } catch (ExitOptionsException e) {
            return;
        }

        if (this.run_count) {
            if (this.fasta_data == null) {
                throw new RuntimeException();
            }

            HashMap<String, CountResult> counts = new HashMap<>();
            for (String key : fasta_data.keySet()) {
                String data = fasta_data.get(key);

                int count = count_unique_chars(data);

                counts.put(key, new CountResult(count, data.length()));
            }

            this.handle_count_output(counts);
        } else if (this.run_FDA) {
            if (this.text == null && this.fasta_data != null) {
                for (String key : fasta_data.keySet()) {
                    String data = fasta_data.get(key);

                    FlexiDuval.Result result = FlexiDuval.factor(new Bytes(data));

                    this.handle_result_output(key, null, result, null);
                }
            } else if (this.text != null) {
                FlexiDuval.Result result = FlexiDuval.factor(this.text);

                this.handle_result_output(null, null, result, null);
            } else {
                throw new RuntimeException("No input");
            }
        } else if (this.run_DA) {
            ArrayList<Byte> genome_freq_ordering = null;
            if (this.use_genome_freq) {
                HashMap<Byte, Integer> freq = new HashMap<>();
                for (String key : fasta_data.keySet()) {
                    Bytes data = new Bytes(fasta_data.get(key));

                    for (Byte b : data) {
                        if (!freq.containsKey(b)) {
                            freq.put(b, 0);
                        }
                        freq.put(b, freq.get(b) + 1);
                    }
                }

                genome_freq_ordering = AlphabetOrderingProvider.ordering_freq(freq, this.reverse_freq);
            }

            for (String key : fasta_data.keySet()) {
                Bytes data = new Bytes(fasta_data.get(key));

                ArrayList<Byte> initial_ordering;
                if (this.use_protein_freq) {
                    HashMap<Byte, Integer> freq = new HashMap<>();

                    for (Byte b : data) {
                        if (!freq.containsKey(b)) {
                            freq.put(b, 0);
                        }
                        freq.put(b, freq.get(b) + 1);
                    }

                    initial_ordering = AlphabetOrderingProvider.ordering_freq(freq, this.reverse_freq);
                } else if (this.use_genome_freq) {
                    initial_ordering = genome_freq_ordering;
                } else {
                    initial_ordering = AlphabetOrderingProvider.ordering_ascii(data);
                }
                ArrayList<Bytes> result = (new Duval()).factor(initial_ordering, data);

                this.handle_result_output(key, null, null, result.size());
            }
        } else {
            if (this.text == null && this.fasta_data != null) {
                PriorityQueue<EA_thread_job> ea_thread_jobs = new PriorityQueue<>();
                ThreadPoolExecutor ea_fasta_pool =
                        (ThreadPoolExecutor) Executors.newFixedThreadPool(this.max_fasta_threads);
                int seq = 0;
                for (String key : fasta_data.keySet()) {
                    EA_thread_job job = new EA_thread_job(new Bytes(fasta_data.get(key)), seq, this.ea_iters,
                            this.ea_k, this.mutation_function_class, this.fitness_function_class, key);
                    seq += 1;

                    job.setFuture(ea_fasta_pool.submit(job));
                    ea_thread_jobs.add(job);
                }
                System.err.printf("%d jobs submitted%n", seq);

                while (!ea_thread_jobs.isEmpty()) {
                    assert ea_thread_jobs.peek() != null;
                    try {
                        ea_thread_jobs.peek().futureGet();
                    } catch (ExecutionException | InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    assert ea_thread_jobs.peek() != null;
                    if (ea_thread_jobs.peek().completed) {
                        EA_thread_job job = ea_thread_jobs.remove();

                        this.handle_result_output(job.getProtein_name(), job.get_result(), null, null);
                    }
                }
                ea_fasta_pool.shutdownNow();
                System.gc();
            } else if (this.text != null) {
                EA.Result result = runEA(this.text, this.ea_iters, this.ea_k, this.mutation_function_class,
                        this.fitness_function_class);
                this.handle_result_output(null, result, null, null);
            } else {
                throw new RuntimeException("No input");
            }
        }

        try {
            output_file.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private int count_unique_chars(String data) {
        HashSet<Character> chars = new HashSet<>();

        for (char c : data.toCharArray()) {
            if (chars.contains(c)) {
                continue;
            }
            chars.add(c);
        }

        return chars.size();
    }

    private void handle_count_output(HashMap<String, CountResult> counts) {
        for (String key : counts.keySet()) {
            try {
                output_file.write(String.format("%s:%d,len=%d\n", key, counts.get(key).count, counts.get(key).length));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private static class MissingNeededOptionException extends Exception {}
    private static class ExitOptionsException extends Exception {}

    private void parse_commandline(String[] args) throws MissingNeededOptionException, ExitOptionsException {
        Options options = new Options();
        options.addOption(new Option("h", "help", false, "Show this help"));
        options.addOption(new Option("k", true, "The k number of mutations per function evaluation, 1/3/p (Poisson), default 1"));
        options.addOption(new Option("fitness", true, "The fitness function to use, MaxMinDiff/Stdev/MinFactor"));
        options.addOption(new Option("mutation", true, "The mutation function to use, Swap/Insert/Scramble/ModDuvals"));
        options.addOption(new Option("fasta", false, "Treat the input file as a FASTA and run for each sequence in the genome data"));
        options.addOption(new Option("seed", true, "Set the random seed"));
        options.addOption(new Option("input", true, "The input file path"));
        options.addOption(new Option("output", true, "The output file path, gz compressed"));
        options.addOption(new Option("duval", false, "Run Duvals without the EA"));
        options.addOption(new Option("fda", false, "Run FDA without the EA"));
        options.addOption(new Option("protein_freq", false, "Use the protein freq as the ordering for Duvals (needs -duval, -fasta)"));
        options.addOption(new Option("genome_freq", false, "Use the genome freq as the ordering for Duvals (needs -duval, -fasta)"));
        options.addOption(new Option("reverse_freq", false, "Reverse the freq used for the protein_freq and genome_freq orders"));
        options.addOption(new Option("iters", true, String.format("The maximum number of function evaluations for the EA (default %d)", ea_iters)));
        options.addOption(new Option("note", true, "Add a note to the output file"));
        options.addOption(new Option("threads", true, "Number of threads to use for FASTA files (needs -fasta), default 1"));
        options.addOption(new Option("sparse", false, "Only include periodic ordering in the output file to save space"));
        options.addOption(new Option("count", false, "Count the number of unique characters in the FASTA sequence instead of running the EA (needs -fasta)"));

        CommandLineParser parser = new DefaultParser();
        CommandLine cmd;
        try {
            cmd = parser.parse(options, args);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }

        if (cmd.hasOption("h")) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("LyndonFactorExperiments", options);
            throw new ExitOptionsException();
        }

        if (cmd.hasOption("input")) {
            if (cmd.hasOption("fasta")) {
                try {
                    String input_path = cmd.getOptionValue("input");
                    if (input_path.endsWith(".gz")) {
                        GZIPInputStream gzip;
                        try {
                            gzip = new GZIPInputStream(new FileInputStream(input_path));
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                        BufferedReader reader = new BufferedReader(new InputStreamReader(gzip));
                        this.fasta_data = FastaHelper.fastaToMap(reader);
                    } else {
                        this.fasta_data = FastaHelper.fastaToMap(cmd.getOptionValue("input"));
                    }
                } catch (FileNotFoundException e) {
                    throw new RuntimeException(e);
                }
            } else {
                try {
                    this.text = new Bytes(Files.readAllBytes(Path.of(cmd.getOptionValue("input"))));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        } else {
            System.err.println("Missing input file");
            throw new MissingNeededOptionException();
        }

        if (cmd.hasOption("output")) {
            this.output_file_name = cmd.getOptionValue("output");
            try {
                GZIPOutputStream os = new GZIPOutputStream(new FileOutputStream(Path.of(this.output_file_name).toFile()));
                this.output_file = new BufferedWriter(new OutputStreamWriter(os));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        } else {
            System.err.println("Missing output file");
            throw new MissingNeededOptionException();
        }

        if (cmd.hasOption("iters")) {
            this.ea_iters = Integer.parseInt(cmd.getOptionValue("iters"));
        }

        if (cmd.hasOption("k")) {
            try {
                this.ea_k = this.k_providers.get(cmd.getOptionValue("k"));
                this.ea_k_str = cmd.getOptionValue("k");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            this.ea_k = this.k_providers.get("1");
            this.ea_k_str = "1";
        }

        if (cmd.hasOption("fitness")) {
            switch (cmd.getOptionValue("fitness")) {
                case "MaxMinDiff":
                    this.fitness_function_class = MaxMinDiffFitness.class;
                    break;
                case "Stdev":
                    this.fitness_function_class = StandardDeviationFitness.class;
                    break;
                case "MinFactor":
                    this.fitness_function_class = MinFactorFitness.class;
                    break;
                default:
                    System.err.println("Invalid fitness");
                    throw new RuntimeException();
            }
        }

        if (cmd.hasOption("mutation")) {
            switch (cmd.getOptionValue("mutation")) {
                case "Swap":
                    this.mutation_function_class = SwapMutation.class;
                    break;
                case "Insert":
                    this.mutation_function_class = InsertionMutation.class;
                    break;
                case "Scramble":
                    this.mutation_function_class = ScrambleMutation.class;
                    break;
                case "ModDuvals":
                    this.mutation_function_class = ModifiedDuvalsMutation.class;
                    break;
                default:
                    System.err.println("Invalid mutation");
                    throw new RuntimeException();
            }
        }

        if (cmd.hasOption("seed")) {
            RandomHelper.get().setSeed(Long.parseLong(cmd.getOptionValue("seed")));
        }

        this.use_protein_freq = cmd.hasOption("protein_freq");
        this.use_genome_freq = cmd.hasOption("genome_freq");
        this.reverse_freq = cmd.hasOption("reverse_freq");
        this.sparse_output_file = cmd.hasOption("sparse");

        this.run_DA = cmd.hasOption("duval");
        this.run_FDA = cmd.hasOption("fda");
        this.run_count = cmd.hasOption("count");

        if ((this.use_genome_freq || this.use_protein_freq) && (!this.run_DA || this.fasta_data == null)) {
            System.err.println("Need to set DA and FASTA data to use this option");
            throw new RuntimeException();
        }

        if (this.use_protein_freq && this.use_genome_freq) {
            System.err.println("Must not use both protein and genome freq together");
            throw new RuntimeException();
        }

        if (this.run_count && this.fasta_data == null) {
            System.err.println("Need FASTA data to use the count option");
            throw new RuntimeException();
        }

        if (cmd.hasOption("note")) {
            this.output_file_note = cmd.getOptionValue("note");
        }

        if (cmd.hasOption("threads")) {
            if (this.fasta_data == null) {
                System.err.println("Need FASTA data to use this option");
                throw new RuntimeException();
            }
            this.max_fasta_threads = Integer.parseInt(cmd.getOptionValue("threads"));
            System.err.printf("Using %d threads%n", this.max_fasta_threads);
        } else {
            this.max_fasta_threads = 1;
        }
    }

    public Main() {
        PoissonDistribution poissonDistribution = new PoissonDistribution(1);

        k_providers = new HashMap<>();
        k_providers.put("1", () -> 1);
        k_providers.put("3", () -> 3);
        k_providers.put("p", poissonDistribution::sample);
    }

    public static void main(String[] args) {
        (new Main()).run(args);
    }
}
