package fi.oph.tutu.backend.domain

import java.time.LocalDateTime

case class ImiPyynto(
  imiPyyntoNumero: Option[String] = None,
  imiPyyntoLahetetty: Option[LocalDateTime] = None,
  imiPyyntoVastattu: Option[LocalDateTime] = None
)
