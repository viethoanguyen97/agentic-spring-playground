# spring-graphql

GraphQL API on Spring Boot's native GraphQL support. Schemas are in `src/main/resources/graphql/`:
`blog.graphqls` (Post/Author), `vehicle.graphqls` (Vehicle), `actions.graphqls`.

Resolvers are `@Controller` beans in `resolver/` using Spring's annotations:
- `@QueryMapping` for query fields, `@MutationMapping` for mutation fields
- `@SchemaMapping(typeName = "...")` for type-level field resolvers
- `@Argument` to bind GraphQL arguments to method parameters

Do not use the old graphql-java-kickstart interface style (`GraphQLQueryResolver` etc.).

GraphiQL runs at `http://localhost:9001/graphiql` when the app runs locally (`spring.graphql.graphiql.enabled=true`,
`server.port=9001` in `application.properties`; override with `--server.port=...`).

`SpringGraphQLApplicationIntegrationTest` is a full-context test over real HTTP (`@SpringBootTest` RANDOM_PORT +
`HttpGraphQlTester`) that runs every query and mutation. The blog data (`PostDao`) is in memory and shared by the
context, so blog assertions must not depend on test order.

Runs with `java -jar target/spring-graphql-1.0-exec.jar`.

## Input validation and errors

- Defaults and limits are in `resolver/QueryLimits` and must match the defaults in `actions.graphqls`
  (`count` 0..100, default 10; `offset` at least 0, default 0). Resolvers take `Integer` with Bean Validation
  (`@Min`/`@Max`) on the `@Argument` parameter; an explicit `null` counts as "left out" and gets the default.
- Bad input from the service throws `service/InvalidArgumentException` (carries the argument name). Do not use
  `IllegalArgumentException` for it.
- `configuration/GraphQlExceptionResolver` maps only `InvalidArgumentException` and `ConstraintViolationException`
  to `BAD_REQUEST` (extension `argument`). Everything else stays an opaque `INTERNAL_ERROR`, logged by Spring.
- `GraphQlInputValidationUnitTest` is a `@GraphQlTest` slice with mocked service and DAO.

Pitfall: JPA needs `spring-boot-starter-data-jpa` plus a runtime-scoped H2. Test-scoped `*-jpa-test` artifacts hide a
missing runtime auto-configuration: `@DataJpaTest` passes while the application fails to start. The same holds for
the web and GraphQL starters: keep them at compile scope.
