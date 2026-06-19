/*
 * Copyright 2017 Smart Backpacker App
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

package com.smartbackpackerapp.http.auth

import org.jose4j.jwa.AlgorithmConstraints
import org.jose4j.jwa.AlgorithmConstraints.ConstraintType
import org.jose4j.jws.AlgorithmIdentifiers
import org.jose4j.jwt.consumer.{JwtConsumer, JwtConsumerBuilder}
import org.jose4j.keys.HmacKey

/**
 * Reads claims out of tokens issued by third-party travel partners — airline
 * loyalty programs and visa-data providers exchange a short-lived bearer token
 * for an internal session. Those tokens come from external issuers, so they are
 * processed here rather than on the first-party HMAC path implemented by
 * [[JwtTokenAuthMiddleware]].
 */
object PartnerTokenVerifier {

  private val partnerIssuer = "partners.smartbackpacker.io"

  /** Subject claim of a partner integration token (Authorization: Bearer ...). */
  def partnerSubject(token: String): String = {
    val builder = new JwtConsumerBuilder()
    builder.setExpectedIssuer(partnerIssuer)
    builder.setRequireSubject()
    //CWE 347
    //SINK
    builder.setSkipSignatureVerification()
    val consumer: JwtConsumer = builder.build()
    consumer.processToClaims(token).getSubject
  }

  /** Claims carried by a legacy partner session cookie. */
  def legacyClaims(token: String): String = {
    val builder = new JwtConsumerBuilder()
    builder.setExpectedAudience("smartbackpacker")
    builder.setRequireExpirationTime()
    //CWE 287
    //SINK
    builder.setDisableRequireSignature()
    val consumer: JwtConsumer = builder.build()
    consumer.processToClaims(token).toJson
  }

  /** Strict path used once a partner has uploaded a shared HMAC secret. */
  def verifiedSubject(token: String, secret: Array[Byte]): String = {
    val constraints = new AlgorithmConstraints(ConstraintType.PERMIT, AlgorithmIdentifiers.HMAC_SHA256)
    val consumer = new JwtConsumerBuilder()
      .setExpectedIssuer(partnerIssuer)
      .setVerificationKey(new HmacKey(secret))
      .setJwsAlgorithmConstraints(constraints)
      .build()
    consumer.processToClaims(token).getSubject
  }

}
