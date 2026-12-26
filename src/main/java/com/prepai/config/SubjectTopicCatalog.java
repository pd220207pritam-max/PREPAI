package com.prepai.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SubjectTopicCatalog {

    private static final Map<Integer, List<String>> TOPICS = new LinkedHashMap<>();

    static {
        TOPICS.put(1, List.of(
                "Collections Framework", "Streams & Lambdas", "Exception Handling",
                "Multithreading & Concurrency", "JVM & Memory Management", "Generics",
                "I/O & NIO", "Java 17+ Features"));

        TOPICS.put(2, List.of(
                "Inheritance", "Polymorphism", "Encapsulation", "Abstraction",
                "Design Patterns", "SOLID Principles", "Interfaces vs Abstract Classes",
                "Composition vs Inheritance"));

        TOPICS.put(3, List.of(
                "Arrays & Strings", "Linked Lists", "Stacks & Queues",
                "Trees & BST", "Graphs", "Hashing",
                "Heaps & Priority Queues", "Sorting & Searching"));

        TOPICS.put(4, List.of(
                "Divide & Conquer", "Dynamic Programming", "Greedy Algorithms",
                "Backtracking", "Graph Algorithms", "Time & Space Complexity",
                "Recursion", "String Algorithms"));

        TOPICS.put(5, List.of(
                "SQL Queries", "Normalization", "Transactions & ACID",
                "Indexing", "Joins", "ER Modeling",
                "NoSQL Concepts", "Concurrency Control"));

        TOPICS.put(6, List.of(
                "Process Management", "Memory Management", "CPU Scheduling",
                "Deadlocks", "File Systems", "Paging & Segmentation",
                "Synchronization", "Virtual Memory"));

        TOPICS.put(7, List.of(
                "OSI & TCP/IP Models", "HTTP & HTTPS", "DNS",
                "Routing & Switching", "Transport Layer (TCP/UDP)", "Network Security",
                "IP Addressing & Subnetting", "Socket Programming"));

        TOPICS.put(8, List.of(
                "Percentages", "Profit & Loss", "Time & Work",
                "Speed, Distance & Time", "Ratios & Proportions", "Probability",
                "Number Series", "Logical Reasoning"));
    }

    private SubjectTopicCatalog() {
    }

    public static List<String> getTopics(int categoryId) {
        return TOPICS.getOrDefault(categoryId, Collections.emptyList());
    }
}
