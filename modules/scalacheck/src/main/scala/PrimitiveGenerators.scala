/*
 * Copyright 2022 Hossein Naderi
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.hnaderi.k8s.scalacheck

import io.k8s.apimachinery.pkg.util.intstr.IntOrString
import org.scalacheck.Arbitrary
import org.scalacheck.Gen

import Arbitrary.arbitrary

private[scalacheck] trait PrimitiveGenerators
    extends JsonSchemaGenerators
    with ConditionsAwareDecisionGenerators
    with CompositePodGroupGenerators {
  self: NonPrimitiveGenerators =>
  // Safe Integer Range: -(2^53 - 1) to (2^53 - 1)
  private val minSafeInteger: Long = -9007199254740991L
  private val maxSafeInteger: Long = 9007199254740991L
  private[scalacheck] implicit val arbLong: Arbitrary[Long] =
    Arbitrary(Gen.chooseNum(minSafeInteger, maxSafeInteger).map(_.toLong))
  private[scalacheck] implicit def arbSeq[T: Arbitrary]: Arbitrary[Seq[T]] =
    Arbitrary(
      Gen.choose(0, 3).flatMap(n => Gen.listOfN(n, Arbitrary.arbitrary[T]))
    )
  private[scalacheck] implicit def arbMap[T: Arbitrary]
      : Arbitrary[Map[String, T]] = Arbitrary(
    Gen
      .choose(0, 3)
      .flatMap(n =>
        Gen.mapOfN(
          n,
          for {
            k <- Gen.alphaNumStr
            v <- arbitrary[T]
          } yield (k, v)
        )
      )
  )

  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_api_resourceQuantity
      : Arbitrary[io.k8s.apimachinery.pkg.api.resource.Quantity] =
    Arbitrary(Gen.resultOf(io.k8s.apimachinery.pkg.api.resource.Quantity(_)))

  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_runtimeRawExtension
      : Arbitrary[io.k8s.apimachinery.pkg.runtime.RawExtension] =
    Arbitrary(Gen.const(io.k8s.apimachinery.pkg.runtime.RawExtension()))

  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_apis_meta_v1Time
      : Arbitrary[io.k8s.apimachinery.pkg.apis.meta.v1.Time] =
    Arbitrary(Gen.resultOf(io.k8s.apimachinery.pkg.apis.meta.v1.Time(_)))

  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_apis_meta_v1MicroTime
      : Arbitrary[io.k8s.apimachinery.pkg.apis.meta.v1.MicroTime] =
    Arbitrary(Gen.resultOf(io.k8s.apimachinery.pkg.apis.meta.v1.MicroTime(_)))

  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_util_intstrIntOrString
      : Arbitrary[io.k8s.apimachinery.pkg.util.intstr.IntOrString] = Arbitrary(
    Gen.oneOf(
      Arbitrary.arbitrary[String].map(IntOrString(_)),
      Arbitrary.arbitrary[Int].map(IntOrString(_))
    )
  )
  implicit lazy val arbitrary_io_k8s_apimachinery_pkg_apis_meta_v1FieldsV1
      : Arbitrary[io.k8s.apimachinery.pkg.apis.meta.v1.FieldsV1] =
    Arbitrary(Gen.const(io.k8s.apimachinery.pkg.apis.meta.v1.FieldsV1()))

}
