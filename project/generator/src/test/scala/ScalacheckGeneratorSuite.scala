package dev.hnaderi.k8s.generator

import munit.FunSuite
import ModelFixtures._

class ScalacheckGeneratorSuite extends FunSuite {

  private def generate(
      models: Seq[DataModel]
  ): (Map[String, String], Map[String, String]) =
    withScg(scg => ScalacheckGenerator.write(scg)(models))

  private def manyProps(n: Int): Seq[ModelProperty] =
    (1 to n).map(i =>
      ModelProperty(
        s"field$i",
        ModelPropertyType.Primitive("String"),
        required = false,
        default = Some("None")
      )
    )

  // ---- output files ----

  test("generates NonPrimitiveGenerators in managed") {
    val (managed, _) = generate(Seq(configMap))
    assert(managed.contains("NonPrimitiveGenerators"), s"keys: ${managed.keys}")
  }

  test("generates KObjectGenerators in managed") {
    val (managed, _) = generate(Seq(configMap))
    assert(managed.contains("KObjectGenerators"), s"keys: ${managed.keys}")
  }

  test("generates PrimitiveGenerators in unmanaged") {
    val (_, unmanaged) = generate(Seq(intOrString))
    assert(
      unmanaged.contains("PrimitiveGenerators"),
      s"keys: ${unmanaged.keys}"
    )
  }

  // ---- content routing ----

  test("Primitive appears in PrimitiveGenerators") {
    val (_, unmanaged) = generate(Seq(intOrString))
    assert(
      unmanaged("PrimitiveGenerators").contains("IntOrString"),
      unmanaged("PrimitiveGenerators")
    )
  }

  test("Resource appears in NonPrimitiveGenerators") {
    val (managed, _) = generate(Seq(configMap))
    assert(
      managed("NonPrimitiveGenerators").contains("ConfigMap"),
      managed("NonPrimitiveGenerators")
    )
  }

  test("SubResource appears in NonPrimitiveGenerators") {
    val (managed, _) = generate(Seq(objectMeta))
    assert(
      managed("NonPrimitiveGenerators").contains("ObjectMeta"),
      managed("NonPrimitiveGenerators")
    )
  }

  test("MetaResource appears in NonPrimitiveGenerators") {
    val (managed, _) = generate(Seq(watchEvent))
    assert(
      managed("NonPrimitiveGenerators").contains("WatchEvent"),
      managed("NonPrimitiveGenerators")
    )
  }

  test("Resource appears in KObjectGenerators") {
    val (managed, _) = generate(Seq(configMap))
    assert(
      managed("KObjectGenerators").contains("ConfigMap"),
      managed("KObjectGenerators")
    )
  }

  test("SubResource does not appear in KObjectGenerators") {
    val (managed, _) = generate(Seq(objectMeta))
    assert(
      !managed("KObjectGenerators").contains("ObjectMeta"),
      managed("KObjectGenerators")
    )
  }

  test("Primitive does not appear in NonPrimitiveGenerators") {
    val (managed, _) = generate(Seq(intOrString))
    assert(
      !managed("NonPrimitiveGenerators").contains("IntOrString"),
      managed("NonPrimitiveGenerators")
    )
  }

  // ---- ctor strategy ----

  test("model with few fields uses Gen.resultOf") {
    val (managed, _) = generate(Seq(configMap))
    assert(
      managed("NonPrimitiveGenerators").contains("Gen.resultOf"),
      managed("NonPrimitiveGenerators")
    )
  }

  test("model with more than 22 fields uses for comprehension") {
    val large =
      DataModel.SubResource("BigModel", "test.pkg", None, manyProps(23))
    val (managed, _) = generate(Seq(large))
    val code = managed("NonPrimitiveGenerators")
    assert(
      code.contains("for {"),
      s"expected for comprehension for >22 fields:\n$code"
    )
    assert(!code.contains("Gen.resultOf"), code)
  }

  test("model with exactly 22 fields uses Gen.resultOf") {
    val exact =
      DataModel.SubResource("ExactModel", "test.pkg", None, manyProps(22))
    val (managed, _) = generate(Seq(exact))
    assert(
      managed("NonPrimitiveGenerators").contains("Gen.resultOf"),
      managed("NonPrimitiveGenerators")
    )
  }

  // ---- MetaResource ctor ----

  test(
    "MetaResource uses smallCtor accounting for kind and apiVersion params"
  ) {
    val (managed, _) = generate(Seq(watchEvent))
    val code = managed("NonPrimitiveGenerators")
    // WatchEvent has 2 properties + kind + apiVersion = 4 args in smallCtor
    assert(
      code.contains(
        "Gen.resultOf(io.k8s.apimachinery.pkg.apis.meta.v1.WatchEvent(_, _, _, _))"
      ),
      code
    )
  }

  // ---- recursive models

  private def referTo(name: String) = ModelProperty(
    "schema",
    ModelPropertyType.Ref(s"dev.hnaderi.k8s.$name"),
    required = false
  )

  private def modelWithReference(name: String, reference: String): DataModel =
    DataModel.SubResource(
      name,
      "dev.hnaderi.k8s",
      None,
      Seq(nameStr, referTo(reference))
    )

  private val directRecursive =
    modelWithReference("DirectRecursive", "DirectRecursive")

  test(
    "Direct recursive data model goes into PrimitiveGenerators as recursive special case"
  ) {
    val (_, unmanaged) = generate(Seq(directRecursive))
    assert(
      unmanaged("PrimitiveGenerators").contains("DirectRecursive"),
      unmanaged("PrimitiveGenerators")
    )
  }
  test(
    "All indirect recursive data models go into PrimitiveGenerators as recursive special case"
  ) {
    val indirectRecursiveModels: Seq[DataModel] =
      (1 to 100)
        .map(i =>
          modelWithReference(s"Indirect$i", s"Indirect${i + 1}")
        ) :+ modelWithReference(s"Indirect101", "Indirect1")

    val (_, unmanaged) =
      generate(indirectRecursiveModels)
    assert(
      indirectRecursiveModels.forall(m =>
        unmanaged("PrimitiveGenerators").contains(m.name)
      ),
      unmanaged("PrimitiveGenerators")
    )
  }

  test(
    "Non recursive data model is ignored"
  ) {
    val indirectRecursiveA =
      modelWithReference("IndirectRecursiveA", "IndirectRecursiveB")
    val indirectRecursiveB =
      modelWithReference("IndirectRecursiveB", "IndirectRecursiveA")
    val indirectRecursiveModels: Seq[DataModel] =
      Seq(indirectRecursiveA, indirectRecursiveB)
    val nonRecursiveModels: Seq[DataModel] =
      Seq(modelWithReference("NonRecursive", "IndirectRecursiveA"))

    val (_, unmanaged) =
      generate(indirectRecursiveModels ++ nonRecursiveModels)
    assert(
      indirectRecursiveModels.forall(m =>
        unmanaged("PrimitiveGenerators").contains(m.name)
      ) && !nonRecursiveModels.exists(m =>
        unmanaged("PrimitiveGenerators").contains(m.name)
      ),
      unmanaged("PrimitiveGenerators")
    )
  }

  test("Recursive models in PrimitiveGenerators use for comprehension") {
    val (_, unmanaged) = generate(Seq(directRecursive))
    assert(
      unmanaged("PrimitiveGenerators").contains("for {"),
      unmanaged("PrimitiveGenerators")
    )
  }

  test("EmptyObject appears in NonPrimitiveGenerators as a constant") {
    val (managed, _) = generate(Seq(allDisruptionMode))
    assert(
      managed("NonPrimitiveGenerators").contains(
        "Arbitrary(Gen.const(io.k8s.api.scheduling.v1beta1.AllDisruptionMode()))"
      ),
      managed("NonPrimitiveGenerators")
    )
  }

  test("EmptyObject does not appear in PrimitiveGenerators") {
    val (_, unmanaged) = generate(Seq(allDisruptionMode))
    assert(
      !unmanaged("PrimitiveGenerators").contains("AllDisruptionMode"),
      unmanaged("PrimitiveGenerators")
    )
  }
}
