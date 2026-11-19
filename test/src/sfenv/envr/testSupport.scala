package sfenv
package envr

import cats.data.Chain

extension (xs: Chain[SqlStmt])
  def sqls = xs.resolve(Ident("DEV_SYSADM"), Ident("DEV_SECADM"))(using GenGrant.All).map(_._2).toList
