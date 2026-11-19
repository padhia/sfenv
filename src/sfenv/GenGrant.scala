package sfenv

import cats.syntax.all.*

import com.monovore.decline.Argument

import fabric.*
import fabric.define.{Definition, DefType}
import fabric.rw.{RW, RWException}

enum GenGrant:
  case All, Future, Inherited

object GenGrant:
  private val choices = s"${GenGrant.values.map(_.toString().toLowerCase()).mkString("|")}"

  def apply(value: String): Either[String, GenGrant] =
    values
      .find(_.toString.equalsIgnoreCase(value))
      .toRight(s"must choose one of: <$choices>")

  given Argument[GenGrant] = Argument.from(choices)(apply(_).toValidatedNel)

  given RW[GenGrant] = RW.from(
    r = x => str(x.toString().toLowerCase()),
    w = j => apply(j.asString).fold(e => throw RWException(e), x => x),
    d = Definition(DefType.Str)
  )
