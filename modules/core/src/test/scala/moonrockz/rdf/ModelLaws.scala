package moonrockz.rdf

import org.scalacheck.{Gen, Properties}
import org.scalacheck.Prop.forAll

object ModelLaws extends Properties("RDF values"):
  private def iri(s: String) = Iri.parse(s).getOrElse(sys.error(s))
  private val label = iri("http://www.w3.org/2000/01/rdf-schema#label")
  private val account = iri("urn:mc:vocab#Account")
  private val bank = iri("urn:bank:Account")

  property("absolute IRI spelling is preserved") =
    iri("https://example.org/é") != iri("https://example.org/%C3%A9") &&
      List("", "relative", "1:abc", "urn:x y", "urn:x%0", "urn:x\\y").forall(Iri.parse(_).isFailure)

  property("literal identity preserves lexical form and datatype") =
    val integer = iri("http://www.w3.org/2001/XMLSchema#integer")
    Literal.typed("01", integer) != Literal.typed("1", integer) &&
      Literal.typed("1", integer) != Literal.typed("1", Iri.string) &&
      Literal.typed("1", Iri.string).contains(Literal.text("1")) &&
      Literal.typed("1", Iri.langString).isFailure

  property("language tags are case insensitive") =
    Literal.tagged("Account", "EN-us").isSuccess &&
      Literal.tagged("Account", "EN-us") == Literal.tagged("Account", "en-US") &&
      Literal.tagged("Account", "en") != Literal.tagged("Account", "de") &&
      List("", "-de", "en_", "fr--FR").forall(Literal.tagged("", _).isFailure)

  property("blank labels identify a node only in the same scope") = forAll(Gen.identifier) { key =>
    val scope = new BlankScope
    scope.node(key) == scope.node(key) && scope.node(key) != (new BlankScope).node(key)
  }

  property("insertion is idempotent, removal preserves the input") = forAll { (name: String) =>
    val t = Triple(account, label, Literal.text(name))
    val before = Graph(Set(t.copy(subject = bank)))
    val after = before.add(t)
    after.add(t) == after && after.remove(t) == before && before.triples.size == 1
  }

  property("empty named graphs and missing graphs are different") =
    val source: GraphSource = Dataset(named = Map(bank -> Graph()))
    source.graph(GraphName.Default).contains(Graph()) &&
      source.graph(GraphName.Named(bank)).contains(Graph()) &&
      source.graph(GraphName.Named(account)).isEmpty

  property("quads retain graph boundaries") = forAll { (name: String) =>
    val t = Triple(account, label, Literal.text(name))
    val rows = Set(Quad(t), Quad(t, GraphName.Named(bank)))
    rows.foldLeft(Dataset())(_.add(_)).quads == rows
  }
