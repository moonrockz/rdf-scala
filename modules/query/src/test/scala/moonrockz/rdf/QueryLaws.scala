package moonrockz.rdf.query

import kyo.Maybe
import moonrockz.rdf.*
import org.scalacheck.{Gen, Properties}
import org.scalacheck.Prop.forAll

object QueryLaws extends Properties("Query"):
  private def iri(s: String) = Iri.parse(s).getOrElse(sys.error(s))
  private val depends = iri("https://moonrockz.github.io/mission-control#depends-on")
  private val label = iri("http://www.w3.org/2000/01/rdf-schema#label")
  private val account = iri("urn:mc:vocab#Account")
  private val bank = iri("urn:bank:Account")
  private val publish = iri("urn:demo:publish")
  private val editor = iri("urn:demo:editor")
  private val accountLabel = Literal.text("Account")
  private val rows = Set(
    Triple(account, label, accountLabel),
    Triple(bank, label, accountLabel),
    Triple(publish, depends, account),
    Triple(editor, depends, publish),
    Triple(account, depends, editor)
  )
  private val query = TripleQuery.inMemory(Graph(rows))

  property("matching returns all and only the bound positions") =
    forAll(Gen.oneOf(rows.toSeq), Gen.choose(0, 7)) { (t, mask) =>
      def bind[A](bit: Int, value: A): Maybe[A] =
        if (bit & mask) == 0 then Maybe.empty else Maybe(value)
      val pattern = Pattern(bind(1, t.subject), bind(2, t.predicate), bind(4, t.obj))
      query.matching(pattern) == rows.filter { r =>
        ((mask & 1) == 0 || r.subject == t.subject) &&
        ((mask & 2) == 0 || r.predicate == t.predicate) &&
        ((mask & 4) == 0 || r.obj == t.obj)
      }
    }

  property("a cycle terminates and a matching label cannot pull in the bank account") =
    query.dependents(account, depends) == Set(publish, editor) &&
      query.dependents(bank, depends).isEmpty &&
      query.matching(Pattern(obj = Maybe(accountLabel))).map(_.subject) == Set(account, bank)

  property("absent, single and ambiguous results are distinct") =
    val extra = Triple(account, label, Literal.text("Identity"))
    query.singleObject(bank, depends).contains(Maybe.empty) &&
      query.singleObject(bank, label).contains(Maybe(accountLabel)) &&
      TripleQuery.inMemory(Graph(rows + extra)).singleObject(account, label).failure
        .contains(QueryError.MultipleObjects(account, label))
