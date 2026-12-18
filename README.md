# RDF Scala

The first build checks the dependency boundary for the portable RDF core.
The RDF model and parsers are still planned.

Run `sbt ';checkDependencies;Test/compile;makePom'` to check the JVM, Scala.js
and Scala Native projects and compile the small consumer on each target.

Use `kyo("kyo-data")` for `Result` and `Maybe`. Keep the effect runtime in
optional adapters. Declare each Kyo module through the `kyo` helper so the
generated Maven POM excludes every artifact in `org.openjdk.jmh`.
The build also excludes that group during local resolution. In Kyo
1.0.0-RC7 the JVM kernel declares JMH at compile scope. The data module
alone did not pull it in.

When upgrading Kyo, check both the resolved dependencies and the generated
POMs. If a dependency embeds JMH classes, replace that dependency or use a
corrected version. A Maven exclusion cannot remove classes inside a JAR.
