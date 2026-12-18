package moonrockz.rdf

import kyo.{Maybe, Result}

sealed trait Term
sealed trait Resource extends Term

enum TermError:
  case InvalidIri(value: String)
  case InvalidLanguage(tag: String)
  case MissingLanguage

/** Preserve the spelling of an absolute IRI, including percent escapes. */
final case class Iri private (value: String) extends Resource

object Iri:
  private val absolute = """^[A-Za-z][A-Za-z0-9+.\-]*:[^\x00-\x20<>"{}|^\x60\\]*$""".r

  private def validEscapes(s: String): Boolean =
    def hex(c: Char) = "0123456789ABCDEFabcdef".contains(c)
    s.indices.forall(i => s(i) != '%' || (i + 2 < s.length && hex(s(i + 1)) && hex(s(i + 2))))

  /** A lexical guard for identifiers supplied by the application or a parser. */
  def parse(value: String): Result[TermError, Iri] =
    if absolute.matches(value) && validEscapes(value) then
      Result.succeed(new Iri(value))
    else Result.fail(TermError.InvalidIri(value))

  val string: Iri = new Iri("http://www.w3.org/2001/XMLSchema#string")
  val langString: Iri = new Iri("http://www.w3.org/1999/02/22-rdf-syntax-ns#langString")

/** Allocate one scope per independent input. Labels can repeat across inputs. */
final class BlankScope:
  def node(label: String): BlankNode = BlankNode(this, label)

final case class BlankNode private[rdf] (scope: BlankScope, label: String) extends Resource

/** Equality uses the lexical form, datatype and normalized language tag. */
final case class Literal private (lexical: String, datatype: Iri, language: Maybe[String]) extends Term

object Literal:
  def text(value: String): Literal = new Literal(value, Iri.string, Maybe.empty)

  def typed(value: String, datatype: Iri): Result[TermError, Literal] =
    if datatype == Iri.langString then Result.fail(TermError.MissingLanguage)
    else Result.succeed(new Literal(value, datatype, Maybe.empty))

  def tagged(value: String, tag: String): Result[TermError, Literal] =
    if tag.matches("[a-zA-Z]{1,8}(-[a-zA-Z0-9]{1,8})*") then
      val normalized = tag.map(c => if c >= 'A' && c <= 'Z' then (c + 32).toChar else c)
      Result.succeed(new Literal(value, Iri.langString, Maybe(normalized)))
    else Result.fail(TermError.InvalidLanguage(tag))
