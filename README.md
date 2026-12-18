# ollamaclient

A small, type-safe Java client for the [Ollama](https://ollama.com) HTTP API.

- **Java 21+.** It's compiled against the Java 21 API. The JDK's own `java.net.http.HttpClient` does everything needed, so nothing newer is required.
- **One runtime dependency:** `slf4j-api`. JSON is handled by a small internal parser rather than Jackson or Gson, so it can't conflict with the JSON library your application uses.
- **Hard to misuse.** Required values are constructor arguments, values are microtypes (`ModelName`, `Prompt`), and invalid settings fail when you build the request, not when the server responds.
- **Aware of Ollama versions.** Responses from old and new Ollama versions are both read. Requests that use a feature the server's version doesn't have are refused, instead of being silently ignored.

## Usage

```java
OllamaClient ollama = OllamaClient.create(); // http://localhost:11434

GenerateRequest request = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Why is the sky blue?"))
        .build();

GenerateResponse response = ollama.generate(request).join();
System.out.println(response.response());
```

### Configuring the client

Every setting has a default. Override only what you need:

```java
OllamaClient ollama = OllamaClient.builder()
        .withHost("ollama.internal")                  // default: localhost (no scheme, no port)
        .withPort(9993)                               // default: 11434
        .withSsl(true)                                // default: false
        .withSslContext(myCorporateSslContext)        // optional, needs withSsl(true)
        .withConnectTimeout(Duration.ofSeconds(5))    // default: 10 seconds
        .withResponseTimeout(Duration.ofMinutes(10))  // default: 10 minutes
        .withServerVersion(ServerVersion.detect())    // default: ServerVersion.assumeLatest()
        .build();
```

Create the client once and share it. It is thread-safe and reuses connections.

### Everything a request can contain

```java
GenerateRequest request = GenerateRequest.builder(ModelName.of("llava"), Prompt.of("What is in this picture?"))
        .withImage(Image.fromPath(Path.of("cat.jpg")))       // or Image.fromBytes(...), Image.fromBase64(...)
        .withSystemPrompt("You are a terse assistant")
        .withThinking(Thinking.DISABLED)                     // ENABLED, DISABLED, LOW, MEDIUM, HIGH
        .withFormat(Format.json())                           // or Format.schema("{...json schema...}")
        .withKeepAlive(KeepAlive.of(Duration.ofMinutes(30))) // or KeepAlive.FOREVER, KeepAlive.UNLOAD_IMMEDIATELY
        .withSuffix("...")                                   // fill-in-the-middle completion
        .withRaw(false)                                      // true: skip the model's prompt template
        .withOptions(ModelOptions.builder()
                .withTemperature(0.2)
                .withSeed(42)
                .withContextLength(8192)                     // num_ctx
                .withMaxTokens(256)                          // num_predict
                .withStopSequence("\n\n")
                .build())
        .build();
```

Anything you don't set is left out of the request, so Ollama or the model applies its own default.

### Streaming

Use `generateStreaming` to receive the text as it is generated. The future completes with the whole response: all the text joined together, plus the final statistics.

```java
GenerateResponse response = ollama.generateStreaming(request, chunk -> System.out.print(chunk.response()))
        .join();
```

Streaming is chosen by calling a different method, not by a flag on the request. So you can't ask for a stream and then forget to handle the chunks.

### The response

`GenerateResponse` contains everything Ollama returns:

| Accessor       | Type                     | Notes                                                                             |
|----------------|--------------------------|-----------------------------------------------------------------------------------|
| `model()`      | `ModelName`              |                                                                                   |
| `createdAt()`  | `Instant`                |                                                                                   |
| `response()`   | `String`                 | The generated text                                                                |
| `thinking()`   | `Optional<String>`       | From thinking models (Ollama 0.9.0+)                                              |
| `doneReason()` | `Optional<DoneReason>`   | `STOP`, `LENGTH`, `LOAD`, `UNLOAD`, or `UNKNOWN` for reasons added later. Empty on very old servers |
| `context()`    | `List<Integer>`          | Deprecated by Ollama; empty if not sent                                           |
| `statistics()` | `GenerateStatistics`     | Durations and token counts, each optional                                         |
| `rawJson()`    | `String`                 | The response exactly as sent, for fields added in newer versions of Ollama        |

### Errors

Every call returns a `CompletableFuture`. On failure the future fails with a subclass of `OllamaException` (all unchecked), so `join()` throws a `CompletionException` with that exception as its cause:

| Exception                     | When                                                                                   |
|-------------------------------|----------------------------------------------------------------------------------------|
| `ModelNotFoundException`      | The model isn't on the server (`ollama pull` it first)                                  |
| `OllamaApiException`          | Ollama returned an error, either as an HTTP status or part way through a stream. Has `httpStatus()` and `errorMessage()` |
| `OllamaConnectionException`   | Ollama couldn't be reached, or the connection dropped                                   |
| `OllamaTimeoutException`      | The connect or response timeout was exceeded                                            |
| `UnsupportedFeatureException` | The request uses a feature the server's Ollama version lacks. The request wasn't sent    |
| `InvalidResponseException`    | The response couldn't be understood                                                     |

Mistakes made while building a request, such as a blank prompt, `temperature(-1)`, or a host with `https://` in it, throw `IllegalArgumentException` immediately.

### Ollama versions

Older Ollama servers silently ignore request fields they don't know. For example, `withThinking(...)` (the `think` field) on a server before 0.9.0 has no effect, and the model's thinking ends up mixed into its answer. To catch this, tell the client which version to expect:

```java
.withServerVersion(ServerVersion.assumeLatest())                         // default: allow everything, never ask
.withServerVersion(ServerVersion.assume(OllamaVersion.parse("0.5.7")))   // you know the version
.withServerVersion(ServerVersion.detect())                               // ask GET /api/version once, then remember it
```

Features checked so far:

| Feature                           | Requires |
|-----------------------------------|----------|
| `withThinking(...)`               | 0.9.0    |
| `withFormat(Format.schema(...))`  | 0.5.0    |

To support another version-specific feature, add it to `GenerateFeatures`. Responses are read leniently in both directions: fields older versions don't send become empty `Optional`s, and fields newer versions add are ignored but kept in `rawJson()`. Test fixtures for each version shape are in `src/test/resources/ollama/generate/`.

You can also ask the server directly: `ollama.version().join()`.

## Design: why a client and a request, rather than one fluent chain?

There are two objects because the settings have two different lifetimes:

- **Where Ollama is and how to reach it** (host, port, SSL, timeouts, server version) rarely changes. It belongs in `OllamaClient`, which holds the connection pool and should be built once and shared.
- **What to ask** (model, prompt, images, thinking, format) changes on every call. It belongs in a `GenerateRequest`.

If everything were in one chain on the client, a shared client would carry per-call state like the last prompt. That isn't thread-safe and is easy to get wrong. Also, the model and prompt can't have sensible defaults, so they are required arguments to `GenerateRequest.builder(model, prompt)`. Forgetting one is a compile error, and swapping them is too, because they are different types.

## Building

```bash
scripts/build.sh    # compile, test, package
scripts/test.sh     # just the tests (e.g. scripts/test.sh -Dtest=GenerateStreamingTest)
scripts/install.sh  # install into ~/.m2 for use by other local projects
```

The tests are mostly black-box tests against WireMock, which pretends to be an Ollama server. They cover each response shape from old, current and future Ollama versions, streaming, errors, timeouts, connection failures, HTTPS and version checks.

## Not yet supported

Other endpoints, such as `/api/chat`, `/api/embed`, `/api/tags`, `/api/pull` and `/api/show`. They would fit the same pattern: a feature package with request and response types, plus mapping code in `internal`.
