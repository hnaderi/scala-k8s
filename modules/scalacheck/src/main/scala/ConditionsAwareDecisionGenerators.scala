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

import org.scalacheck.Arbitrary
import org.scalacheck.Gen

import Arbitrary.arbitrary
import io.k8s.api.authorization.v1.NamedConditionsAwareDecision
import io.k8s.api.authorization.v1.ConditionsAwareDecision
import io.k8s.api.authorization.v1.ConditionsMap
import io.k8s.api.authorization.v1.UnconditionalDecision

private[scalacheck] trait ConditionsAwareDecisionGenerators {
  self: NonPrimitiveGenerators =>

  private val maxConditionDepth = 4

  private def conditionsAwareDecision(
      depth: Int = 0
  ): Gen[ConditionsAwareDecision] =
    for {
      `type` <- arbitrary[String]
      union <- recursiveOptionalSeq(namedConditionsAwareDecision, depth)
      conditionsMap <- arbitrary[Option[ConditionsMap]]
      allow <- arbitrary[Option[UnconditionalDecision]]
      deny <- arbitrary[Option[UnconditionalDecision]]
      noOpinion <- arbitrary[Option[UnconditionalDecision]]
    } yield ConditionsAwareDecision(
      `type` = `type`,
      union = union,
      conditionsMap = conditionsMap,
      allow = allow,
      deny = deny,
      noOpinion = noOpinion
    )

  private def namedConditionsAwareDecision(
      depth: Int = 0
  ): Gen[NamedConditionsAwareDecision] =
    for {
      authorizerName <- arbitrary[String]
      decision <- conditionsAwareDecision(depth + 1)
    } yield NamedConditionsAwareDecision(
      authorizerName = authorizerName,
      decision = decision
    )

  implicit lazy val arbitrary_io_k8s_api_authorization_v1ConditionsAwareDecision
      : Arbitrary[ConditionsAwareDecision] =
    Arbitrary(conditionsAwareDecision())
  implicit lazy val arbitrary_io_k8s_api_authorization_v1NamedConditionsAwareDecision
      : Arbitrary[NamedConditionsAwareDecision] =
    Arbitrary(
      namedConditionsAwareDecision()
    )
}
