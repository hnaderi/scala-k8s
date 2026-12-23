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
import io.k8s.api.scheduling.v1beta1
import io.k8s.api.scheduling.v1alpha3

import Arbitrary.arbitrary

private[scalacheck] trait CompositePodGroupGenerators {
  self: NonPrimitiveGenerators =>

  private def v1beta1CompositePodGroupTemplate(
      depth: Int = 0
  ): Gen[v1beta1.CompositePodGroupTemplate] =
    for {
      name <- arbitrary[String]
      schedulingPolicy <- arbitrary[
        v1beta1.CompositePodGroupSchedulingPolicy
      ]
      compositePodGroupTemplates <- recursiveOptionalSeq(
        v1beta1CompositePodGroupTemplate,
        depth
      )
      priority <- arbitrary[Option[Int]]
      preemptionPolicy <- arbitrary[Option[String]]
      podGroupTemplates <- arbitrary[Option[Seq[v1beta1.PodGroupTemplate]]]
      priorityClassName <- arbitrary[Option[String]]
      schedulingConstraints <- arbitrary[Option[
        v1beta1.CompositePodGroupSchedulingConstraints
      ]]
      disruptionMode <- arbitrary[Option[v1beta1.CompositeDisruptionMode]]
    } yield v1beta1.CompositePodGroupTemplate(
      name = name,
      schedulingPolicy = schedulingPolicy,
      compositePodGroupTemplates = compositePodGroupTemplates,
      priority = priority,
      preemptionPolicy = preemptionPolicy,
      podGroupTemplates = podGroupTemplates,
      priorityClassName = priorityClassName,
      schedulingConstraints = schedulingConstraints,
      disruptionMode = disruptionMode
    )

  implicit lazy val arbitrary_io_k8s_api_scheduling_v1beta1CompositePodGroupTemplate
      : Arbitrary[v1beta1.CompositePodGroupTemplate] = Arbitrary(
    v1beta1CompositePodGroupTemplate()
  )

  private def v1alpha3CompositePodGroupTemplate(
      depth: Int = 0
  ): Gen[v1alpha3.CompositePodGroupTemplate] = for {
    name <- arbitrary[String]
    schedulingPolicy <- arbitrary[
      v1alpha3.CompositePodGroupSchedulingPolicy
    ]
    compositePodGroupTemplates <- recursiveOptionalSeq(
      v1alpha3CompositePodGroupTemplate,
      depth
    )
    priority <- arbitrary[Option[Int]]
    preemptionPolicy <- arbitrary[Option[String]]
    podGroupTemplates <- arbitrary[Option[Seq[v1alpha3.PodGroupTemplate]]]
    priorityClassName <- arbitrary[Option[String]]
    schedulingConstraints <- arbitrary[Option[
      v1alpha3.CompositePodGroupSchedulingConstraints
    ]]
    disruptionMode <- arbitrary[Option[v1alpha3.CompositeDisruptionMode]]
  } yield v1alpha3.CompositePodGroupTemplate(
    name = name,
    schedulingPolicy = schedulingPolicy,
    compositePodGroupTemplates = compositePodGroupTemplates,
    priority = priority,
    preemptionPolicy = preemptionPolicy,
    podGroupTemplates = podGroupTemplates,
    priorityClassName = priorityClassName,
    schedulingConstraints = schedulingConstraints,
    disruptionMode = disruptionMode
  )

  implicit lazy val arbitrary_io_k8s_api_scheduling_v1alpha3CompositePodGroupTemplate
      : Arbitrary[v1alpha3.CompositePodGroupTemplate] =
    Arbitrary(v1alpha3CompositePodGroupTemplate())
}
