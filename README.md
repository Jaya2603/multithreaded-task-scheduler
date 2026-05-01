# Multithreaded Task Scheduler

An enterprise-grade, in-memory task scheduler built with Core Java. This project demonstrates advanced concurrency concepts to create a resilient, priority-based job processing system capable of handling failures gracefully through configurable retry mechanisms.

The scheduler is designed to simulate a real-world background job processor, such as one that would handle sending emails, processing payments, or running data analysis tasks, where reliability and order of execution are critical.


---

##  Key Features

-   **Concurrent Execution:** Leverages a `ThreadPoolExecutor` to process multiple tasks in parallel, maximizing CPU utilization.
-   **Priority-Based Scheduling:** Uses a `PriorityBlockingQueue` to ensure that high-priority tasks (e.g., "Payment Processing") are always executed before lower-priority tasks (e.g., "Log Archiving").
-   **Resilient Failure Handling:** Implements a robust retry mechanism for tasks that fail due to transient errors (like network issues).
-   **Exponential Backoff:** When retrying a failed task, the scheduler intelligently increases the delay between each attempt (`200ms`, `400ms`, `800ms`...) to avoid overwhelming a struggling downstream service.
-   **Thread Safety:** Employs concurrent data structures and atomic classes (`AtomicInteger`) to ensure that metrics and task states are managed safely across multiple threads without race conditions.
-   **Professional Logging:** Integrated with **SLF4J and Logback** to produce clean, color-coded, and human-readable logs, mimicking the standard in enterprise applications.
-   **Graceful Shutdown:** Ensures that the scheduler can be shut down cleanly, allowing in-flight tasks to complete before the application exits.

---

##  Tech Stack

-   **Core Java 17+** (`java.util.concurrent` package)
-   **Maven** (for build management and dependencies)
-   **SLF4J & Logback** (for enterprise-grade logging)
-   **JUnit 5** (for comprehensive unit testing)
-   **Maven Shade Plugin** (for packaging a standalone executable "Fat JAR")
-   **Jansi** (for enabling ANSI color codes in the console)

---

##  Getting Started

### Prerequisites
-   JDK 17 or higher
-   Apache Maven 3.6+

### 1. Build the Project
First, compile the code, run the unit tests, and package the application into a single executable JAR file.

```bash
# This single command does it all: cleans, tests, and packages.
mvn clean package
```
This will generate `Multithreaded_Task_Scheduler.jar` in the `target/` directory.

### 2. Run the Application
Execute the JAR file using the standard `java -jar` command.

```bash
java -jar target/Multithreaded_Task_Scheduler.jar
```

### 3. Run the Tests
To run the suite of 6 unit tests separately:

```bash
mvn test
```

---

##  Architectural Decisions

#### 1. `ThreadPoolExecutor` with a `PriorityBlockingQueue`
Instead of manually managing threads, a `ThreadPoolExecutor` was chosen as it is the standard, highly-configurable solution for managing a pool of worker threads. By providing it with a `PriorityBlockingQueue`, we delegate the complex task of "what to run next" to the executor itself, resulting in clean, efficient, and highly concurrent code.

#### 2. SLF4J over `System.out.println()`
Direct console output is inflexible and considered bad practice in production. By using SLF4J, we decouple our application's logging from the implementation. The logging format, level (INFO, ERROR), and output (console, file, etc.) can be changed entirely through the `logback.xml` configuration file without touching a single line of Java code.

#### 3. AtomicInteger for Lock-Free Metrics
For tracking statistics like `successCount` and `failCount`, `AtomicInteger` was used instead of `synchronized` blocks. This provides thread-safe increment operations without the performance overhead of traditional locking, which is crucial in a high-throughput concurrent system.

#### 4. Executable "Fat JAR"
The Maven Shade Plugin is used to package the application and all its dependencies (like SLF4J and Logback) into one self-contained JAR. This is the industry standard for deploying Java applications, as it ensures the application runs correctly on any machine with a JVM, without needing external libraries.

---

##  License
This project is licensed under the MIT License.