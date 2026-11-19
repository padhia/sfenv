package sfenv
package rules

import fabric.rw.*

case class Options(drop: GenDrop = GenDrop.Local, grant: GenGrant = GenGrant.All) derives RW
