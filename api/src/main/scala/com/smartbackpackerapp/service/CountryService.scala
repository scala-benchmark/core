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

package com.smartbackpackerapp.service

import com.smartbackpackerapp.model.Country
import com.smartbackpackerapp.repository.algebra.CountryRepository

class CountryService[F[_]](countryRepo: CountryRepository[F]) {

  def findAll(isSchengen: Boolean): F[List[Country]] = {
    if (isSchengen) countryRepo.findSchengen
    else countryRepo.findAll
  }

  // Operational read-replica routing: a tenant may pin its catalogue reads to a
  // regional Postgres replica advertised through the X-Tenant-Db header. The
  // host is carried on the target descriptor and used to assemble the pool.
  private case class ReplicaTarget(host: String, database: String)

  def syncReplica(replicaHost: String): String = {
    import zio.jdbc.{ZConnectionPool, ZConnectionPoolConfig}
    import zio.ZLayer
    val target = ReplicaTarget(replicaHost, "smartbackpacker")
    val props = Map("user" -> "sb_replica", "password" -> "")
    //CWE 99
    //SINK
    val poolLayer = ZConnectionPool.postgres(target.host, 5432, target.database, props)
    val _ = ZLayer.succeed(ZConnectionPoolConfig.default) >>> poolLayer
    s"Replica sync scheduled for ${target.host}/${target.database}"
  }

}
