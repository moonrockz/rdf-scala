package moonrockz.rdf.query

import kyo.{Maybe, Result}
import moonrockz.rdf.*
import scala.annotation.tailrec

/** Unspecified positions match any term allowed in that position. */
final case class Pattern(
    subject: Maybe[Resource] = Maybe.empty,
    predicate: Maybe[Iri] = Maybe.empty,
    obj: Maybe[Term] = Maybe.empty
):
  def accepts(t: Triple): Boolean =
    subject.fold(true)(_ == t.subject) &&
      predicate.fold(true)(_ == t.predicate) &&
      obj.fold(true)(_ == t.obj)

enum QueryError:
  case MultipleObjects(subject: Resource, predicate: Iri)

/** Query a single fixed graph. Backends choose how to implement matching. */
trait TripleQuery:
  def matching(pattern: Pattern): Set[Triple]

  final def singleObject(subject: Resource, predicate: Iri): Result[QueryError, Maybe[Term]] =
    val rows = matching(Pattern(Maybe(subject), Maybe(predicate)))
    if rows.size > 1 then Result.fail(QueryError.MultipleObjects(subject, predicate))
    else Result.succeed(Maybe.fromOption(rows.headOption.map(_.obj)))

  /** Follow incoming edges until no new resource remains. Exclude the start on cycles. */
  final def dependents(start: Resource, predicate: Iri): Set[Resource] =
    @tailrec
    def loop(frontier: Set[Resource], seen: Set[Resource]): Set[Resource] =
      if frontier.isEmpty then seen - start
      else
        val next = frontier.flatMap { node =>
          matching(Pattern(predicate = Maybe(predicate), obj = Maybe(node))).map(_.subject)
        } -- seen
        loop(next, seen ++ next)
    loop(Set(start), Set(start))

object TripleQuery:
  def inMemory(graph: Graph): TripleQuery = new TripleQuery:
    private lazy val incoming = graph.triples.groupBy(_.obj)
    def matching(pattern: Pattern): Set[Triple] =
      val candidates = pattern.obj.fold(graph.triples)(v => incoming.getOrElse(v, Set.empty))
      candidates.filter(pattern.accepts)
