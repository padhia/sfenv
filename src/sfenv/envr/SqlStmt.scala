package sfenv
package envr

import cats.Show
import cats.data.Chain
import cats.syntax.all.*

type FromRole = (Ident, Ident) => String

enum Sql:
  case Txt(text: String)                           extends Sql
  case Sys(template: Ident => String)              extends Sql
  case Sec(template: Ident => String)              extends Sql
  case Grant(template: (String, String) => String) extends Sql

case class SqlStmt(use: Admin, text: Sql, isForeign: Boolean = false):
  def resolve(sysAdmin: Ident, secAdmin: Ident)(using genGrant: GenGrant): Chain[(Ident, String)] =
    val useId = use match
      case Admin.Sys    => sysAdmin
      case Admin.Sec    => secAdmin
      case Admin.AccAdm => Ident("ACCOUNTADMIN")
      case Admin.SecAdm => Ident("SECURITYADMIN")
      case Admin.UsrAdm => Ident("USERADMIN")

    val textId = text match
      case Sql.Txt(x)   => Chain(x)
      case Sql.Sys(f)   => Chain(f(sysAdmin))
      case Sql.Sec(f)   => Chain(f(secAdmin))
      case Sql.Grant(f) =>
        import GenGrant.*
        genGrant match
          case All       => Chain(f("", " FUTURE"), f("", " ALL"))
          case Future    => Chain(f("", " FUTURE"))
          case Inherited => Chain(f(" INHERITED", " ALL"))

    textId.map((useId, _))

object SqlStmt:
  extension (sql: String)
    def ddl: SqlStmt = SqlStmt(Admin.Sys, Sql.Txt(sql))
    def dcl: SqlStmt = SqlStmt(Admin.Sec, Sql.Txt(sql))
    def cr: String   = show"CREATE $sql IF NOT EXISTS"
    def dr: String   = show"DROP $sql IF EXISTS"
    def alt: String  = show"ALTER $sql IF EXISTS"

  extension (stmts: Chain[SqlStmt])
    def resolve(sysAdm: Ident, secAdm: Ident)(using GenGrant): Chain[(Ident, String)] = stmts.flatMap(_.resolve(sysAdm, secAdm))

  def sqlStream(sysAdmin: Ident, secAdmin: Ident)(xs: Chain[SqlStmt])(using GenGrant): Chain[String] =
    xs.resolve(sysAdmin, secAdmin)
      .foldLeft((Option.empty[Ident], Chain.empty[String])): (acc, x) =>
        val (prev, ys) = acc
        val (curr, y)  = x

        if prev.map(_ == curr).getOrElse(false)
        then (prev, ys :+ (y + ";"))
        else (Some(curr), ys ++ Chain(show"USE ROLE $curr;", y + ";"))
      ._2
