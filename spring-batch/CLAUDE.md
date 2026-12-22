# spring-batch

Classic Spring Batch use case: CSV processing with a chunk-oriented step. No external services:
H2 in-memory holds both the batch metadata and the application data.

- **Job:** `employeeSalaryJob` reads `employees.csv`, processes each record, writes to H2.
- **Reader:** `FlatFileItemReader<EmployeeSalaryInput>`, skips the header line.
- **Processor:** `EmployeeSalaryProcessor` adds 10% to the salary and uppercases the department.
- **Writer:** `RepositoryItemWriter<EmployeeSalary>` persists through `EmployeeSalaryRepository`.
- **Configuration:** `BatchConfiguration` defines the Job, Step, reader, processor and writer beans.

`java -jar target/spring-batch-1.0-exec.jar` starts the app, runs `employeeSalaryJob` once and exits. The empty
`spring.batch.job.name` in `application.properties` does not turn auto-launch off: Boot still runs the only job.
H2 has `runtime` scope.

## Pitfalls

- Use `spring-boot-starter-batch-jdbc`, not `spring-boot-starter-batch`: Spring Boot 4 split the starter.
  The test starter is `spring-boot-starter-batch-jdbc-test`.
- **Do not use `@EnableBatchProcessing`**: it switches off Spring Boot's batch auto-configuration (enforced by `architecture-tests`).
- Item classes moved to `org.springframework.batch.infrastructure.item.*` (from `org.springframework.batch.item.*`). Old imports do not compile.
- Chunk API: `.chunk(size).transactionManager(txManager)`, not `.chunk(size, txManager)`.
- `FlatFileItemReaderBuilder.build()` throws checked exceptions.
- The job also runs on every normal start (see above); `spring.batch.job.enabled=false` is what turns that off.
  Tests launch the job through `JobLauncherTestUtils`, with `@SpringBatchTest` + `@SpringBootTest`.
