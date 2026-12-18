# Trace a publishing dependency

A bank account and a user account can have the same label. A product owner
wants to know which requirements depend on the user account. Use the full
IRI as the starting point.

## Build the graph

In a Scala 3 project with `rdf-query`, construct two distinct resources.
The helper below assumes known example identifiers. For external input,
handle the failure from `Iri.parse` before creating a triple.

```scala
import moonrockz.rdf.*
import moonrockz.rdf.query.*

def iri(s: String): Iri = Iri.parse(s).getOrElse(sys.error(s))
val account = iri("urn:mc:vocab#Account")
val bank = iri("urn:bank:Account")
val publish = iri("urn:demo:publish")
val editor = iri("urn:demo:editor")
val depends = iri("https://moonrockz.github.io/mission-control#depends-on")
val label = iri("http://www.w3.org/2000/01/rdf-schema#label")

val graph = Graph(Set(
  Triple(account, label, Literal.text("Account")),
  Triple(bank, label, Literal.text("Account")),
  Triple(publish, depends, account),
  Triple(editor, depends, publish)
))
```

## Follow incoming relationships

Continue in the same scope. Each step follows the selected predicate
from an object back to the resource that depends on it.

```scala
val query = TripleQuery.inMemory(graph)
assert(query.dependents(account, depends) == Set(publish, editor))
assert(query.dependents(bank, depends).isEmpty)
```

The editor depends on publishing, so it appears in the result even though
it has no direct link to the user account. Cycles terminate without adding
the starting resource. These results describe explicit relationships.
They cannot predict whether a policy change would block the editor.

## Ask for one value

`singleObject(account, label)` returns a Kyo `Result` containing a `Maybe`.
One value gives a match, no value gives an empty result inside success,
and multiple values give `QueryError.MultipleObjects`. Use
`matching(Pattern())` to get the full set of triples instead.

Next, [choose a graph and exchange data](datasets.md).
