# RDF Scala

[Read the guides](https://moonrockz.github.io/rdf-scala/)

Construct immutable RDF datasets and query them on the JVM, Scala.js and
Scala Native. [Trace a publishing dependency](docs/account.md) to see how
two different concepts can both be called “Account”.

| Module | Targets | Purpose |
| --- | --- | --- |
| `rdf-core` | JVM, JS, Native | Terms, triples, graphs, quads, datasets and the `GraphSource` read interface |
| `rdf-query` | JVM, JS, Native | Pattern matching, single-value lookups and incoming dependency traversal |
| `rdf-rdf4j` | JVM | Convert between portable datasets and RDF4J statements |

## Build and verify

From the repository root, run the following with a JDK, sbt 2, Node.js and
a Scala Native toolchain with clang. The first run downloads dependencies.

```sh
sbt "checkDependencies;test;makePom"
sbt laikaSite
```

Open `target/docs/site/index.html` for the Laika site. Edit Markdown under
[docs](docs/README.md). Laika runs in the build and stays out of library dependencies.

## Dependency boundary

Use `kyo("kyo-data")` for `Result` and `Maybe`. Keep the effect runtime in
optional adapters. Declare each Kyo module through the `kyo` helper so the
generated Maven POM excludes every artifact in `org.openjdk.jmh`.
The build also excludes that group during local resolution. In Kyo
1.0.0-RC7 the JVM kernel declares JMH at compile scope. The data module
alone did not pull it in.

When upgrading Kyo, check both the resolved dependencies and the generated
POMs. If a dependency embeds JMH classes, replace that dependency or use a
corrected version. A Maven exclusion cannot remove classes inside a JAR.
