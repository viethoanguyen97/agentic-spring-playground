# spring-graphql

**A simple application with SpringBoot and GraphQL.**

Testing the application:
- Running the Spring Boot application.
- Open localhost:9001/graphiql.
- These are some queries you could try on GraphiQL screen.
     
```
query {
    recentPosts(count: 100, offset:0) {
        id, title, text, category, authorId
    }
}
```

```
mutation {
    writePost(title:"title test", text: "text", category: "category", author: "newAuthor") {
        id
    }
}
```

```
mutation {
    createVehicle(type: "car", modelCode: "XYZ0192", brandName: "XYZ", launchDate: "2016-08-16") {
        id
    }
}
```

```
query {
    vehicles(count: 1) {
        id, type, modelCode
    }
}
```
```
query {
    vehicle(id: 1) {
        id, type, modelCode
    }
}
```

Arguments and errors:
- `recentPosts(count: Int = 10, offset: Int = 0)` and `vehicles(count: Int = 10)`: leaving an argument out, or passing `null`, uses the default.
- `count` must be between 0 and 100, `offset` at least 0. `vehicle` requires `id`. `launchDate` is optional and must be `yyyy-MM-dd`.
- Bad input returns a `BAD_REQUEST` error with the argument name in the message and in `extensions.argument`. Any other failure returns an opaque `INTERNAL_ERROR`; the details are only in the server log.
