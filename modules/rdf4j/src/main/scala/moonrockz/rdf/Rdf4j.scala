package moonrockz.rdf.rdf4j

import kyo.Result
import moonrockz.rdf.*
import org.eclipse.rdf4j.model.{BNode, IRI, Literal as JLiteral, Model, Resource as JResource,
  Statement, Value}
import org.eclipse.rdf4j.model.impl.{LinkedHashModel, SimpleValueFactory}
import scala.jdk.CollectionConverters.*

enum MappingError:
  case UnsupportedTerm(value: String)
  case EmptyNamedGraph(name: Resource)

/** Convert one RDF4J dataset at a time. The caller retains ownership of parser inputs. */
object Rdf4j:
  type ReadError = TermError | MappingError

  def fromStatements(source: java.lang.Iterable[Statement]): Result[ReadError, Dataset] =
    val scope = new BlankScope

    def resource(r: JResource): Result[ReadError, Resource] = r match
      case i: IRI   => Iri.parse(i.stringValue)
      case b: BNode => Result.succeed(scope.node(b.getID))
      case other    => Result.fail(MappingError.UnsupportedTerm(other.stringValue))

    def term(v: Value): Result[ReadError, Term] = v match
      case r: JResource => resource(r)
      case l: JLiteral if l.getLanguage.isPresent =>
        Literal.tagged(l.getLabel, l.getLanguage.get)
      case l: JLiteral =>
        Iri.parse(l.getDatatype.stringValue).flatMap(Literal.typed(l.getLabel, _))
      case other => Result.fail(MappingError.UnsupportedTerm(other.stringValue))

    def graph(s: Statement): Result[ReadError, GraphName] = Option(s.getContext) match
      case None       => Result.succeed(GraphName.Default)
      case Some(name) => resource(name).map(GraphName.Named(_))

    source.iterator.asScala.foldLeft[Result[ReadError, Dataset]](Result.succeed(Dataset())) {
      (result, s) =>
        for
          data <- result
          subject <- resource(s.getSubject)
          predicate <- Iri.parse(s.getPredicate.stringValue)
          obj <- term(s.getObject)
          context <- graph(s)
        yield data.add(Quad(Triple(subject, predicate, obj), context))
    }

  /** Return a fresh model, allocating distinct IDs even when scopes reuse a label. */
  def toModel(data: Dataset): Result[MappingError, Model] =
    data.named.find(_._2.triples.isEmpty) match
      case Some((name, _)) => Result.fail(MappingError.EmptyNamedGraph(name))
      case None =>
        val factory = SimpleValueFactory.getInstance()
        val nodes = scala.collection.mutable.Map.empty[BlankNode, BNode]
        def resource(r: Resource): JResource = r match
          case i: Iri       => factory.createIRI(i.value)
          case b: BlankNode => nodes.getOrElseUpdate(b, factory.createBNode())
        def term(t: Term): Value = t match
          case r: Resource => resource(r)
          case l: Literal =>
            l.language.fold(factory.createLiteral(l.lexical, factory.createIRI(l.datatype.value)))(
              tag => factory.createLiteral(l.lexical, tag)
            )
        val model = new LinkedHashModel()
        data.quads.foreach { q =>
          val t = q.triple
          val s = resource(t.subject)
          val p = factory.createIRI(t.predicate.value)
          val o = term(t.obj)
          q.graph match
            case GraphName.Default     => model.add(s, p, o)
            case GraphName.Named(name) => model.add(s, p, o, resource(name))
        }
        Result.succeed(model)
