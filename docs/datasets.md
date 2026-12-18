# Choose a graph and exchange data

When data comes from two sources, preserve which graph each statement
belongs to. A dataset always contains a default graph. Each named graph
uses an IRI or blank node as its name.

## Read a snapshot

Use `GraphSource.graph` to select `GraphName.Default` or
`GraphName.Named(resource)`. A missing name returns an empty `Maybe`.
A present graph can contain zero triples. Updating a `Dataset` produces a
new value, so the previous snapshot remains available. Enumerating quads
alone cannot represent an empty named graph.

## Preserve identity

- Keep the exact IRI spelling. The parser checks the scheme, forbidden
  characters and percent escapes. It does not implement full IRI validation.
- Allocate one `BlankScope` for each independent input. Reusing a label
  within the scope returns an equal node. Reusing it in another scope
  produces a distinct node.
- Use `Literal.text`, `Literal.typed` or `Literal.tagged`. Tags undergo a
  basic syntax check and ASCII case normalization. Typed literals preserve
  the original spelling, so integers written as `01` and `1` remain distinct.

See [RDF 1.1 Concepts](https://www.w3.org/TR/rdf11-concepts/) for the
underlying identity rules. Graph equality compares stored triples directly.
It does not attempt blank node isomorphism.

## Exchange statements on the JVM

Pass an RDF4J model to `moonrockz.rdf.rdf4j.Rdf4j.fromStatements` once
per independent input. Each call creates a new blank node scope. Contexts
become graph names. An unsupported term produces a mapping error.

`Rdf4j.toModel` creates a fresh RDF4J model. An empty named graph produces
`MappingError.EmptyNamedGraph` because a stream of statements cannot
preserve its existence. The application owns parsing and resource cleanup.
This adapter adds no parser to the portable modules.
