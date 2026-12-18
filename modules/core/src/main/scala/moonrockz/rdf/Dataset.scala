package moonrockz.rdf

import kyo.Maybe

final case class Triple(subject: Resource, predicate: Iri, obj: Term)

enum GraphName:
  case Default
  case Named(name: Resource)

final case class Quad(triple: Triple, graph: GraphName = GraphName.Default)

final case class Graph(triples: Set[Triple] = Set.empty):
  def add(triple: Triple): Graph = Graph(triples + triple)
  def remove(triple: Triple): Graph = Graph(triples - triple)

/** Read one graph from a snapshot. An absent graph differs from an empty graph. */
trait GraphSource:
  def graph(name: GraphName): Maybe[Graph]

/** An immutable snapshot. Blank nodes may be shared between graphs in the dataset. */
final case class Dataset(
    default: Graph = Graph(),
    named: Map[Resource, Graph] = Map.empty
) extends GraphSource:
  def graph(name: GraphName): Maybe[Graph] = name match
    case GraphName.Default    => Maybe(default)
    case GraphName.Named(key) => Maybe.fromOption(named.get(key))

  def updated(name: GraphName, value: Graph): Dataset = name match
    case GraphName.Default    => copy(default = value)
    case GraphName.Named(key) => copy(named = named.updated(key, value))

  def add(quad: Quad): Dataset =
    updated(quad.graph, graph(quad.graph).getOrElse(Graph()).add(quad.triple))

  def quads: Set[Quad] =
    default.triples.map(Quad(_)) ++ named.iterator.flatMap { (key, graph) =>
      graph.triples.iterator.map(Quad(_, GraphName.Named(key)))
    }
