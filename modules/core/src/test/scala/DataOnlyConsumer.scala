package moonrockz.rdf

import kyo.{Maybe, Result}

// Compile this consumer on all three targets using only the core dependencies.
private object DataOnlyConsumer:
  def lookup(valid: Boolean): Result[String, Maybe[String]] =
    if valid then Result.succeed(Maybe.empty[String])
    else Result.fail("invalid identifier")
