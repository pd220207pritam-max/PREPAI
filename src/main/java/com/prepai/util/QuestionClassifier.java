package com.prepai.util;

import com.prepai.config.SubjectTopicCatalog;
import com.prepai.model.QuestionSkillType;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class QuestionClassifier {

    private static final Pattern CALCULATION_TEXT_PATTERN = Pattern.compile(
            "\\b(percent|percentage|ratio|proportion|km/h|m/s|profit|loss|interest|probability|"
                    + "permutations?|combinations?|average|speed|distance|cistern|reservoir|pipe|"
                    + "upstream|downstream|age of|years ago|fraction|subnet|usable hosts?|cidr|"
                    + "page fault|hit ratio|turnaround|waiting time|seek time|effective access|offset|"
                    + "throughput|bandwidth|calculate|compute|how many|what is the value)\\b"
    );

    private static final Pattern CODE_SNIPPET_PATTERN = Pattern.compile(
            "(```|what is printed|what does .*\\bprints?\\b|printed to standard output|what will be the output|"
                    + "following expression|following statements|following block|following sql|"
                    + "compile-time error|returns? the value)"
    );

    private static final Pattern PROBLEM_SOLVING_PATTERN = Pattern.compile(
            "\\b(deduction|logically|conclusion|premises?|seating|cipher|encoded|sequence|"
                    + "deadlock|synchronization|scenario|architectural|tradeoff|worst-case|remedy|"
                    + "prevent|avoid|minimum number|which strategy|design pattern)\\b"
    );

    private QuestionClassifier() {
    }

    public static QuestionSkillType classifySkillType(int categoryId, String questionText, String explanation) {
        String qLower = questionText != null ? questionText.toLowerCase(Locale.ENGLISH) : "";
        String expLower = explanation != null ? explanation.toLowerCase(Locale.ENGLISH) : "";
        String combined = qLower + " " + expLower;

        if (CODE_SNIPPET_PATTERN.matcher(qLower).find() || qLower.contains("```")) {
            return QuestionSkillType.CODE_OUTPUT;
        }

        boolean hasEquation = expLower.contains("=") && (expLower.contains("/") || expLower.contains("*"));
        if (CALCULATION_TEXT_PATTERN.matcher(combined).find()
                || (categoryId == 8 && hasEquation)) {
            if (PROBLEM_SOLVING_PATTERN.matcher(qLower).find() && !hasEquation && categoryId == 8) {
                return QuestionSkillType.PROBLEM_SOLVING;
            }
            return QuestionSkillType.CALCULATION;
        }

        if (PROBLEM_SOLVING_PATTERN.matcher(combined).find()) {
            return QuestionSkillType.PROBLEM_SOLVING;
        }

        return QuestionSkillType.CONCEPTUAL;
    }

    public static String classifyTopic(int categoryId, String questionText, String explanation) {
        String combined = ((questionText != null ? questionText : "") + " "
                + (explanation != null ? explanation : "")).toLowerCase(Locale.ENGLISH);

        String matched = switch (categoryId) {
            case 1 -> matchJavaTopic(combined);
            case 2 -> matchOopTopic(combined);
            case 3 -> matchDsaTopic(combined);
            case 4 -> matchAlgorithmTopic(combined);
            case 5 -> matchDbmsTopic(combined);
            case 6 -> matchOsTopic(combined);
            case 7 -> matchNetworkTopic(combined);
            case 8 -> matchAptitudeTopic(combined);
            default -> null;
        };

        if (matched != null) {
            return matched;
        }

        List<String> catalog = SubjectTopicCatalog.getTopics(categoryId);
        for (String topic : catalog) {
            String[] words = topic.toLowerCase(Locale.ENGLISH).split("[^a-z0-9]+");
            for (String word : words) {
                if (word.length() >= 4 && combined.contains(word)) {
                    return topic;
                }
            }
        }
        return "Core Concepts";
    }

    private static String matchJavaTopic(String text) {
        if (containsAny(text, "stream", "lambda", "predicate", "functional interface")) return "Streams & Lambdas";
        if (containsAny(text, "thread", "volatile", "synchronized", "completablefuture", "forkjoin", "runnable", "virtual thread")) return "Multithreading & Concurrency";
        if (containsAny(text, "hashmap", "concurrenthashmap", "list.of", "collections framework", "arraylist", "hashcode", "equals(")) return "Collections Framework";
        if (containsAny(text, "exception", "try-with-resources", "finally", "static initializer", "runtimeexception")) return "Exception Handling";
        if (containsAny(text, "jvm", "garbage collector", "zgc", "string constant pool", "heap", "memory", "integercache")) return "JVM & Memory Management";
        if (containsAny(text, "generic")) return "Generics";
        if (containsAny(text, "nio", "file", "inputstream", "serializ")) return "I/O & NIO";
        if (containsAny(text, "sealed", "record", "java 16", "java 17", "java 21")) return "Java 17+ Features";
        return null;
    }

    private static String matchOopTopic(String text) {
        if (containsAny(text, "solid", "single responsibility", "open/closed", "liskov", "dependency inversion")) return "SOLID Principles";
        if (containsAny(text, "design pattern", "singleton", "factory", "observer", "strategy", "decorator")) return "Design Patterns";
        if (containsAny(text, "interface", "abstract class")) return "Interfaces vs Abstract Classes";
        if (containsAny(text, "composition")) return "Composition vs Inheritance";
        if (containsAny(text, "polymorph", "overrid", "overload", "dynamic dispatch")) return "Polymorphism";
        if (containsAny(text, "inherit", "superclass", "subclass")) return "Inheritance";
        if (containsAny(text, "encapsul", "access modifier", "private", "getter")) return "Encapsulation";
        if (containsAny(text, "abstract")) return "Abstraction";
        return null;
    }

    private static String matchDsaTopic(String text) {
        if (containsAny(text, "tree", "bst", "binary search tree", "avl", "trie", "inorder", "preorder")) return "Trees & BST";
        if (containsAny(text, "graph", "bfs", "dfs", "adjacency", "topological", "cycle")) return "Graphs";
        if (containsAny(text, "heap", "priority queue")) return "Heaps & Priority Queues";
        if (containsAny(text, "hash", "collision", "bucket")) return "Hashing";
        if (containsAny(text, "stack", "queue", "lifo", "fifo", "deque")) return "Stacks & Queues";
        if (containsAny(text, "linked list", "pointer", "doubly")) return "Linked Lists";
        if (containsAny(text, "sort", "quicksort", "mergesort", "binary search", "insertion sort")) return "Sorting & Searching";
        if (containsAny(text, "array", "string", "sliding window", "two pointer")) return "Arrays & Strings";
        return null;
    }

    private static String matchAlgorithmTopic(String text) {
        if (containsAny(text, "dynamic programming", "memoization", "tabulation", "knapsack", "lcs", "optimal substructure")) return "Dynamic Programming";
        if (containsAny(text, "greedy", "huffman", "kruskal", "prim", "activity selection")) return "Greedy Algorithms";
        if (containsAny(text, "backtrack", "n-queens", "branch and bound")) return "Backtracking";
        if (containsAny(text, "dijkstra", "bellman", "floyd", "shortest path", "spanning tree")) return "Graph Algorithms";
        if (containsAny(text, "divide and conquer", "master theorem", "merge sort")) return "Divide & Conquer";
        if (containsAny(text, "recurr", "recurs")) return "Recursion";
        if (containsAny(text, "kmp", "rabin-karp", "pattern matching", "substring")) return "String Algorithms";
        if (containsAny(text, "time complexity", "space complexity", "big-o", "asymptotic", "o(n")) return "Time & Space Complexity";
        return null;
    }

    private static String matchDbmsTopic(String text) {
        if (containsAny(text, "normal", "1nf", "2nf", "3nf", "bcnf", "functional dependency")) return "Normalization";
        if (containsAny(text, "acid", "transaction", "isolation", "atomicity", "durability", "rollback")) return "Transactions & ACID";
        if (containsAny(text, "deadlock", "lock", "two-phase", "serializability", "concurrency")) return "Concurrency Control";
        if (containsAny(text, "b-tree", "b+ tree", "index", "clustered")) return "Indexing";
        if (containsAny(text, "join", "inner join", "outer join", "left join")) return "Joins";
        if (containsAny(text, "nosql", "document", "cap theorem", "eventual consistency")) return "NoSQL Concepts";
        if (containsAny(text, "er model", "entity", "cardinality", "weak entity", "foreign key")) return "ER Modeling";
        if (containsAny(text, "select", "sql", "group by", "having", "where", "aggregate")) return "SQL Queries";
        return null;
    }

    private static String matchOsTopic(String text) {
        if (containsAny(text, "deadlock", "banker", "coffman", "circular wait")) return "Deadlocks";
        if (containsAny(text, "scheduling", "round robin", "sjf", "fcfs", "convoy", "turnaround")) return "CPU Scheduling";
        if (containsAny(text, "virtual memory", "page fault", "thrashing", "tlb", "working set")) return "Virtual Memory";
        if (containsAny(text, "paging", "segmentation", "page table", "fragmentation")) return "Paging & Segmentation";
        if (containsAny(text, "semaphore", "mutex", "critical section", "producer-consumer", "race condition")) return "Synchronization";
        if (containsAny(text, "inode", "file system", "directory", "disk", "allocation")) return "File Systems";
        if (containsAny(text, "process", "pcb", "context switch", "fork", "zombie", "orphan")) return "Process Management";
        if (containsAny(text, "memory")) return "Memory Management";
        return null;
    }

    private static String matchNetworkTopic(String text) {
        if (containsAny(text, "subnet", "cidr", "ip address", "ipv4", "ipv6", "netmask", "arp", "dhcp")) return "IP Addressing & Subnetting";
        if (containsAny(text, "http", "https", "rest", "status code", "tls", "ssl")) return "HTTP & HTTPS";
        if (containsAny(text, "dns", "domain name")) return "DNS";
        if (containsAny(text, "tcp", "udp", "three-way handshake", "congestion", "flow control", "transport")) return "Transport Layer (TCP/UDP)";
        if (containsAny(text, "routing", "bgp", "ospf", "switch", "vlan", "mac address", "nat")) return "Routing & Switching";
        if (containsAny(text, "firewall", "encrypt", "certificate", "attack", "security", "ssh")) return "Network Security";
        if (containsAny(text, "socket", "bind", "listen", "accept")) return "Socket Programming";
        if (containsAny(text, "osi", "tcp/ip", "layer")) return "OSI & TCP/IP Models";
        return null;
    }

    private static String matchAptitudeTopic(String text) {
        if (containsAny(text, "profit", "loss", "cost price", "selling price", "marked price", "discount", "false weight")) return "Profit & Loss";
        if (containsAny(text, "percent", "percentage", "compound interest", "simple interest", "principal")) return "Percentages";
        if (containsAny(text, "worker", "days", "pipe", "cistern", "reservoir", "tap", "leak", "efficient")) return "Time & Work";
        if (containsAny(text, "speed", "train", "motorboat", "upstream", "downstream", "km/h", "m/s", "kilometer", "distance")) return "Speed, Distance & Time";
        if (containsAny(text, "ratio", "mixture", "milk and water", "proportion", "age")) return "Ratios & Proportions";
        if (containsAny(text, "probabilit", "die", "dice", "cards", "aces", "marbles", "permutations")) return "Probability";
        if (containsAny(text, "sequence", "series", "missing number")) return "Number Series";
        if (containsAny(text, "conclusion", "statements", "premises", "seating", "cipher", "coded", "clock")) return "Logical Reasoning";
        return null;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
