# RDF Scala

Use the same RDF values on the JVM, Scala.js and Scala Native. The library
keeps resource identity independent of storage and lets you supply a
query implementation for each graph.

## Where to start

- [Trace a publishing dependency](account.md) when two concepts share a label.
- [Choose a graph and exchange data](datasets.md) when importing RDF4J statements.

## Choose the modules

| Module | What it supplies | Platforms |
| --- | --- | --- |
| `rdf-core` | Terms, triples, quads, graph snapshots and datasets | JVM, JS, Native |
| `rdf-query` | In-memory matching, uniqueness checks and traversal | JVM, JS, Native |
| `rdf-rdf4j` | Interoperability with RDF4J models | JVM |

Build from the source checkout. Run `sbt test` to exercise the shared
laws and the JVM adapter. The first build needs a network connection for
dependencies. JS tests use Node.js and Native tests need clang.
