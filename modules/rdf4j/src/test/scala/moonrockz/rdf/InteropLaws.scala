package moonrockz.rdf.rdf4j

import moonrockz.rdf.*
import java.io.StringReader
import org.eclipse.rdf4j.model.util.Models
import org.eclipse.rdf4j.rio.{RDFFormat, Rio}
import org.scalacheck.Properties

object InteropLaws extends Properties("RDF4J"):
  private def iri(s: String) = Iri.parse(s).getOrElse(sys.error(s))
  private val account = iri("urn:mc:vocab#Account")
  private val uses = iri("urn:demo:usesConcept")

  property("Turtle keeps term identity and shared blanks through a round trip") =
    val model = Rio.parse(new StringReader("""
      @prefix demo: <urn:demo:> .
      demo:publish demo:usesConcept <urn:mc:vocab#Account> .
      demo:balance demo:usesConcept <urn:bank:Account> .
      _:x demo:label "Account"@en ; demo:version "01"^^<http://www.w3.org/2001/XMLSchema#integer> .
    """), RDFFormat.TURTLE)
    val data = Rdf4j.fromStatements(model).getOrElse(sys.error("import failed"))
    data.default.triples.size == 4 &&
      data.default.triples.contains(Triple(iri("urn:demo:publish"), uses, account)) &&
      Models.isomorphic(model, Rdf4j.toModel(data).getOrElse(sys.error("export failed")))

  property("one blank label in two independent scopes survives export as two nodes") =
    val data = Dataset(Graph(Set(
      Triple((new BlankScope).node("a"), uses, account),
      Triple((new BlankScope).node("a"), uses, account)
    )))
    val model = Rdf4j.toModel(data).getOrElse(sys.error("export failed"))
    val first = Rdf4j.fromStatements(model).getOrElse(sys.error("import failed"))
    val second = Rdf4j.fromStatements(model).getOrElse(sys.error("import failed"))
    first.default.triples.size == 2 && first.default.triples.intersect(second.default.triples).isEmpty

  property("named graph boundaries survive, and empty named graphs fail explicitly") =
    val row = Triple(account, uses, Literal.text("value"))
    val data = Dataset(Graph(Set(row)), Map(account -> Graph(Set(row))))
    Rdf4j.toModel(data).flatMap(Rdf4j.fromStatements).contains(data) &&
      Rdf4j.toModel(Dataset(named = Map(account -> Graph()))).failure
        .contains(MappingError.EmptyNamedGraph(account))
