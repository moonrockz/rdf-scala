import sbtcrossproject.CrossPlugin.autoImport.{crossProject, CrossType}
import scala.jdk.CollectionConverters.*
import scala.util.Using
import java.util.zip.ZipFile

ThisBuild / organization := "io.github.moonrockz"
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / version := "0.1.0-SNAPSHOT"

// RC7's JVM kyo-kernel declares JMH at compile scope. Protect both the
// local build and consumers of each generated Maven dependency.
val kyoVersion = "1.0.0-RC7"
lazy val excludeJmh = ExclusionRule(organization = "org.openjdk.jmh")
ThisBuild / excludeDependencies += excludeJmh
def kyo(module: String): ModuleID =
  ("io.getkyo" %% module % kyoVersion).excludeAll(excludeJmh)

lazy val checkDependencies = taskKey[Unit]("Verify the RDF dependency boundary")
lazy val dependencyChecks = Seq(
  checkDependencies := {
    val missing = libraryDependencies.value.filter { dep =>
      dep.organization == "io.getkyo" && !dep.exclusions.contains(excludeJmh)
    }
    require(missing.isEmpty, s"Use kyo(...) to exclude JMH in the consumer POM: $missing")
    val leaked = update.value.allModules.filter(_.organization == "org.openjdk.jmh")
    require(leaked.isEmpty, s"JMH on the resolved classpath: $leaked")

    val converter = fileConverter.value
    val jars = (Runtime / externalDependencyClasspath).value.map(a => converter.toPath(a.data).toFile)
    jars.filter(_.getName.endsWith(".jar")).foreach { jar =>
      Using.resource(new ZipFile(jar)) { zip =>
        val bundled = zip.entries().asScala.exists(_.getName.startsWith("org/openjdk/jmh/"))
        require(!bundled, s"Bundled JMH classes in $jar")
      }
    }
  },
  Compile / compile := (Compile / compile).dependsOn(checkDependencies).value,
  Compile / packageBin := (Compile / packageBin).dependsOn(checkDependencies).value
)

lazy val testSettings = Seq(
  libraryDependencies += "org.scalacheck" %% "scalacheck" % "1.20.0" % Test
)

lazy val core = crossProject(JVMPlatform, JSPlatform, NativePlatform)
  .crossType(CrossType.Pure)
  .in(file("modules/core"))
  .settings(
    name := "rdf-core",
    testSettings,
    libraryDependencies += kyo("kyo-data"),
    dependencyChecks
  )

lazy val query = crossProject(JVMPlatform, JSPlatform, NativePlatform)
  .crossType(CrossType.Pure)
  .in(file("modules/query"))
  .dependsOn(core)
  .settings(name := "rdf-query", testSettings, dependencyChecks)

lazy val rdf4j = project.in(file("modules/rdf4j"))
  .dependsOn(core.jvm)
  .settings(
    name := "rdf-rdf4j",
    libraryDependencies ++= Seq(
      "org.eclipse.rdf4j" % "rdf4j-model" % "5.2.2",
      "org.eclipse.rdf4j" % "rdf4j-rio-turtle" % "5.2.2" % Test,
      "org.slf4j" % "slf4j-nop" % "2.0.17" % Test
    ),
    testSettings,
    dependencyChecks
  )

lazy val root = project.in(file("."))
  .enablePlugins(LaikaPlugin)
  .aggregate(core.jvm, core.js, core.native, query.jvm, query.js, query.native, rdf4j)
  .settings(
    name := "rdf-scala",
    publish / skip := true,
    Laika / sourceDirectories := Seq(baseDirectory.value / "docs"),
    Laika / target := baseDirectory.value / "target" / "docs",
    laikaExtensions ++= Seq(laika.format.Markdown.GitHubFlavor, laika.config.SyntaxHighlighting)
  )
